package dev.chocoboy.create_circuits.content.blocks.chip;

import dev.chocoboy.create_circuits.content.blocks.arithmetic.divider.DividerBE;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractDeviceBlock;
import dev.chocoboy.create_circuits.content.blocks.comparison.comparator.SignalComparatorBE;
import dev.chocoboy.create_circuits.content.blocks.display.NumberDisplayBlock;
import dev.chocoboy.create_circuits.content.blocks.logic.not.NotGateBlock;
import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBE;
import dev.chocoboy.create_circuits.content.blocks.timing.delay.DelayBE;
import dev.chocoboy.create_circuits.content.blocks.values.constant.ConstantBE;
import dev.chocoboy.create_circuits.content.blocks.wire.AbstractWireBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

final class ChipParts {

    private ChipParts() {}

    static boolean canPack(Block block) {
        return !(block instanceof ChipBlock) && CircuitsBlocks.getAllBlocks().stream().anyMatch(circuit -> circuit.get() == block);
    }

    static boolean isWire(Block block) {
        return block instanceof AbstractWireBlock;
    }

    static boolean hasSeparateLanes(Block block) {
        return block instanceof AbstractWireBlock wire && wire.hasSeparateLanes();
    }

    static boolean hasOutput(Block block, Direction facing, Direction side) {
        return !isWire(block) && !(block instanceof NumberDisplayBlock) && side == facing.getOpposite();
    }

    static boolean hasInput(Block block, Direction facing, Direction side) {
        if (isWire(block)) return false;
        if (block instanceof NumberDisplayBlock) return true;
        boolean flank = side.getAxis() != facing.getAxis();
        if (block instanceof AbstractDeviceBlock) {
            var state = block.defaultBlockState();
            boolean twoInputs = state.hasProperty(AbstractDeviceBlock.INPUT_B);
            if (flank) return twoInputs;
            return side == facing && (state.hasProperty(AbstractDeviceBlock.INPUT_CONTROL)
                || !twoInputs && state.hasProperty(AbstractDeviceBlock.INPUT_A));
        }
        return block instanceof NotGateBlock ? side == facing : flank;
    }

    static int readSetting(@Nullable BlockEntity circuit) {
        return switch (circuit) {
            case ClockBE clock -> clock.getPeriod();
            case DelayBE delay -> delay.getDelay();
            case SignalComparatorBE comparator -> comparator.getThreshold();
            case ConstantBE constant -> constant.getValue();
            case DividerBE divider -> divider.getMode().ordinal();
            case null, default -> 0;
        };
    }
}
