package cz.dejvax.cityplanner.scan;

import cz.dejvax.cityplanner.Texts;

public record ScanBounds(int minX, int minZ, int maxX, int maxZ, int minY, int maxY) {
    public ScanBounds {
        if (minX > maxX || minZ > maxZ || (long) maxX - minX >= 512 || (long) maxZ - minZ >= 512)
            throw new IllegalArgumentException(Texts.get("cityplanner.legacy.288"));
        if (minY > maxY || minY < -2048 || maxY > 2047)
            throw new IllegalArgumentException(Texts.get("cityplanner.legacy.289"));
        if (minX < -30_000_000 || maxX > 30_000_000 || minZ < -30_000_000 || maxZ > 30_000_000)
            throw new IllegalArgumentException(Texts.get("cityplanner.legacy.290"));
    }
    public static ScanBounds between(int x1, int z1, int x2, int z2, int minY, int maxY) {
        return new ScanBounds(Math.min(x1, x2), Math.min(z1, z2), Math.max(x1, x2), Math.max(z1, z2), minY, maxY);
    }
    public int width() { return maxX - minX + 1; }
    public int depth() { return maxZ - minZ + 1; }
    public int size() { return width() * depth(); }
    public int x(int index) { return minX + index % width(); }
    public int z(int index) { return minZ + index / width(); }
}
