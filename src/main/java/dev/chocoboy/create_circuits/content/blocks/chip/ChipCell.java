package dev.chocoboy.create_circuits.content.blocks.chip;

import dev.chocoboy.create_circuits.content.blocks.base.LoopGuard;
import net.minecraft.core.Direction;

abstract class ChipCell {

    final ChipSimulation chip;
    final int index;
    final Direction facing;
    boolean placed;
    int output;
    private final LoopGuard loopGuard = new LoopGuard();

    ChipCell(ChipSimulation chip, int index, Direction facing) {
        this.chip = chip;
        this.index = index;
        this.facing = facing;
    }

    boolean hasMemory() {
        return true;
    }

    abstract void onPlaced();

    abstract void onNeighborChanged();

    final void react() {
        if (!mustWait()) onNeighborChanged();
    }

    final boolean mustWait() {
        if (!loopGuard.mustWait(chip.now())) return false;
        chip.hold(this);
        return true;
    }

    final void countChange() {
        loopGuard.onChanged(chip.now());
    }

    void tick() {}

    int signalTo(Direction side) {
        return side == facing.getOpposite() ? output : 0;
    }

    int readFrom(Direction side) {
        return output;
    }

    int[] save() {
        return new int[] {output};
    }

    /** The data is all 0 after what save returned. */
    void load(int[] data) {
        output = clampSignal(data[0]);
    }

    static int clampSignal(int signal) {
        return Math.clamp(signal, 0, 15);
    }
}
