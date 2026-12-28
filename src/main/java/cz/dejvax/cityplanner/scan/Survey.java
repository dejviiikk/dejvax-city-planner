package cz.dejvax.cityplanner.scan;

import cz.dejvax.cityplanner.Texts;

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
    /** 0 = unspecified/two-way; 1 east, 2 south, 3 west, 4 north. User annotations, not inferred traffic rules. */
    public final byte[] roadDirections;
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
        roadDirections = new byte[n];
    }
    public Category category(int i) { return Category.byId(overrides[i] >= 0 ? overrides[i] : categories[i]); }
    /** Sampled area is independent of task progress; even a sampled air column counts. */
    public int sampledCells() {
        int count = 0;
        for (String block : surface) if (!block.isEmpty()) count++;
        return count;
    }
    /** Includes unvisited cells in a cancelled or older saved survey. */
    public void refreshMissing() {
        missing.clear();
        for (int i=0;i<surface.length;i++) if (surface[i].isEmpty())
            missing.add(new MissingChunk(bounds.x(i)>>4,bounds.z(i)>>4));
    }
    public void correctRegion(int index, Category category) {
        if (categories[index] == Category.UNKNOWN.ordinal()) return;
        int region = regions[index];
        for (int i = 0; i < regions.length; i++) if (i == index || (region >= 0 && regions[i] == region)) {
            overrides[i] = (byte)category.ordinal();
            if(category!=Category.ROAD&&category!=Category.PARKING)roadDirections[i]=0;
        }
        revision++;
    }
    public void clearCorrections() { Arrays.fill(overrides, (byte)-1); for(int i=0;i<roadDirections.length;i++)if(category(i)!=Category.ROAD&&category(i)!=Category.PARKING)roadDirections[i]=0; revision++; }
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
        System.arraycopy(roadDirections, 0, copy.roadDirections, 0, roadDirections.length);
        copy.missing.addAll(missing); copy.visited = visited; copy.protectedLand.or(protectedLand); copy.revision = revision;
        return copy;
    }
    public int annotateTraffic(int minX,int minZ,int maxX,int maxZ,byte direction) {
        if(direction<0||direction>4||minX>maxX||minZ>maxZ||minX<bounds.minX()||minZ<bounds.minZ()||maxX>bounds.maxX()||maxZ>bounds.maxZ())
            throw new IllegalArgumentException(Texts.get("cityplanner.legacy.291"));
        int count=0;
        for(int z=minZ;z<=maxZ;z++)for(int x=minX;x<=maxX;x++) {
            int i=(z-bounds.minZ())*bounds.width()+x-bounds.minX();
            if(category(i)==Category.ROAD||category(i)==Category.PARKING) {roadDirections[i]=direction;count++;}
        }
        if(count>0)revision++;return count;
    }
}
