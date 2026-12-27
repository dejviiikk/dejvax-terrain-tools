package me.machihatten.terrain;

import me.machihatten.terrain.core.TerrainEngine.*;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

final class MinecraftWorld implements World<BlockState> {
    private final ServerLevel level;
    MinecraftWorld(ServerLevel level) { this.level = level; }
    static BlockPos pos(Pos p) { return new BlockPos(p.x(), p.y(), p.z()); }
    @Override public int height(int x, int z) {
        int y = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z)-1;
        while (y > minY() && vegetation(get(new Pos(x,y,z)))) y--;
        return y;
    }
    @Override public int minY() { return level.getMinY(); }
    @Override public int maxY() { return level.getMaxY(); }
    @Override public BlockState get(Pos p) { return level.getBlockState(pos(p)); }
    @Override public boolean air(BlockState s) { return s.isAir(); }
    @Override public boolean fluid(BlockState s) { return !s.getFluidState().isEmpty(); }
    @Override public boolean vegetation(BlockState s) {
        return s.is(BlockTags.LOGS) || s.is(BlockTags.LEAVES) || s.is(BlockTags.FLOWERS)
            || s.is(Blocks.SHORT_GRASS) || s.is(Blocks.TALL_GRASS) || s.is(Blocks.FERN)
            || s.is(Blocks.LARGE_FERN) || s.is(Blocks.DEAD_BUSH) || s.is(Blocks.VINE)
            || s.is(Blocks.SNOW);
    }
    @Override public boolean natural(BlockState s) {
        return s.is(BlockTags.DIRT) || s.is(BlockTags.BASE_STONE_OVERWORLD)
            || s.is(Blocks.SAND) || s.is(Blocks.RED_SAND) || s.is(Blocks.GRAVEL)
            || s.is(Blocks.CLAY) || s.is(Blocks.SNOW_BLOCK);
    }
    @Override public boolean blockEntity(Pos p) { return level.getBlockEntity(pos(p)) != null; }
    @Override public boolean loaded(int x, int z) {
        return level.hasChunk(x >> 4, z >> 4)
            && level.getWorldBorder().isWithinBounds(new BlockPos(x, 0, z));
    }
    @Override public BlockState airState() { return Blocks.AIR.defaultBlockState(); }
    @Override public BlockState fillState() { return Blocks.DIRT.defaultBlockState(); }
    @Override public void set(Pos p, BlockState s) {
        // Avoid cascading neighbor edits outside the recorded transaction. Notify clients only.
        if (!level.setBlock(pos(p), s, 2)) throw new IllegalStateException("Zapis bloku selhal: " + p);
    }
}
