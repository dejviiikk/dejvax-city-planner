package cz.dejvax.cityplanner.scan;

import java.util.*;

public final class Survey {
    public record MissingChunk(int x, int z) {}
    public record Region(int id, Category category, int area, int minX, int minZ, int maxX, int maxZ) {}
    public final ScanBounds bounds;
    public final String worldKey;
    public final long createdAt;
    public final short[] heights;
    public final byte[] categories, confidence, overrides;
    public final String[] surface;
    public final int[] regions;
    public final BitSet protectedLand = new BitSet();
    public final Set<MissingChunk> missing = new LinkedHashSet<>();
    public final List<Region> objects = new ArrayList<>();
    public int visited, revision;
    public Survey(ScanBounds bounds, String worldKey) { this(bounds, worldKey, System.currentTimeMillis()); }
    public Survey(ScanBounds bounds, String worldKey, long createdAt) {
        this.bounds = bounds; this.worldKey = worldKey; this.createdAt = createdAt;
        int n = bounds.size();
        heights = new short[n]; Arrays.fill(heights, Short.MIN_VALUE);
        categories = new byte[n]; confidence = new byte[n]; overrides = new byte[n]; Arrays.fill(overrides, (byte)-1);
        surface = new String[n]; Arrays.fill(surface, ""); regions = new int[n]; Arrays.fill(regions, -1);
    }
    public Category category(int i) { return Category.byId(overrides[i] >= 0 ? overrides[i] : categories[i]); }
    public void correctRegion(int index, Category category) {
        if (categories[index] == Category.UNKNOWN.ordinal()) return;
        int region = regions[index];
        for (int i = 0; i < regions.length; i++) if (i == index || (region >= 0 && regions[i] == region)) overrides[i] = (byte)category.ordinal();
        revision++;
    }
    public void clearCorrections() { Arrays.fill(overrides, (byte)-1); revision++; }
    public void protectRegion(int index, boolean protect) {
        int region = regions[index];
        for (int i = 0; i < regions.length; i++) if (i == index || (region >= 0 && regions[i] == region)) protectedLand.set(i, protect);
        revision++;
    }
    public Survey snapshot() {
        Survey copy = new Survey(bounds, worldKey, createdAt);
        System.arraycopy(heights, 0, copy.heights, 0, heights.length);
        System.arraycopy(categories, 0, copy.categories, 0, categories.length);
        System.arraycopy(confidence, 0, copy.confidence, 0, confidence.length);
        System.arraycopy(overrides, 0, copy.overrides, 0, overrides.length);
        System.arraycopy(surface, 0, copy.surface, 0, surface.length);
        copy.missing.addAll(missing); copy.visited = visited; copy.protectedLand.or(protectedLand); copy.revision = revision;
        return copy;
    }
}
