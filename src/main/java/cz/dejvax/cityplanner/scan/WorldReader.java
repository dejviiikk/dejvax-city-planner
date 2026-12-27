package cz.dejvax.cityplanner.scan;

/** Implementations must only read chunks already present. Calls run on the owning game thread. */
public interface WorldReader {
    boolean isChunkLoaded(int chunkX, int chunkZ);
    BlockSample block(int x, int y, int z);
}
