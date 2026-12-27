package cz.dejvax.cityplanner.scan;

/** Registry information only. No mutable game objects cross into the scanner core. */
public record BlockSample(String id, boolean air, boolean leaves, boolean log, boolean water, boolean crop) {
    public static final BlockSample AIR = new BlockSample("minecraft:air", true, false, false, false, false);
}
