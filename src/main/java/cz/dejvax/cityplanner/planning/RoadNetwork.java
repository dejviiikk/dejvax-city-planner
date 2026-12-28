package cz.dejvax.cityplanner.planning;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.scan.*;
import java.util.*;
import java.util.concurrent.CancellationException;

/** Survey-space analysis only. Road components refer to recognized surfaces, not verified traffic connectivity. */
public record RoadNetwork(List<Component> components, List<Integer> deadEnds, List<Integer> boundaryEnds,
                          List<Plot> plots, List<Integer> isolatedBuildings, List<Connection> suggestions) {
    public record Component(int id, int cells, int representative) {}
    public record Plot(int representative, int area, int minY, int maxY) {}
    public record Connection(int from, int to, String reason, double distance) {}
    public static boolean road(Category type) { return type == Category.ROAD || type == Category.PARKING; }
    public static boolean recognizedRoad(Survey s,int i) {
        return road(s.category(i))&&SiteConstraints.known(s,i)
                &&(s.overrides[i]>=0||s.confidence[i]==0||s.confidence[i]>=55);
    }
    public static boolean[] skeleton(Survey survey) {
        boolean[] roads=new boolean[survey.bounds.size()];
        for(int i=0;i<roads.length;i++)roads[i]=recognizedRoad(survey,i);
        return thin(roads,survey.bounds.width(),survey.bounds.depth());
    }
    static void cancelled() { if (Thread.currentThread().isInterrupted()) throw new CancellationException(); }
    public static RoadNetwork analyze(Survey s) {
        int n = s.bounds.size(), w = s.bounds.width(), d = s.bounds.depth();
        BitSet protectedCells=SiteConstraints.protectedCells(s);
        boolean[] roads = new boolean[n]; int[] component = new int[n], queue = new int[n]; Arrays.fill(component, -1);
        List<Integer> roadCells = new ArrayList<>();
        for (int i = 0; i < n; i++) if (recognizedRoad(s,i)) { roads[i] = true; roadCells.add(i); }
        List<Component> components = new ArrayList<>();
        for (int seed : roadCells) {
            cancelled(); if (component[seed] >= 0) continue;
            int id = components.size(), head = 0, tail = 1; queue[0] = seed; component[seed] = id;
            while (head < tail) {
                int i = queue[head++]; if ((head & 1023) == 0) cancelled();
                for (int j : neighbors(i, w, d)) if (roads[j] && component[j] < 0 && Math.abs(s.heights[i] - s.heights[j]) <= 1) {
                    component[j] = id; queue[tail++] = j;
                }
            }
            components.add(new Component(id, tail, seed));
        }
        boolean[] skeleton = thin(roads, w, d);
        List<Integer> ends = new ArrayList<>(), boundary = new ArrayList<>();
        for (int i = 0; i < n; i++) if (skeleton[i]) {
            int count = 0; for (int j : neighbors8(i, w, d)) if (skeleton[j]&&component[j]==component[i]) count++;
            if (count <= 1) {
                int x = i % w, z = i / w;
                boolean edge = x <= 1 || z <= 1 || x >= w - 2 || z >= d - 2;
                int horizontal=1,vertical=1;
                for(int k=1;k<=15&&x-k>=0&&roads[i-k];k++)horizontal++;
                for(int k=1;k<=15&&x+k<w&&roads[i+k];k++)horizontal++;
                for(int k=1;k<=15&&z-k>=0&&roads[i-k*w];k++)vertical++;
                for(int k=1;k<=15&&z+k<d&&roads[i+k*w];k++)vertical++;
                int margin=Math.max(3,Math.min(horizontal,vertical)/2+2);
                for(int dz=-margin;dz<=margin;dz++)for(int dx=-margin;dx<=margin;dx++) {
                    int nx=x+dx,nz=z+dz;
                    edge |= nx<0||nz<0||nx>=w||nz>=d||!SiteConstraints.known(s,nz*w+nx);
                }
                (edge ? boundary : ends).add(i);
            }
        }
        ends=clusterEnds(s,ends,component);boundary=clusterEnds(s,boundary,component);
        List<Plot> plots = new ArrayList<>(); List<Integer> buildings = new ArrayList<>();
        boolean[] seen = new boolean[n]; int[] buildingGroup = new int[n]; Arrays.fill(buildingGroup, -1);
        for (int seed = 0; seed < n; seed++) {
            if ((seed & 1023) == 0) cancelled();
            Category type = s.category(seed);
            if (seen[seed] || (type != Category.LAND && type != Category.BUILDING) || s.heights[seed] == Short.MIN_VALUE) continue;
            int head = 0, tail = 1, lo = s.heights[seed], hi = lo; queue[0] = seed; seen[seed] = true;
            boolean protectedArea = false, incomplete=false; long sumX = 0, sumZ = 0;
            int minX=w,maxX=0,minZ=d,maxZ=0,frontage=0;
            while (head < tail) {
                int i = queue[head++]; protectedArea |= protectedCells.get(i);
                minX=Math.min(minX,i%w);maxX=Math.max(maxX,i%w);minZ=Math.min(minZ,i/w);maxZ=Math.max(maxZ,i/w);
                incomplete|=i%w==0||i%w==w-1||i/w==0||i/w==d-1;
                for(int j:neighbors(i,w,d)){incomplete|=!SiteConstraints.known(s,j);if(roads[j])frontage++;}
                sumX += i%w; sumZ += i/w;
                if ((head & 1023) == 0) cancelled();
                if (type == Category.BUILDING) buildingGroup[i] = buildings.size();
                lo = Math.min(lo, s.heights[i]); hi = Math.max(hi, s.heights[i]);
                for (int j : neighbors(i, w, d)) if (!seen[j] && s.category(j) == type && s.heights[j] != Short.MIN_VALUE) {
                    seen[j] = true; queue[tail++] = j;
                }
            }
            if (type == Category.LAND && tail >= 64 && tail<=4096 && hi - lo <= 2 && !protectedArea && !incomplete
                    &&maxX-minX>=7&&maxZ-minZ>=7&&tail>=(maxX-minX+1)*(maxZ-minZ+1)*.55&&frontage>=4) {
                double cx = (double)sumX/tail, cz = (double)sumZ/tail, best = Double.POSITIVE_INFINITY; int representative = seed;
                for (int k=0;k<tail;k++) {
                    int i=queue[k]; double gap=Math.hypot(i%w-cx,i/w-cz);
                    if (gap<best) { representative=i;best=gap; }
                }
                plots.add(new Plot(representative, tail, lo, hi));
            }
            if (type == Category.BUILDING && tail>=9 && !incomplete) buildings.add(seed);
            else if(type==Category.BUILDING)for(int k=0;k<tail;k++)buildingGroup[queue[k]]=-1;
        }
        // Multi-source breadth-first propagation finds nearby components in O(area), without O(roads²) comparisons.
        int[] owner = new int[n], origin = new int[n], distance = new int[n]; Arrays.fill(owner, -1);
        int head = 0, tail = 0;
        for (int i : roadCells) { owner[i] = component[i]; origin[i] = i; queue[tail++] = i; }
        Map<Long, Connection> links = new HashMap<>();
        while (head < tail) {
            if ((head & 1023) == 0) cancelled();
            int i = queue[head++];
            for (int j : neighbors(i, w, d)) {
                Category c=s.category(j);
                if (!SiteConstraints.known(s,j)||protectedCells.get(j)||c==Category.FOREST||c==Category.WATER||c==Category.FARMLAND
                        ||c==Category.FENCE||Math.abs(s.heights[i]-s.heights[j])>1) continue;
                if (owner[j] < 0) { owner[j] = owner[i]; origin[j] = origin[i]; distance[j] = distance[i] + 1; queue[tail++] = j; }
                else if (owner[j] != owner[i]) {
                    int a = Math.min(owner[i], owner[j]), b = Math.max(owner[i], owner[j]); long key = ((long)a << 32) | b;
                    var link = connection(s, origin[i], origin[j], Texts.get("cityplanner.legacy.298"));
                    if(link.distance()<=64) {
                        double quality=RecommendationQuality.corridor(s,protectedCells,link.from(),link.to(),1);
                        var prior=links.get(key);
                        if(Double.isFinite(quality)&&(prior==null||quality>RecommendationQuality.corridor(s,protectedCells,prior.from(),prior.to(),1)))links.put(key,link);
                    }
                }
            }
        }
        List<Integer> isolated = new ArrayList<>(); List<Connection> candidates = new ArrayList<>(links.values());
        boolean[] access=new boolean[n],served=new boolean[buildings.size()];head=tail=0;
        for(int i:roadCells){access[i]=true;queue[tail++]=i;}
        while(head<tail){
            int i=queue[head++];if((head&1023)==0)cancelled();
            for(int j:neighbors(i,w,d))if(!access[j]&&SiteConstraints.known(s,j)
                    &&(road(s.category(j))||s.category(j)==Category.SIDEWALK||s.category(j)==Category.DRIVEWAY)
                    &&Math.abs(s.heights[i]-s.heights[j])<=1){access[j]=true;queue[tail++]=j;}
        }
        int[] nearest = new int[buildings.size()], approaches = new int[buildings.size()]; Arrays.fill(nearest, -1); Arrays.fill(approaches, -1);
        for (int i = 0; i < n; i++) if (buildingGroup[i] >= 0) {
            int group = buildingGroup[i];
            for(int j:neighbors(i,w,d))if(access[j])served[group]=true;
            if(owner[i]<0)continue;
            if (nearest[group] < 0 || distance[i] < distance[nearest[group]]) nearest[group] = i;
            for (int j : neighbors(i, w, d)) if (s.category(j) != Category.BUILDING && owner[j] >= 0
                    && (approaches[group] < 0 || distance[j] < distance[approaches[group]])) approaches[group] = j;
        }
        for (int group = 0; group < buildings.size(); group++) if (!served[group]) {
            isolated.add(buildings.get(group)); int target = approaches[group];
            if (target >= 0) candidates.add(connection(s, origin[target], target, Texts.get("cityplanner.legacy.301")));
        }
        // Same-component shortcuts belong to the optimizer, which measures actual graph detours.
        candidates.removeIf(c->c.distance()>64||c.distance()<3
                ||component[c.from()]<0||components.get(component[c.from()]).cells()<12
                ||component[c.to()]>=0&&components.get(component[c.to()]).cells()<12
                ||!Double.isFinite(RecommendationQuality.corridor(s,protectedCells,c.from(),c.to(),1)));
        candidates.sort(Comparator.<Connection>comparingDouble(c->
                RecommendationQuality.corridor(s,protectedCells,c.from(),c.to(),1)
                        +Math.log1p(components.get(component[c.from()]).cells())*8
                        +(component[c.to()]>=0?Math.log1p(components.get(component[c.to()]).cells())*8:0)).reversed()
                .thenComparingInt(Connection::from).thenComparingInt(Connection::to));
        List<Connection> suggestions=new ArrayList<>();
        for(var c:candidates)if(suggestions.stream().noneMatch(p->RecommendationQuality.overlaps(s,p.from(),p.to(),c.from(),c.to()))) {
            suggestions.add(c);if(suggestions.size()==5)break;
        }
        return new RoadNetwork(List.copyOf(components), List.copyOf(ends), List.copyOf(boundary), List.copyOf(plots), List.copyOf(isolated), List.copyOf(suggestions));
    }
    private static List<Integer> clusterEnds(Survey s,List<Integer> ends,int[] components) {
        record Bucket(int component,int x,int z) {}
        List<Integer> result=new ArrayList<>();Map<Bucket,List<Integer>> buckets=new HashMap<>();int w=s.bounds.width();
        for(int i:ends){
            cancelled();int x=i%w/6,z=i/w/6,c=components[i];boolean duplicate=false;
            for(int dz=-1;dz<=1;dz++)for(int dx=-1;dx<=1;dx++){
                var nearby=buckets.get(new Bucket(c,x+dx,z+dz));
                if(nearby!=null)for(int other:nearby)if(gap(s,i,other)<=6)duplicate=true;
            }
            if(!duplicate)result.add(i);
            buckets.computeIfAbsent(new Bucket(c,x,z),k->new ArrayList<>()).add(i);
        }
        return result;
    }
    private static Connection connection(Survey s, int a, int b, String reason) { return new Connection(a, b, reason, gap(s, a, b)); }
    private static double gap(Survey s, int a, int b) { return Math.hypot(s.bounds.x(a) - s.bounds.x(b), s.bounds.z(a) - s.bounds.z(b)); }
    static int[] neighbors(int i, int w, int d) {
        int[] out = new int[4]; int count = 0, x = i % w, z = i / w;
        if (x > 0) out[count++] = i - 1; if (x + 1 < w) out[count++] = i + 1;
        if (z > 0) out[count++] = i - w; if (z + 1 < d) out[count++] = i + w;
        return Arrays.copyOf(out, count);
    }
    private static int[] neighbors8(int i, int w, int d) {
        int[] out = new int[8]; int count = 0, x = i % w, z = i / w;
        for (int dz = -1; dz <= 1; dz++) for (int dx = -1; dx <= 1; dx++)
            if ((dx != 0 || dz != 0) && x + dx >= 0 && x + dx < w && z + dz >= 0 && z + dz < d) out[count++] = i + dz * w + dx;
        return Arrays.copyOf(out, count);
    }
    /** Zhang-Suen thinning removes road width before looking for termini. */
    private static boolean[] thin(boolean[] input, int w, int d) {
        boolean[] mask = input.clone(), remove = new boolean[input.length]; boolean changed;
        do {
            changed = false;
            for (int pass = 0; pass < 2; pass++) {
                cancelled(); Arrays.fill(remove, false);
                for (int z = 1; z < d - 1; z++) for (int x = 1; x < w - 1; x++) {
                    int i = z * w + x; if (!mask[i]) continue;
                    boolean[] p = {mask[i-w], mask[i-w+1], mask[i+1], mask[i+w+1], mask[i+w], mask[i+w-1], mask[i-1], mask[i-w-1]};
                    int count = 0, turns = 0;
                    for (int k = 0; k < 8; k++) { if (p[k]) count++; if (!p[k] && p[(k+1)%8]) turns++; }
                    if (count < 2 || count > 6 || turns != 1) continue;
                    boolean a = pass == 0 ? p[0] && p[2] && p[4] : p[0] && p[2] && p[6];
                    boolean b = pass == 0 ? p[2] && p[4] && p[6] : p[0] && p[4] && p[6];
                    if (!a && !b) remove[i] = true;
                }
                for (int i = 0; i < mask.length; i++) if (remove[i]) { mask[i] = false; changed = true; }
            }
        } while (changed);
        return mask;
    }
}
