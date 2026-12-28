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
    public static boolean[] skeleton(Survey survey) {
        boolean[] roads=new boolean[survey.bounds.size()];
        for(int i=0;i<roads.length;i++)roads[i]=road(survey.category(i))&&survey.heights[i]!=Short.MIN_VALUE;
        return thin(roads,survey.bounds.width(),survey.bounds.depth());
    }
    static void cancelled() { if (Thread.currentThread().isInterrupted()) throw new CancellationException(); }
    public static RoadNetwork analyze(Survey s) {
        int n = s.bounds.size(), w = s.bounds.width(), d = s.bounds.depth();
        boolean[] roads = new boolean[n]; int[] component = new int[n], queue = new int[n]; Arrays.fill(component, -1);
        List<Integer> roadCells = new ArrayList<>();
        for (int i = 0; i < n; i++) if (road(s.category(i)) && s.heights[i] != Short.MIN_VALUE) { roads[i] = true; roadCells.add(i); }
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
            int count = 0; for (int j : neighbors8(i, w, d)) if (skeleton[j]) count++;
            if (count <= 1) {
                int x = i % w, z = i / w;
                boolean edge = x <= 1 || z <= 1 || x >= w - 2 || z >= d - 2;
                for (int j : neighbors8(i, w, d)) edge |= s.category(j) == Category.UNKNOWN;
                (edge ? boundary : ends).add(i);
            }
        }
        List<Plot> plots = new ArrayList<>(); List<Integer> buildings = new ArrayList<>();
        boolean[] seen = new boolean[n]; int[] buildingGroup = new int[n]; Arrays.fill(buildingGroup, -1);
        for (int seed = 0; seed < n; seed++) {
            if ((seed & 1023) == 0) cancelled();
            Category type = s.category(seed);
            if (seen[seed] || (type != Category.LAND && type != Category.BUILDING) || s.heights[seed] == Short.MIN_VALUE) continue;
            int head = 0, tail = 1, lo = s.heights[seed], hi = lo; queue[0] = seed; seen[seed] = true;
            boolean protectedArea = false; long sumX = 0, sumZ = 0;
            while (head < tail) {
                int i = queue[head++]; protectedArea |= s.protectedLand.get(i);
                sumX += i%w; sumZ += i/w;
                if ((head & 1023) == 0) cancelled();
                if (type == Category.BUILDING) buildingGroup[i] = buildings.size();
                lo = Math.min(lo, s.heights[i]); hi = Math.max(hi, s.heights[i]);
                for (int j : neighbors(i, w, d)) if (!seen[j] && s.category(j) == type && s.heights[j] != Short.MIN_VALUE
                        && (type != Category.LAND || Math.abs(s.heights[j] - s.heights[seed]) <= 2)) {
                    seen[j] = true; queue[tail++] = j;
                }
            }
            if (type == Category.LAND && tail >= 16 && hi - lo <= 4 && !protectedArea) {
                double cx = (double)sumX/tail, cz = (double)sumZ/tail, best = Double.POSITIVE_INFINITY; int representative = seed;
                for (int k=0;k<tail;k++) {
                    int i=queue[k]; double gap=Math.hypot(i%w-cx,i/w-cz);
                    if (gap<best) { representative=i;best=gap; }
                }
                plots.add(new Plot(representative, tail, lo, hi));
            }
            if (type == Category.BUILDING) buildings.add(seed);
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
                if (s.heights[j] == Short.MIN_VALUE || s.category(j) == Category.UNKNOWN) continue;
                if (owner[j] < 0) { owner[j] = owner[i]; origin[j] = origin[i]; distance[j] = distance[i] + 1; queue[tail++] = j; }
                else if (owner[j] != owner[i]) {
                    int a = Math.min(owner[i], owner[j]), b = Math.max(owner[i], owner[j]); long key = ((long)a << 32) | b;
                    var link = connection(s, origin[i], origin[j], Texts.get("cityplanner.legacy.298"));
                    if (!links.containsKey(key) || links.get(key).distance > link.distance) links.put(key, link);
                }
            }
        }
        List<Integer> isolated = new ArrayList<>(); List<Connection> candidates = new ArrayList<>(links.values());
        int[] nearest = new int[buildings.size()], approaches = new int[buildings.size()]; Arrays.fill(nearest, -1); Arrays.fill(approaches, -1);
        for (int i = 0; i < n; i++) if (buildingGroup[i] >= 0 && owner[i] >= 0) {
            int group = buildingGroup[i];
            if (nearest[group] < 0 || distance[i] < distance[nearest[group]]) nearest[group] = i;
            for (int j : neighbors(i, w, d)) if (s.category(j) != Category.BUILDING && owner[j] >= 0
                    && (approaches[group] < 0 || distance[j] < distance[approaches[group]])) approaches[group] = j;
        }
        for (int group = 0; group < buildings.size(); group++) if (nearest[group] < 0 || distance[nearest[group]] > 16) {
            isolated.add(buildings.get(group)); int target = approaches[group];
            if (target >= 0) candidates.add(connection(s, origin[target], target, Texts.get("cityplanner.legacy.301")));
        }
        for (var plot : plots) if (owner[plot.representative] >= 0 && distance[plot.representative] >= 6)
            candidates.add(connection(s, origin[plot.representative], plot.representative, Texts.get("cityplanner.legacy.300")));
        // Dead ends can be connected to another nearby branch, but not back to their own immediate approach.
        int consideredEnds = 0;
        for (int i : ends) {
            if (++consideredEnds > 64) break;
            cancelled(); int join = -1; double best = 64;
            for (int j : roadCells) {
                double gap = gap(s, i, j);
                if (gap < 10 || gap >= best) continue;
                // Keep joins only when a clear land gap exists along the direct chord.
                int mx = (s.bounds.x(i) + s.bounds.x(j)) / 2 - s.bounds.minX();
                int mz = (s.bounds.z(i) + s.bounds.z(j)) / 2 - s.bounds.minZ();
                if (!roads[mz * w + mx]) { join = j; best = gap; }
            }
            if (join >= 0) candidates.add(connection(s, i, join, Texts.get("cityplanner.legacy.299")));
            if (candidates.size() > 256) break;
        }
        candidates.sort(Comparator.comparingDouble(Connection::distance).thenComparingInt(Connection::from).thenComparingInt(Connection::to));
        Set<Long> unique = new HashSet<>();
        var suggestions = candidates.stream().filter(c -> unique.add(((long)Math.min(c.from, c.to) << 32) | Math.max(c.from, c.to))).limit(24).toList();
        return new RoadNetwork(List.copyOf(components), List.copyOf(ends), List.copyOf(boundary), List.copyOf(plots), List.copyOf(isolated), suggestions);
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
