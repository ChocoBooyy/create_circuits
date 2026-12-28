package dev.chocoboy.create_circuits.content.blocks.base;

/** Without this, a loop like a NOT gate into itself runs up to a million updates in one tick. */
public final class LoopGuard {

    public static final int MAX_CHANGES = 64;

    private static final int SLOW_TICKS = 10;

    private long tick = -1;
    private int changes;
    private long heldAt = -SLOW_TICKS - 1;

    public boolean mustWait(long now) {
        boolean looping = now - heldAt <= SLOW_TICKS;
        if (now != tick || changes < (looping ? 1 : MAX_CHANGES)) return false;
        heldAt = now;
        return true;
    }

    public void onChanged(long now) {
        if (now != tick) {
            tick = now;
            changes = 0;
        }
        changes++;
    }
}
