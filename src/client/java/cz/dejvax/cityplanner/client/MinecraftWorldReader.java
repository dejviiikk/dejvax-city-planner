package cz.dejvax.cityplanner.client;

import cz.dejvax.cityplanner.scan.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import java.util.IdentityHashMap;

final class MinecraftWorldReader implements WorldReader {
    private final ClientLevel level;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final IdentityHashMap<BlockState, BlockSample> cache = new IdentityHashMap<>();
    MinecraftWorldReader(ClientLevel level) { this.level = level; }
    public boolean isChunkLoaded(int x, int z) { return level.getChunkSource().getChunk(x, z, ChunkStatus.FULL, false) != null; }
    public BlockSample block(int x, int y, int z) {
        var chunk = level.getChunkSource().getChunk(x >> 4, z >> 4, ChunkStatus.FULL, false);
        if (chunk == null) return BlockSample.AIR;
        var state = chunk.getBlockState(pos.set(x, y, z));
        return cache.computeIfAbsent(state, s -> new BlockSample(BuiltInRegistries.BLOCK.getKey(s.getBlock()).toString(), s.isAir(),
                s.is(BlockTags.LEAVES), s.is(BlockTags.LOGS), s.getFluidState().is(FluidTags.WATER), s.getBlock() instanceof CropBlock));
    }
}
