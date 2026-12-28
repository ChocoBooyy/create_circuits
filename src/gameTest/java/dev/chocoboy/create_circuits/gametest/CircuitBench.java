package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.AbstractWireBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;

public record CircuitBench(GameTestHelper helper, Block circuit, Direction facing) {

    public static final BlockPos CENTER = new BlockPos(2, 1, 2);

    public static List<DeferredBlock<?>> gates() {
        return CircuitsBlocks.getAllBlocks().stream()
            .filter(block -> !(block.get() instanceof AbstractDeviceBlock) && !(block.get() instanceof AbstractWireBlock)
                && !(block.get() instanceof ChipBlock)).toList();
    }

    public static List<DeferredBlock<?>> devices() {
        return CircuitsBlocks.getAllBlocks().stream()
            .filter(block -> block.get() instanceof AbstractDeviceBlock).toList();
    }

    public static CircuitBench place(GameTestHelper helper, Block circuit, Direction facing) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            helper.setBlock(CENTER.relative(side), Blocks.AIR);
        }
        helper.setBlock(CENTER, Blocks.AIR);
        helper.setBlock(CENTER, circuit.defaultBlockState().trySetValue(BlockStateProperties.HORIZONTAL_FACING, facing));
        return new CircuitBench(helper, circuit, facing);
    }

    /** Reloads it, or many changes in one tick would count as a loop. */
    public void reload() {
        ServerLevel level = helper.getLevel();
        BlockPos pos = helper.absolutePos(CENTER);
        CompoundTag saved = level.getBlockEntity(pos).saveWithFullMetadata(level.registryAccess());
        level.setBlockEntity(BlockEntity.loadStatic(pos, level.getBlockState(pos), saved, level.registryAccess()));
    }

    public Direction left() {
        return facing.getClockWise();
    }

    public Direction right() {
        return facing.getCounterClockWise();
    }

    public Direction outputSide() {
        return facing.getOpposite();
    }

    public void power(Direction side, int strength) {
        BlockPos pos = CENTER.relative(side);
        if (!helper.getBlockState(pos).is(Blocks.TARGET)) {
            helper.setBlock(pos, Blocks.TARGET);
        }
        helper.setBlock(pos, Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, strength));
    }

    public int signalTo(Direction side) {
        return helper.getLevel().getSignal(helper.absolutePos(CENTER), side.getOpposite());
    }

    public void assertOutput(int expected, String when) {
        String name = circuit.getDescriptionId() + " facing " + facing + " with " + when;
        helper.assertValueEqual(signalTo(outputSide()), expected, name + ": output");
        helper.assertValueEqual(helper.getBlockState(CENTER)
            .getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(CENTER), Direction.NORTH), expected, name + ": comparator output");
        for (Direction side : Direction.values()) {
            if (side != outputSide()) {
                helper.assertValueEqual(signalTo(side), 0, name + ": signal to " + side);
            }
        }
    }
}
