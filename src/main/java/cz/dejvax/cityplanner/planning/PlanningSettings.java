package cz.dejvax.cityplanner.planning;

import cz.dejvax.cityplanner.Texts;

public record PlanningSettings(double maxSlopePercent, int width, boolean avoidBuildings,
                               boolean bridges, boolean protectForests, Alignment alignment) {
    public enum Alignment { STRAIGHT, NATURAL }
    public static PlanningSettings defaults() { return new PlanningSettings(25, 3, true, false, true, Alignment.NATURAL); }
    public PlanningSettings {
        if (!Double.isFinite(maxSlopePercent) || maxSlopePercent < 0 || maxSlopePercent > 100)
            throw new IllegalArgumentException(Texts.get("cityplanner.legacy.292"));
        if (width < 1 || width > 15 || width % 2 == 0)
            throw new IllegalArgumentException(Texts.get("cityplanner.legacy.293"));
        if (alignment == null) throw new IllegalArgumentException("Vyber tvar komunikace.");
    }
}
