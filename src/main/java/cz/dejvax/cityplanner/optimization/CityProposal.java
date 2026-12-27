package cz.dejvax.cityplanner.optimization;

import cz.dejvax.cityplanner.scan.Category;
import java.util.List;

public record CityProposal(int id, Problem problem, Solution solution, int location, int from, int to,
                           String reason, List<String> changes, List<Integer> area, byte beforeDirection,
                           double beforeDistance, double directDistance) {
    public enum Problem {
        POOR_CONNECTION("Špatné napojení"), DETOUR("Zbytečná objížďka"), UNUSED_LAND("Nevyužitý pozemek"),
        NARROW_ROAD("Úzká komunikace"), JUNCTION("Nevhodné napojení křižovatky"), SIDEWALK_GAP("Nenavazující chodník"),
        ISOLATED_BUILDING("Budova bez přístupu"), MISSING_LINK("Chybějící spojení"), ONE_WAY("Jednosměrné omezení");
        public final String label; Problem(String label) { this.label = label; }
    }
    public enum Solution {
        JUNCTION("Přestavět křižovatku"), CONNECTOR("Přidat spojovací ulici"), PARKING("Přidat parkoviště"),
        REVERSE_ONE_WAY("Změnit směr jednosměrky"), SIDEWALK("Vytvořit chodník"), DEAD_END("Napojit slepou silnici"),
        WIDEN("Rozšířit komunikaci"), ACCESS("Přidat přístup k budově");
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
