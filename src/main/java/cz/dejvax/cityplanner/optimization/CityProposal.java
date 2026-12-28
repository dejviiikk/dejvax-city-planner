package cz.dejvax.cityplanner.optimization;

import cz.dejvax.cityplanner.scan.Category;
import java.util.List;

public record CityProposal(int id, Problem problem, Solution solution, int location, int from, int to,
                           String reason, List<String> changes, List<Integer> area, byte beforeDirection,
                           double beforeDistance, double directDistance) {
    public enum Problem {
        POOR_CONNECTION("cityplanner.legacy.268"), DETOUR("cityplanner.legacy.269"), UNUSED_LAND("cityplanner.legacy.270"),
        NARROW_ROAD("cityplanner.legacy.271"), JUNCTION("cityplanner.legacy.272"), SIDEWALK_GAP("cityplanner.legacy.273"),
        ISOLATED_BUILDING("cityplanner.legacy.274"), MISSING_LINK("cityplanner.legacy.275"), ONE_WAY("cityplanner.legacy.276");
        public final String label; Problem(String label) { this.label = label; }
    }
    public enum Solution {
        JUNCTION("cityplanner.legacy.277"), CONNECTOR("cityplanner.legacy.278"), PARKING("cityplanner.legacy.279"),
        REVERSE_ONE_WAY("cityplanner.legacy.280"), SIDEWALK("cityplanner.legacy.281"), DEAD_END("cityplanner.legacy.282"),
        WIDEN("cityplanner.legacy.283"), ACCESS("cityplanner.legacy.284");
        public final String label; Solution(String label) { this.label = label; }
        public boolean routed() { return this == CONNECTOR || this == SIDEWALK || this == DEAD_END || this == ACCESS; }
        public Category category() { return this == SIDEWALK || this == ACCESS ? Category.SIDEWALK : this == PARKING ? Category.PARKING : Category.ROAD; }
    }
    public CityProposal { changes = List.copyOf(changes); area = List.copyOf(area); }
    public record Change(int index, Category category, double y, byte direction) {}
    public record Impact(int cells, int changedSurface, int buildings, int forest, int water, int protectedCells, int unknown,
                         double earthwork, int outside) {}
    public record Preview(CityProposal proposal, List<Change> changes, Impact impact, String limitation,
                          boolean feasible, double afterDistance) {
        public Preview { changes = List.copyOf(changes); }
    }
}
