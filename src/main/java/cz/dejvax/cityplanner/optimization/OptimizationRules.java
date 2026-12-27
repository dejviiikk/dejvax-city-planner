package cz.dejvax.cityplanner.optimization;

public record OptimizationRules(int minimumRoadWidth, double detourRatio, int maximumConnectionGap,
                                int accessDistance, int minimumParkingArea, int junctionSpacing) {
    public static OptimizationRules defaults() { return new OptimizationRules(5, 1.8, 32, 12, 24, 8); }
    public OptimizationRules {
        if (minimumRoadWidth < 1 || minimumRoadWidth > 15 || minimumRoadWidth % 2 == 0
                || !Double.isFinite(detourRatio) || detourRatio < 1.2 || detourRatio > 10
                || maximumConnectionGap < 3 || maximumConnectionGap > 64 || accessDistance < 2 || accessDistance > 64
                || minimumParkingArea < 16 || minimumParkingArea > 4096 || junctionSpacing < 3 || junctionSpacing > 32)
            throw new IllegalArgumentException("Šířka: lichá 1–15; objížďka: 1.2–10; mezera: 3–64; přístup: 2–64; plocha: 16–4096; křižovatky: 3–32.");
    }
}
