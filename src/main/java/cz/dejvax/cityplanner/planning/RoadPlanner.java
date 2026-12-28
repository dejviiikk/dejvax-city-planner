package cz.dejvax.cityplanner.planning;

import cz.dejvax.cityplanner.Texts;

import cz.dejvax.cityplanner.scan.*;
import java.util.*;
import java.util.function.IntConsumer;

/** Direction-aware A* over a surveyed surface. Each edge checks its entire swept road corridor. */
public final class RoadPlanner {
    private static final int[] DX = {1, 1, 0, -1, -1, -1, 0, 1}, DZ = {0, 1, 1, 1, 0, -1, -1, -1};
    private static final int MAX_EXPANSIONS = 400_000;
    private final Survey s;
    private final PlanningSettings settings;
    private final int w, d;
    private final boolean[] blocked;
    private final float[] buildingNear;
    private record Entry(int state, float g, double f) {}
    private record Segment(double length, double earthwork, double buildings, double forests, double water) {}
    public RoadPlanner(Survey snapshot, PlanningSettings settings) {
        s = snapshot; this.settings = settings; w = s.bounds.width(); d = s.bounds.depth();
        blocked = new boolean[s.bounds.size()]; buildingNear = new float[blocked.length];
        int radius = settings.width() / 2;
        BitSet protectedCells=SiteConstraints.protectedCells(s);
        for (int i = 0; i < blocked.length; i++) {
            if ((i & 511) == 0) RoadNetwork.cancelled();
            int x = i % w, z = i / w;
            for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) {
                int nx = x + dx, nz = z + dz;
                if (nx < 0 || nx >= w || nz < 0 || nz >= d) { blocked[i] = true; continue; }
                int j = nz * w + nx; Category type = s.category(j);
                if (s.heights[j] == Short.MIN_VALUE || type == Category.UNKNOWN || type == Category.EMPTY || protectedCells.get(j)
                        || (settings.avoidBuildings() && type == Category.BUILDING)
                        || (settings.protectForests() && type == Category.FOREST) || (!settings.bridges() && type == Category.WATER)) blocked[i] = true;
            }
            // Clearance penalty distinguishes the settlement-friendly option even with building avoidance enabled.
            for (int dz = -4; dz <= 4; dz++) for (int dx = -4; dx <= 4; dx++) {
                int nx = x + dx, nz = z + dz;
                if (nx >= 0 && nx < w && nz >= 0 && nz < d && s.category(nz*w+nx) == Category.BUILDING)
                    buildingNear[i] += 1f / (1 + Math.abs(dx) + Math.abs(dz));
            }
        }
    }
    public RoadPlan plan(int from, int to, IntConsumer progress) {
        return planVia(from,to,List.of(),progress);
    }
    public RoadPlan planVia(int from,int to,List<Integer> waypoints,IntConsumer progress){
        if(waypoints.size()>16)throw new IllegalArgumentException("Maximum 16 waypoints");
        List<Integer> stops=new ArrayList<>();stops.add(from);stops.addAll(waypoints);stops.add(to);
        List<RoadPlan.Variant> variants = new ArrayList<>();
        for (var objective : RoadPlan.Objective.values()) {
            RoadNetwork.cancelled();List<RoadPlan.Point> points=new ArrayList<>();double length=0,slope=0,earth=0;int buildings=0,forest=0,water=0;String failure="";
            for(int leg=1;leg<stops.size();leg++){
                var part=search(stops.get(leg-1),stops.get(leg),objective);
                if(!part.found()){failure=Texts.get("cityplanner.legacy.349")+leg+": "+part.failure();break;}
                points.addAll(points.isEmpty()?part.points():part.points().subList(1,part.points().size()));
                var m=part.metrics();length+=m.length();slope=Math.max(slope,m.maxSlopePercent());earth+=m.earthwork();buildings+=m.buildingCells();forest+=m.forestCells();water+=m.waterCells();
            }
            variants.add(failure.isEmpty()?new RoadPlan.Variant(objective,List.copyOf(points),new RoadPlan.Metrics(length,slope,earth,buildings,forest,water),""):failure(objective,failure));progress.accept(variants.size());
        }
        return new RoadPlan(from, to, settings, variants);
    }
    public RoadPlan.Variant planVariant(int from,int to,RoadPlan.Objective objective) {
        RoadNetwork.cancelled(); return search(from,to,objective);
    }
    private RoadPlan.Variant failure(RoadPlan.Objective objective, String text) { return new RoadPlan.Variant(objective, List.of(), null, text); }
    private RoadPlan.Variant search(int from, int to, RoadPlan.Objective objective) {
        if (from < 0 || to < 0 || from >= blocked.length || to >= blocked.length || from == to)
            return failure(objective, Texts.get("cityplanner.legacy.294"));
        if (blocked[from] || blocked[to]) return failure(objective, Texts.get("cityplanner.legacy.295"));
        int states = blocked.length * 8;
        float[] costs = new float[states]; Arrays.fill(costs, Float.POSITIVE_INFINITY);
        int[] previous = new int[states]; Arrays.fill(previous, -1);
        var open = new PriorityQueue<Entry>(Comparator.comparingDouble(Entry::f).thenComparingInt(Entry::state));
        for (int dir = 0; dir < 8; dir++) { int state = from * 8 + dir; costs[state] = 0; open.add(new Entry(state, 0, distance(from, to))); }
        int expanded = 0;
        while (!open.isEmpty()) {
            if ((expanded & 255) == 0) RoadNetwork.cancelled();
            Entry current = open.poll(); if (current.g != costs[current.state]) continue;
            int cell = current.state / 8, heading = current.state % 8;
            if (cell == to) return result(current.state, previous, objective);
            if (++expanded > MAX_EXPANSIONS || open.size() > 800_000) return failure(objective, Texts.get("cityplanner.legacy.296"));
            for (int dir = 0; dir < 8; dir++) for (int strideChoice = 0; strideChoice < 2; strideChoice++) {
                int stride = strideChoice == 0 ? 1 : 4;
                int nx = cell % w + DX[dir] * stride, nz = cell / w + DZ[dir] * stride;
                if (nx < 0 || nx >= w || nz < 0 || nz >= d) continue;
                int target = nz * w + nx; if (blocked[target]) continue;
                Segment segment = segment(cell, target); if (segment == null) continue;
                int turn = Math.abs(dir - heading); turn = Math.min(turn, 8 - turn);
                double turnCost = objective == RoadPlan.Objective.SHORTEST ? 0 : settings.alignment() == PlanningSettings.Alignment.STRAIGHT ? turn * turn * 2.5 : turn * 0.15;
                double terrainWeight = objective == RoadPlan.Objective.EARTHWORK ? 8 : objective == RoadPlan.Objective.BUILDINGS ? 0.4 : 0;
                double buildingWeight = objective == RoadPlan.Objective.BUILDINGS ? 24 : objective == RoadPlan.Objective.EARTHWORK ? 1 : 0;
                double penalty = segment.earthwork * terrainWeight + segment.buildings * buildingWeight;
                if (objective == RoadPlan.Objective.EARTHWORK) penalty += segment.water * 12;
                if (objective == RoadPlan.Objective.BUILDINGS) penalty += segment.forests * 2;
                int next = target * 8 + dir;
                float cost = (float)(current.g + segment.length + turnCost + penalty);
                if (cost < costs[next]) { costs[next] = cost; previous[next] = current.state; open.add(new Entry(next, cost, cost + distance(target, to))); }
            }
        }
        return failure(objective, Texts.get("cityplanner.legacy.297"));
    }
    private double distance(int a, int b) { return Math.hypot(a % w - b % w, a / w - b / w); }
    private double deck(int i) { return s.heights[i] + 1.0; }
    private Segment segment(int a, int b) {
        double length = distance(a, b), rise = deck(b) - deck(a);
        if (Math.abs(rise) * 100 > settings.maxSlopePercent() * length + 1e-6) return null;
        int steps = Math.max(Math.abs(a % w - b % w), Math.abs(a / w - b / w));
        int radius = settings.width() / 2; double earth = 0, buildings = 0, forest = 0, water = 0;
        for (int step = 0; step <= steps; step++) {
            double t = (double)step / steps;
            int x = (int)Math.round(a % w + (b % w - a % w) * t), z = (int)Math.round(a / w + (b / w - a / w) * t);
            int i = z * w + x;
            if (blocked[i]) return null;
            // Diagonal segments also cover both corner cells, preventing passage through diagonal gaps.
            if (step > 0 && a % w != b % w && a / w != b / w) {
                int px = x - Integer.signum(b % w - a % w), pz = z - Integer.signum(b / w - a / w);
                if (blocked[z*w+px] || blocked[pz*w+x]) return null;
            }
            double y = deck(a) + rise * t;
            for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) {
                int j = (z+dz)*w+x+dx; Category type = s.category(j);
                double change = Math.abs(deck(j) - y);
                // Limit unsupported cut/fill to 4 blocks in this conceptual surface planner.
                if (type != Category.WATER && change > 4) return null;
                if (type != Category.WATER) earth += change;
                if (type == Category.BUILDING) buildings++;
                if (type == Category.FOREST) forest++;
                if (type == Category.WATER) water++;
            }
            buildings += buildingNear[i];
        }
        double factor = length / (steps + 1);
        return new Segment(length, earth * factor, buildings * factor, forest * factor, water * factor);
    }
    private RoadPlan.Variant result(int end, int[] previous, RoadPlan.Objective objective) {
        List<Integer> chain = new ArrayList<>();
        for (int state = end; state >= 0; state = previous[state]) chain.add(state / 8);
        Collections.reverse(chain);
        List<RoadPlan.Point> points = new ArrayList<>(); Set<Integer> corridor = new HashSet<>();
        double length = 0, slope = 0, earth = 0; int buildings = 0, forests = 0, water = 0;
        int radius = settings.width() / 2;
        for (int k = 0; k < chain.size(); k++) {
            int b = chain.get(k), a = k == 0 ? b : chain.get(k-1);
            int steps = Math.max(Math.abs(a%w-b%w), Math.abs(a/w-b/w));
            if (k > 0) { double len = distance(a,b); length += len; slope = Math.max(slope, 100*Math.abs(deck(b)-deck(a))/len); }
            for (int step = k == 0 ? 0 : 1; step <= steps; step++) {
                double t = steps == 0 ? 0 : (double)step/steps;
                int x = (int)Math.round(a%w+(b%w-a%w)*t), z = (int)Math.round(a/w+(b/w-a/w)*t);
                double y = deck(a)+(deck(b)-deck(a))*t;
                points.add(new RoadPlan.Point(s.bounds.minX()+x, s.bounds.minZ()+z, y));
                for (int dz = -radius; dz <= radius; dz++) for (int dx = -radius; dx <= radius; dx++) {
                    int j = (z+dz)*w+x+dx; if (!corridor.add(j)) continue;
                    var type = s.category(j);
                    if (type == Category.WATER) water++; else earth += Math.abs(deck(j)-y);
                    if (type == Category.BUILDING) buildings++; if (type == Category.FOREST) forests++;
                }
            }
        }
        return new RoadPlan.Variant(objective, List.copyOf(points), new RoadPlan.Metrics(length, slope, earth, buildings, forests, water), "");
    }
}
