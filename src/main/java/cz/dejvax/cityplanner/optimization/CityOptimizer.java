package cz.dejvax.cityplanner.optimization;

import cz.dejvax.cityplanner.Texts;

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
    private final BitSet protectedCells;
    private final int[] componentSizes;
    private final List<CityProposal> proposals=new ArrayList<>();
    private final EnumMap<CityProposal.Problem,Integer> counts=new EnumMap<>(CityProposal.Problem.class);
    public CityOptimizer(Survey snapshot,OptimizationRules rules) {
        s=snapshot;this.rules=rules;t=new CityTopology(s);protectedCells=SiteConstraints.protectedCells(s);
        componentSizes=new int[t.n];for(int c:t.components)if(c>=0)componentSizes[c]++;
    }
    public Report analyze() {
        RoadNetwork network=RoadNetwork.analyze(s);
        for(var link:network.suggestions())if(link.reason().contains(Texts.get("cityplanner.legacy.350"))&&link.distance()<=rules.maximumConnectionGap())
            add(CityProposal.Problem.MISSING_LINK,CityProposal.Solution.CONNECTOR,link.from(),link.from(),link.to(),
                    Texts.get("cityplanner.legacy.303"),List.of(Texts.get("cityplanner.legacy.304"),Texts.get("cityplanner.legacy.305")),List.of(),(byte)0,Double.POSITIVE_INFINITY,link.distance());
        narrow();junctions();sidewalks();buildings();detours(network);oneWays();
        // A vacant parcel is evidence of available land, not evidence that more parking is needed.
        // Validate the full geometry of a bounded set before exposing recommendations in either UI.
        proposals.sort(Comparator.comparingDouble(this::score).reversed().thenComparingInt(CityProposal::location));
        record Assessed(CityProposal proposal,double quality,Set<Integer> cells) {}
        List<Assessed> assessed=new ArrayList<>();int checked=0;
        for(var proposal:proposals) {
            CityTopology.cancel();if(++checked>24)break;
            var preview=preview(s,proposal,rules,PlanningSettings.defaults());
            if(!preview.feasible()||preview.changes().isEmpty())continue;
            if(Double.isFinite(proposal.beforeDistance())&&proposal.beforeDistance()>0&&proposal.solution().routed()
                    &&proposal.beforeDistance()-preview.afterDistance()<8)continue;
            String reason=proposal.reason();
            if(proposal.solution().routed())reason+=Texts.get("cityplanner.analysis.verified")+Math.round(preview.afterDistance())
                    +Texts.get("cityplanner.analysis.earthwork")+Math.round(preview.impact().earthwork())+".";
            var explained=new CityProposal(proposal.id(),proposal.problem(),proposal.solution(),proposal.location(),proposal.from(),proposal.to(),
                    reason,proposal.changes(),proposal.area(),proposal.beforeDirection(),proposal.beforeDistance(),proposal.directDistance());
            Set<Integer> cells=new HashSet<>();for(var change:preview.changes())cells.add(change.index());
            double quality=score(proposal)-(proposal.solution().routed()?preview.afterDistance()*.3:0)
                    -preview.impact().earthwork()*.1-preview.impact().changedSurface()*.02;
            if(quality>=25)assessed.add(new Assessed(explained,quality,cells));
        }
        assessed.sort(Comparator.comparingDouble(Assessed::quality).reversed().thenComparingInt(a->a.proposal().location()));
        List<CityProposal> selected=new ArrayList<>();List<Set<Integer>> selectedCells=new ArrayList<>();
        for(var a:assessed){
            if(selected.stream().anyMatch(p->overlaps(p,a.proposal())))continue;
            if(selectedCells.stream().anyMatch(c->a.cells().stream().filter(c::contains).count()>Math.min(c.size(),a.cells().size())*.25))continue;
            selected.add(a.proposal());selectedCells.add(a.cells());if(selected.size()==5)break;
        }
        int annotations=0;for(byte b:s.roadDirections)if(b!=0)annotations++;
        return new Report(selected,network.components().size(),annotations,
                Texts.get("cityplanner.legacy.302"));
    }
    private void add(CityProposal.Problem problem,CityProposal.Solution solution,int location,int from,int to,String reason,List<String> changes,List<Integer> area,byte direction,double before,double direct) {
        if(counts.getOrDefault(problem,0)>=8)return;
        if(solution.routed()&&!Double.isFinite(RecommendationQuality.corridor(s,protectedCells,from,to,
                solution==CityProposal.Solution.SIDEWALK||solution==CityProposal.Solution.ACCESS?0:rules.minimumRoadWidth()/2)))return;
        for(var prior:proposals)if(prior.problem()==problem&&t.gap(prior.location(),location)<4)return;
        counts.merge(problem,1,Integer::sum);
        proposals.add(new CityProposal(proposals.size(),problem,solution,location,from,to,reason,changes,area,direction,before,direct));
    }
    private boolean overlaps(CityProposal a,CityProposal b) {
        if(t.gap(a.location(),b.location())<8)return true;
        if(a.solution().routed()&&b.solution().routed())return RecommendationQuality.overlaps(s,a.from(),a.to(),b.from(),b.to());
        if(!a.area().isEmpty()&&!b.area().isEmpty()){
            Set<Integer> cells=new HashSet<>(a.area());long overlap=b.area().stream().filter(cells::contains).count();
            return overlap>Math.min(a.area().size(),b.area().size())*.25;
        }
        return false;
    }
    private double score(CityProposal p) {
        double benefit=switch(p.problem()) {
            case MISSING_LINK -> 80;
            case DETOUR,POOR_CONNECTION -> 45+(Double.isFinite(p.beforeDistance())?Math.min(100,p.beforeDistance()-p.directDistance()):10);
            case ISOLATED_BUILDING -> 55;
            case JUNCTION -> 70;
            case NARROW_ROAD -> 15+Math.min(30,p.area().size());
            case SIDEWALK_GAP -> 30;
            case ONE_WAY -> 85;
            case UNUSED_LAND -> 0;
        };
        if(p.problem()==CityProposal.Problem.MISSING_LINK){
            int a=t.components[p.from()],b=t.components[p.to()],small=a>=0&&b>=0?Math.min(componentSizes[a],componentSizes[b]):0;
            benefit+=Math.log1p(small)*8;
        }
        if(p.solution().routed())benefit+=RecommendationQuality.corridor(s,protectedCells,p.from(),p.to(),0);
        return benefit;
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
            if(area.size()<8)continue;
            add(CityProposal.Problem.NARROW_ROAD,CityProposal.Solution.WIDEN,seed,seed,seed,
                    Texts.get("cityplanner.legacy.328")+width+Texts.get("cityplanner.legacy.329")+rules.minimumRoadWidth()+Texts.get("cityplanner.legacy.330"),
                    List.of(Texts.get("cityplanner.legacy.331")+rules.minimumRoadWidth()+Texts.get("cityplanner.legacy.332"),Texts.get("cityplanner.legacy.333")),area,(byte)0,0,0);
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
                        close?Texts.get("cityplanner.legacy.334")+rules.junctionSpacing()+Texts.get("cityplanner.legacy.335"):Texts.get("cityplanner.legacy.336"),
                        List.of(Texts.get("cityplanner.legacy.337"),Texts.get("cityplanner.legacy.338")),List.of(i),(byte)0,0,0);
            }
        }
        // Adjacent road surfaces separated vertically are a disconnected physical tie-in, not a valid junction.
        for(int i=0;i<t.n;i++)if(t.roads[i])for(int j:t.neighbors(i))if(j>i&&t.roads[j]&&Math.abs(s.heights[i]-s.heights[j])>1)
            add(CityProposal.Problem.POOR_CONNECTION,CityProposal.Solution.JUNCTION,i,i,j,
                    Texts.get("cityplanner.legacy.307")+Math.abs(s.heights[i]-s.heights[j])+Texts.get("cityplanner.legacy.308"),
                    List.of(Texts.get("cityplanner.legacy.309"),Texts.get("cityplanner.legacy.310")),List.of(i,j),(byte)0,0,t.gap(i,j));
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
                    Texts.get("cityplanner.legacy.316")+Math.round(t.gap(end,join))+Texts.get("cityplanner.legacy.332"),
                    List.of(Texts.get("cityplanner.legacy.317"),Texts.get("cityplanner.legacy.318")),List.of(),(byte)0,Double.POSITIVE_INFINITY,t.gap(end,join));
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
                    else {if(t.access[j]>=0)accessible=true;if(t.known(j))boundary.add(j);}
                }
            }
            if(accessible||tail<9||boundary.stream().anyMatch(t::boundary))continue;
            int approach=-1,road=-1;double best=Double.POSITIVE_INFINITY;
            for(int i:boundary) {int nearest=t.nearest(i,j->t.roads[j],rules.maximumConnectionGap());
                if(nearest>=0&&t.gap(i,nearest)<best){approach=i;road=nearest;best=t.gap(i,nearest);}
            }
            add(CityProposal.Problem.ISOLATED_BUILDING,CityProposal.Solution.ACCESS,seed,road,approach,
                    Texts.get("cityplanner.analysis.no_access"),
                    List.of(Texts.get("cityplanner.legacy.321"),Texts.get("cityplanner.legacy.322")),List.of(),(byte)0,Double.POSITIVE_INFINITY,best);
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
                        Texts.get("cityplanner.legacy.311")+distance[b]+Texts.get("cityplanner.legacy.312")+Math.round(gap)+Texts.get("cityplanner.legacy.313")+rules.detourRatio()+".",
                        List.of(end?Texts.get("cityplanner.legacy.306"):Texts.get("cityplanner.legacy.314"),Texts.get("cityplanner.legacy.315")),List.of(),(byte)0,distance[b],gap);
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
                    Texts.get("cityplanner.legacy.339"),
                    List.of(Texts.get("cityplanner.legacy.340"),Texts.get("cityplanner.legacy.341")),area,direction,before<0?Double.POSITIVE_INFINITY:before,t.gap(from,to));
        }
    }
    public static CityProposal.Preview preview(Survey survey,CityProposal proposal,OptimizationRules rules,PlanningSettings settings) {
        CityTopology.cancel();Map<Integer,CityProposal.Change> changes=new LinkedHashMap<>();String limitation="";double after=0;Set<Long> outsideCells=new HashSet<>();
        BitSet protectedCells=SiteConstraints.protectedCells(survey);
        if(proposal.solution().routed()) {
            if(proposal.from()<0||proposal.to()<0)return impact(survey,proposal,changes,Texts.get("cityplanner.legacy.342"),false,0,0);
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
            if(Double.isFinite(proposal.beforeDistance())&&after>=proposal.beforeDistance())limitation=Texts.get("cityplanner.legacy.346");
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
                limitation=Texts.get("cityplanner.legacy.345");
            }
            if(proposal.solution()==CityProposal.Solution.JUNCTION)limitation=Texts.get("cityplanner.legacy.344");
            if(proposal.solution()==CityProposal.Solution.PARKING)limitation=Texts.get("cityplanner.legacy.343");
        }
        boolean feasible=true;
        for(var change:changes.values()) {
            int i=change.index();var c=survey.category(i);
            if(protectedCells.get(i)||c==Category.UNKNOWN||c==Category.EMPTY||survey.heights[i]==Short.MIN_VALUE
                    ||(settings.avoidBuildings()&&c==Category.BUILDING)||(settings.protectForests()&&c==Category.FOREST)
                    ||(!settings.bridges()&&c==Category.WATER))feasible=false;
        }
        if(!outsideCells.isEmpty())feasible=false;
        if(!feasible)limitation=Texts.get("cityplanner.legacy.347")+limitation;
        return impact(survey,proposal,changes,limitation,feasible,after,outsideCells.size());
    }
    private static CityProposal.Preview impact(Survey s,CityProposal p,Map<Integer,CityProposal.Change> changes,String limitation,boolean feasible,double after,int outside) {
        int changed=0,buildings=0,forest=0,water=0,protectedCells=0,unknown=0;double earth=0;
        BitSet protections=SiteConstraints.protectedCells(s);
        for(var c:changes.values()) {
            var before=s.category(c.index());if(before!=c.category()||s.roadDirections[c.index()]!=c.direction())changed++;
            if(before==Category.BUILDING)buildings++;if(before==Category.FOREST)forest++;if(before==Category.WATER)water++;
            if(protections.get(c.index()))protectedCells++;
            if(s.heights[c.index()]==Short.MIN_VALUE||before==Category.UNKNOWN||before==Category.EMPTY)unknown++;
            else if(p.solution()!=CityProposal.Solution.REVERSE_ONE_WAY)earth+=Math.abs(s.heights[c.index()]+1-c.y());
        }
        return new CityProposal.Preview(p,List.copyOf(changes.values()),new CityProposal.Impact(changes.size(),changed,buildings,forest,water,protectedCells,unknown,earth,outside),limitation,feasible,after);
    }
}
