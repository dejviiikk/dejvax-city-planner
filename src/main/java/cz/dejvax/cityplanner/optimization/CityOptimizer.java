package cz.dejvax.cityplanner.optimization;

import cz.dejvax.cityplanner.scan.*;
import cz.dejvax.cityplanner.planning.*;
import java.util.*;

public final class CityOptimizer {
    public record Report(List<CityProposal> proposals, int roadComponents, int annotatedCells, String coverage) {
        public Report { proposals=List.copyOf(proposals); }
    }
    private final Survey s;
    private final OptimizationRules rules;
    private final CityTopology t;
    private final List<CityProposal> proposals=new ArrayList<>();
    private final EnumMap<CityProposal.Problem,Integer> counts=new EnumMap<>(CityProposal.Problem.class);
    public CityOptimizer(Survey snapshot,OptimizationRules rules) {s=snapshot;this.rules=rules;t=new CityTopology(s);}
    public Report analyze() {
        RoadNetwork network=RoadNetwork.analyze(s);
        for(var link:network.suggestions())if(link.reason().contains("oddělených")&&link.distance()<=rules.maximumConnectionGap())
            add(CityProposal.Problem.MISSING_LINK,CityProposal.Solution.CONNECTOR,link.from(),link.from(),link.to(),
                    "Dvě rozpoznané silniční komponenty nemají spojení v nasnímané oblasti.",List.of("Prověřit novou spojovací ulici o šířce podle pravidel.","Napojit oba konce na stávající vozovku."),List.of(),(byte)0,Double.POSITIVE_INFINITY,link.distance());
        narrow();junctions();sidewalks();buildings();plots(network);detours(network);oneWays();
        int annotations=0;for(byte b:s.roadDirections)if(b!=0)annotations++;
        return new Report(proposals,network.components().size(),annotations,
                "Geometrická analýza nasnímaného povrchu. Nejvýše 8 nálezů na typ; objížďky se vzorkují. Směry jen z ručního označení.");
    }
    private void add(CityProposal.Problem problem,CityProposal.Solution solution,int location,int from,int to,String reason,List<String> changes,List<Integer> area,byte direction,double before,double direct) {
        if(counts.getOrDefault(problem,0)>=8)return;
        for(var prior:proposals)if(prior.problem()==problem&&t.gap(prior.location(),location)<4)return;
        counts.merge(problem,1,Integer::sum);
        proposals.add(new CityProposal(proposals.size(),problem,solution,location,from,to,reason,changes,area,direction,before,direct));
    }
    private void narrow() {
        boolean[] seen=new boolean[t.n];
        for(int seed=0;seed<t.n;seed++)if(t.skeleton[seed]&&!seen[seed]&&t.widths[seed]<rules.minimumRoadWidth()&&!t.boundary(seed)) {
            if(counts.getOrDefault(CityProposal.Problem.NARROW_ROAD,0)>=8)return;
            CityTopology.cancel();int head=0,tail=1;t.queue[0]=seed;seen[seed]=true;List<Integer> area=new ArrayList<>();int width=t.widths[seed];
            while(head<tail) {
                int i=t.queue[head++];area.add(i);width=Math.min(width,t.widths[i]);
                for(int j:t.adjacent8(i))if(t.skeleton[j]&&!seen[j]&&t.widths[j]<rules.minimumRoadWidth()&&!t.boundary(j)) {seen[j]=true;t.queue[tail++]=j;}
            }
            add(CityProposal.Problem.NARROW_ROAD,CityProposal.Solution.WIDEN,seed,seed,seed,
                    "Odhad příčné šířky je "+width+" bloků, pravidlo vyžaduje "+rules.minimumRoadWidth()+". Měření je v osách mapy.",
                    List.of("Rozšířit koridor kolem stávající osy na "+rules.minimumRoadWidth()+" bloků.","Prověřit okraje komunikace a přesun značení."),area,(byte)0,0,0);
        }
    }
    private void junctions() {
        List<Integer> junctions=new ArrayList<>();
        for(int i=0;i<t.n;i++)if(t.skeleton[i]&&!t.boundary(i)) {
            int x=i%t.w,z=i/t.w;int[] dx={0,1,1,1,0,-1,-1,-1},dz={-1,-1,0,1,1,1,0,-1};boolean[] ring=new boolean[8];
            for(int k=0;k<8;k++)ring[k]=t.skeleton[(z+dz[k])*t.w+x+dx[k]];
            int arms=0;for(int k=0;k<8;k++)if(ring[k]&&!ring[(k+7)%8])arms++;
            int candidate=i;if(arms>=3&&junctions.stream().noneMatch(j->t.gap(candidate,j)<3))junctions.add(i);
        }
        for(int i:junctions) {
            boolean close=junctions.stream().anyMatch(j->j!=i&&t.gap(i,j)<rules.junctionSpacing());
            int approachWidth=t.widths[i];for(int j:t.adjacent8(i))if(t.skeleton[j])approachWidth=Math.min(approachWidth,t.widths[j]);
            if(close||approachWidth<rules.minimumRoadWidth()) {
                add(CityProposal.Problem.JUNCTION,CityProposal.Solution.JUNCTION,i,i,i,
                        close?"Dvě větvení jsou blíže než "+rules.junctionSpacing()+" bloků; krátký úsek může vést ke konfliktním napojením.":"Větvení má omezený prostor vůči požadované šířce. Dopravní vhodnost je potřeba ověřit.",
                        List.of("Sjednotit a rozšířit prostor napojení.","Ruční posouzení přednosti, rozhledu a přechodů; geometrie není dopravní simulace."),List.of(i),(byte)0,0,0);
            }
        }
        // Adjacent road surfaces separated vertically are a disconnected physical tie-in, not a valid junction.
        for(int i=0;i<t.n;i++)if(t.roads[i])for(int j:t.neighbors(i))if(j>i&&t.roads[j]&&Math.abs(s.heights[i]-s.heights[j])>1)
            add(CityProposal.Problem.POOR_CONNECTION,CityProposal.Solution.JUNCTION,i,i,j,
                    "Sousední vozovky se výškově liší o "+Math.abs(s.heights[i]-s.heights[j])+" bloků a nejsou souvislou sjízdnou plochou.",
                    List.of("Prověřit vyrovnání napojení a potřebnou délku rampy.","Náhled prostoru přestavby nenahrazuje projekt rampy."),List.of(i,j),(byte)0,0,t.gap(i,j));
    }
    private void sidewalks() {
        int[] component=new int[t.n];Arrays.fill(component,-1);List<Integer> ends=new ArrayList<>();int group=0;
        for(int seed=0;seed<t.n;seed++)if(s.category(seed)==Category.SIDEWALK&&t.known(seed)&&component[seed]<0) {
            CityTopology.cancel();int head=0,tail=1;t.queue[0]=seed;component[seed]=group;
            while(head<tail) {int i=t.queue[head++];int degree=0;
                for(int j:t.neighbors(i))if(s.category(j)==Category.SIDEWALK&&t.known(j)&&Math.abs(s.heights[i]-s.heights[j])<=1) {
                    degree++;if(component[j]<0){component[j]=group;t.queue[tail++]=j;}
                }if(degree<=1&&!t.boundary(i))ends.add(i);
            }group++;
        }
        int checked=0;for(int end:ends) {
            if(++checked>128)break;int join=t.nearest(end,j->component[j]>=0&&component[j]!=component[end],Math.min(16,rules.maximumConnectionGap()));
            if(join>=0)add(CityProposal.Problem.SIDEWALK_GAP,CityProposal.Solution.SIDEWALK,end,end,join,
                    "Dva rozpoznané chodníky nejsou propojené; nejbližší mezera je "+Math.round(t.gap(end,join))+" bloků.",
                    List.of("Doplnit pěší propojení šířky 1 bloku.","Křížení vozovky ručně posoudit a vyznačit přechod."),List.of(),(byte)0,Double.POSITIVE_INFINITY,t.gap(end,join));
        }
    }
    private void buildings() {
        boolean[] seen=new boolean[t.n];
        for(int seed=0;seed<t.n;seed++)if(!seen[seed]&&s.category(seed)==Category.BUILDING) {
            if(counts.getOrDefault(CityProposal.Problem.ISOLATED_BUILDING,0)>=8)return;
            CityTopology.cancel();int head=0,tail=1;t.queue[0]=seed;seen[seed]=true;boolean accessible=false;List<Integer> boundary=new ArrayList<>();
            while(head<tail) {
                int i=t.queue[head++];if((head&1023)==0)CityTopology.cancel();
                for(int j:t.neighbors(i)) {
                    if(s.category(j)==Category.BUILDING) {if(!seen[j]){seen[j]=true;t.queue[tail++]=j;}}
                    else {if(t.access[j]>=0&&t.access[j]<=rules.accessDistance())accessible=true;if(t.known(j))boundary.add(j);}
                }
            }
            if(accessible)continue;
            int approach=-1,road=-1;double best=Double.POSITIVE_INFINITY;
            for(int i:boundary) {int nearest=t.nearest(i,j->t.roads[j],rules.maximumConnectionGap());
                if(nearest>=0&&t.gap(i,nearest)<best){approach=i;road=nearest;best=t.gap(i,nearest);}
            }
            add(CityProposal.Problem.ISOLATED_BUILDING,CityProposal.Solution.ACCESS,seed,road,approach,
                    "U půdorysu není rozpoznaná přístupová komunikace napojená na silnici v limitu "+rules.accessDistance()+" kroků. Polohy vstupních dveří nejsou známé.",
                    List.of("Navrhnout pěší přístup od sítě k okraji budovy.","Před realizací ověřit skutečný vstup a bezbariérovost."),List.of(),(byte)0,Double.POSITIVE_INFINITY,best);
        }
    }
    private void plots(RoadNetwork network) {
        for(var plot:network.plots())if(plot.area()>=rules.minimumParkingArea()) {
            if(counts.getOrDefault(CityProposal.Problem.UNUSED_LAND,0)>=8)return;
            int size=(int)Math.ceil(Math.sqrt(rules.minimumParkingArea()));int center=plot.representative(),left=center%t.w-size/2,top=center/t.w-size/2;
            List<Integer> area=new ArrayList<>();
            for(int dz=0;dz<size;dz++)for(int dx=0;dx<size;dx++) {
                int x=left+dx,z=top+dz;if(x<0||x>=t.w||z<0||z>=t.d)continue;
                int i=z*t.w+x;if(s.category(i)==Category.LAND&&t.known(i))area.add(i);
            }
            if(area.size()<rules.minimumParkingArea())continue;
            int parking=t.nearest(center,j->s.category(j)==Category.PARKING,24);
            if(parking<0)add(CityProposal.Problem.UNUSED_LAND,CityProposal.Solution.PARKING,center,center,center,
                    "Souvislá volná plocha má "+plot.area()+" buněk a poblíž není rozpoznané parkoviště. Potřeba parkování není měřená.",
                    List.of("Vymezit koncepční parkovací plochu "+area.size()+" buněk.","Ověřit poptávku, vjezd, pěší přístup a odvodnění."),area,(byte)0,0,0);
        }
    }
    private void detours(RoadNetwork network) {
        List<Integer> samples=new ArrayList<>(network.deadEnds());
        int next=0;for(int i=0;i<t.n&&samples.size()<64;i++)if(t.skeleton[i]&&!t.boundary(i)&&next++%8==0)samples.add(i);
        if(samples.size()>64)samples=samples.subList(0,64);
        for(int k=0;k<samples.size();k++) {
            CityTopology.cancel();int a=samples.get(k);int[] distance=t.distances(a,false,s.roadDirections);
            for(int l=k+1;l<samples.size();l++) {
                int b=samples.get(l);double gap=t.gap(a,b);
                if(gap<3||gap>rules.maximumConnectionGap()||distance[b]<8||distance[b]<=gap*rules.detourRatio())continue;
                boolean end=network.deadEnds().contains(a)||network.deadEnds().contains(b);
                add(end?CityProposal.Problem.POOR_CONNECTION:CityProposal.Problem.DETOUR,end?CityProposal.Solution.DEAD_END:CityProposal.Solution.CONNECTOR,a,a,b,
                        "Stávající cesta měří "+distance[b]+" kroků, přímá vzdálenost je "+Math.round(gap)+" bloků; poměr překračuje "+rules.detourRatio()+".",
                        List.of(end?"Prověřit napojení slepého konce.":"Prověřit zkrácení novou spojovací ulicí.","Ověřit proveditelnou trasu podle sklonu, šířky a ochran."),List.of(),(byte)0,distance[b],gap);
                if(counts.getOrDefault(CityProposal.Problem.DETOUR,0)>=8&&counts.getOrDefault(CityProposal.Problem.POOR_CONNECTION,0)>=8)return;
            }
        }
    }
    private void oneWays() {
        boolean[] seen=new boolean[t.n];
        for(int seed=0;seed<t.n;seed++)if(t.roads[seed]&&s.roadDirections[seed]!=0&&!seen[seed]) {
            if(counts.getOrDefault(CityProposal.Problem.ONE_WAY,0)>=8)return;
            CityTopology.cancel();byte direction=s.roadDirections[seed];int head=0,tail=1;t.queue[0]=seed;seen[seed]=true;List<Integer> area=new ArrayList<>();
            int low=seed,high=seed;
            while(head<tail) {int i=t.queue[head++];area.add(i);
                if((direction%2==1?i%t.w:i/t.w)<(direction%2==1?low%t.w:low/t.w))low=i;
                if((direction%2==1?i%t.w:i/t.w)>(direction%2==1?high%t.w:high/t.w))high=i;
                for(int j:t.neighbors(i))if(t.roads[j]&&!seen[j]&&s.roadDirections[j]==direction){seen[j]=true;t.queue[tail++]=j;}
            }
            if(area.size()<3||low==high)continue;
            int from=direction<=2?high:low,to=direction<=2?low:high;int before=t.distances(from,true,s.roadDirections)[to];
            if(before>=0&&before<=t.gap(from,to)*rules.detourRatio())continue;
            byte[] reversed=s.roadDirections.clone();for(int i:area)reversed[i]=(byte)(direction<=2?direction+2:direction-2);
            int after=t.distances(from,true,reversed)[to];if(after<0)continue;
            add(CityProposal.Problem.ONE_WAY,CityProposal.Solution.REVERSE_ONE_WAY,seed,from,to,
                    "Ručně označená jednosměrka brání zpětnému přístupu nebo vyžaduje dlouhou objížďku. Obrácení umožní tento směr, ale omezení přesune do opačného směru.",
                    List.of("Prověřit obrácení směru označeného úseku.","Dopravní rozhodnutí: ověřit i opačný směr, značení, vjezdy a přednosti."),area,direction,before<0?Double.POSITIVE_INFINITY:before,t.gap(from,to));
        }
    }
    public static CityProposal.Preview preview(Survey survey,CityProposal proposal,OptimizationRules rules,PlanningSettings settings) {
        CityTopology.cancel();Map<Integer,CityProposal.Change> changes=new LinkedHashMap<>();String limitation="";double after=0;Set<Long> outsideCells=new HashSet<>();
        if(proposal.solution().routed()) {
            if(proposal.from()<0||proposal.to()<0)return impact(survey,proposal,changes,"V dosahu není nalezen použitelný konec přístupové cesty.",false,0,0);
            int width=proposal.solution()==CityProposal.Solution.SIDEWALK||proposal.solution()==CityProposal.Solution.ACCESS?1:rules.minimumRoadWidth();
            var config=new PlanningSettings(settings.maxSlopePercent(),width,settings.avoidBuildings(),settings.bridges(),settings.protectForests(),settings.alignment());
            var variant=new RoadPlanner(survey,config).planVariant(proposal.from(),proposal.to(),RoadPlan.Objective.BUILDINGS);
            if(!variant.found())return impact(survey,proposal,changes,variant.failure(),false,0,0);
            after=variant.metrics().length();int radius=width/2,w=survey.bounds.width();
            for(var p:variant.points())for(int dz=-radius;dz<=radius;dz++)for(int dx=-radius;dx<=radius;dx++) {
                if(dz==-radius&&dx==-radius)CityTopology.cancel();
                int x=p.x()-survey.bounds.minX()+dx,z=p.z()-survey.bounds.minZ()+dz;
                if(x<0||x>=w||z<0||z>=survey.bounds.depth()){outsideCells.add(((long)x<<32)^(z&0xFFFFFFFFL));continue;}
                int i=z*w+x;Category c=survey.category(i);
                // A sidewalk may cross a road; leave the existing road surface unchanged in the conceptual after-view.
                Category target=proposal.solution().category()==Category.SIDEWALK&&RoadNetwork.road(c)?c:proposal.solution().category();
                changes.put(i,new CityProposal.Change(i,target,p.y(),survey.roadDirections[i]));
            }
            if(Double.isFinite(proposal.beforeDistance())&&after>=proposal.beforeDistance())limitation="Trasa splňuje omezení, ale ve zvolené podobě stávající objížďku nezkracuje.";
        } else {
            int radius=proposal.solution()==CityProposal.Solution.WIDEN?rules.minimumRoadWidth()/2:proposal.solution()==CityProposal.Solution.JUNCTION?Math.max(2,rules.minimumRoadWidth()/2):0;
            for(int center:proposal.area())for(int dz=-radius;dz<=radius;dz++)for(int dx=-radius;dx<=radius;dx++) {
                if(dz==-radius&&dx==-radius)CityTopology.cancel();
                int w=survey.bounds.width(),x=center%w+dx,z=center/w+dz;
                if(x<0||x>=w||z<0||z>=survey.bounds.depth()){outsideCells.add(((long)x<<32)^(z&0xFFFFFFFFL));continue;}
                int i=z*w+x;byte direction=proposal.beforeDirection();
                if(proposal.solution()==CityProposal.Solution.REVERSE_ONE_WAY)direction=(byte)(direction<=2?direction+2:direction-2);else direction=survey.roadDirections[i];
                changes.put(i,new CityProposal.Change(i,proposal.solution()==CityProposal.Solution.REVERSE_ONE_WAY?survey.category(i):proposal.solution().category(),survey.heights[center]+1.0,direction));
            }
            if(proposal.solution()==CityProposal.Solution.REVERSE_ONE_WAY) {
                byte[] reversed=survey.roadDirections.clone();for(var change:changes.values())reversed[change.index()]=change.direction();
                int distance=new CityTopology(survey).distances(proposal.from(),true,reversed)[proposal.to()];after=distance<0?Double.POSITIVE_INFINITY:distance;
                limitation="Pouze návrh dopravního režimu; změna může zhoršit opačný směr. Vyžaduje ruční posouzení.";
            }
            if(proposal.solution()==CityProposal.Solution.JUNCTION)limitation="Koncepční prostor přestavby. Geometrie, sklon rampy, rozhled a přednost musí být dořešeny.";
            if(proposal.solution()==CityProposal.Solution.PARKING)limitation="Koncepční plocha bez návrhu vjezdu, počtu stání a ověření poptávky.";
        }
        boolean feasible=true;
        for(var change:changes.values()) {
            int i=change.index();var c=survey.category(i);
            if(survey.protectedLand.get(i)||c==Category.UNKNOWN||c==Category.EMPTY||survey.heights[i]==Short.MIN_VALUE
                    ||(settings.avoidBuildings()&&c==Category.BUILDING)||(settings.protectForests()&&c==Category.FOREST)
                    ||(!settings.bridges()&&c==Category.WATER))feasible=false;
        }
        if(!outsideCells.isEmpty())feasible=false;
        if(!feasible)limitation="Záměr koliduje s ochranou, zakázaným povrchem nebo hranicí dat. "+limitation;
        return impact(survey,proposal,changes,limitation,feasible,after,outsideCells.size());
    }
    private static CityProposal.Preview impact(Survey s,CityProposal p,Map<Integer,CityProposal.Change> changes,String limitation,boolean feasible,double after,int outside) {
        int changed=0,buildings=0,forest=0,water=0,protectedCells=0,unknown=0;double earth=0;
        for(var c:changes.values()) {
            var before=s.category(c.index());if(before!=c.category()||s.roadDirections[c.index()]!=c.direction())changed++;
            if(before==Category.BUILDING)buildings++;if(before==Category.FOREST)forest++;if(before==Category.WATER)water++;
            if(s.protectedLand.get(c.index()))protectedCells++;
            if(s.heights[c.index()]==Short.MIN_VALUE||before==Category.UNKNOWN||before==Category.EMPTY)unknown++;
            else if(p.solution()!=CityProposal.Solution.REVERSE_ONE_WAY)earth+=Math.abs(s.heights[c.index()]+1-c.y());
        }
        return new CityProposal.Preview(p,List.copyOf(changes.values()),new CityProposal.Impact(changes.size(),changed,buildings,forest,water,protectedCells,unknown,earth,outside),limitation,feasible,after);
    }
}
