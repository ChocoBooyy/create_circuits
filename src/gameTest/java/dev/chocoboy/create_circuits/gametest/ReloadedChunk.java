package dev.chocoboy.create_circuits.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;

public final class ReloadedChunk {

    private static final int Y = 100;

    private final GameTestHelper helper;
    private final ServerLevel level;
    private final ChunkPos chunk;
    private LevelChunk unloaded;
    private long unloadedSince;

    /** Loaded chunks keep others within about 15 chunks in memory, so keep offsets 60 apart. */
    public ReloadedChunk(GameTestHelper helper, int offset) {
        this.helper = helper;
        this.level = helper.getLevel();
        ChunkPos test = new ChunkPos(helper.absolutePos(BlockPos.ZERO));
        this.chunk = new ChunkPos(test.x + offset, test.z + offset);
    }

    public BlockPos pos(int x, int z) {
        return chunk.getBlockAt(x, Y, z);
    }

    public void set(BlockPos pos, BlockState state) {
        level.setBlockAndUpdate(pos, state);
    }

    public BlockState state(BlockPos pos) {
        return level.getBlockState(pos);
    }

    public BlockEntity blockEntity(BlockPos pos) {
        return level.getBlockEntity(pos);
    }

    public int output(BlockPos pos) {
        return level.getBlockState(pos).getAnalogOutputSignal(level, pos);
    }

    public void load() {
        level.setChunkForced(chunk.x, chunk.z, true);
    }

    public void unload() {
        unloaded = level.getChunk(chunk.x, chunk.z);
        unloadedSince = 0;
        level.setChunkForced(chunk.x, chunk.z, false);
    }

    public void assertTicking() {
        helper.assertTrue(level.isPositionEntityTicking(pos(0, 0)), "chunk is not ticking yet");
        helper.assertTrue(level.getChunk(chunk.x, chunk.z) != unloaded, "chunk was kept in memory");
    }

    public void assertUnloaded() {
        helper.assertFalse(level.isLoaded(pos(0, 0)), "chunk is still loaded");
        // A busy test server keeps chunks in memory. Saving runs in the background, so wait in real time.
        level.getChunkSource().tick(() -> true, false);
        if (unloadedSince == 0) unloadedSince = System.nanoTime();
        helper.assertTrue(System.nanoTime() - unloadedSince > 300_000_000L, "chunk may still be in memory");
    }

    public void clear(BlockPos... positions) {
        for (BlockPos pos : positions) {
            level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
        }
    }
}
