package dev.chocoboy.create_circuits.content.blocks.chip;

import net.minecraft.core.Direction;

final class ChipWireCell extends ChipCell {

    private final boolean separateLanes;
    private int[] powers = new int[2];

    ChipWireCell(ChipSimulation chip, int index, boolean separateLanes) {
        super(chip, index, Direction.NORTH);
        this.separateLanes = separateLanes;
    }

    boolean hasSeparateLanes() {
        return separateLanes;
    }

    int[] getPowers() {
        return powers.clone();
    }

    boolean setPower(int[] next) {
        if (next[0] == powers[0] && next[1] == powers[1]) return false;
        powers = next;
        output = Math.max(powers[0], powers[1]);
        return true;
    }

    @Override
    boolean hasMemory() {
        return false;
    }

    @Override
    void onPlaced() {
        chip.onWireChanged(this);
    }

    @Override
    void onNeighborChanged() {
        chip.onWireChanged(this);
    }

    @Override
    int signalTo(Direction side) {
        return powers[side.getAxis() == Direction.Axis.X ? 0 : 1];
    }

    @Override
    int readFrom(Direction side) {
        return signalTo(side);
    }

    @Override
    int[] save() {
        return powers.clone();
    }

    @Override
    void load(int[] data) {
        setPower(new int[] {clampSignal(data[0]), clampSignal(data[1])});
    }
}
