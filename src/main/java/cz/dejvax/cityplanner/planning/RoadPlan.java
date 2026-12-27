package cz.dejvax.cityplanner.planning;

import java.util.List;

public record RoadPlan(int from, int to, PlanningSettings settings, List<Variant> variants) {
    public enum Objective {
        SHORTEST("Nejkratší", 0xFFFFBD59), EARTHWORK("Šetrná k terénu", 0xFF59D9C1), BUILDINGS("Šetrná k zástavbě", 0xFFBD93FF);
        public final String label; public final int color;
        Objective(String label, int color) { this.label = label; this.color = color; }
    }
    public record Point(int x, int z, double y) {}
    public record Metrics(double length, double maxSlopePercent, double earthwork, int buildingCells, int forestCells, int waterCells) {}
    public record Variant(Objective objective, List<Point> points, Metrics metrics, String failure) {
        public boolean found() { return failure.isEmpty(); }
    }
    public RoadPlan { variants = List.copyOf(variants); }
}
