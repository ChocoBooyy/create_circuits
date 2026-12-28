package dev.chocoboy.create_circuits.gametest;

import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class UpdateCounter {

    /** A loop without the guard reaches a million. */
    private static final int LIMIT = 20_000;

    private final GameTestHelper helper;
    private final BoundingBox area;
    private int count;

    private UpdateCounter(GameTestHelper helper, BlockPos center) {
        this.helper = helper;
        this.area = BoundingBox.fromCorners(center.offset(-4, -4, -4), center.offset(4, 12, 4));
    }

    public static UpdateCounter around(GameTestHelper helper) {
        return around(helper, helper.absolutePos(CircuitBench.CENTER));
    }

    public static UpdateCounter around(GameTestHelper helper, BlockPos center) {
        UpdateCounter counter = new UpdateCounter(helper, center);
        NeoForge.EVENT_BUS.addListener((BlockEvent.NeighborNotifyEvent event) -> {
            if (event.getLevel() == helper.getLevel() && counter.area.isInside(event.getPos())) counter.count++;
        });
        return counter;
    }

    public void assertFew() {
        int updates = count;
        count = 0;
        helper.assertTrue(updates < LIMIT, updates + " times neighbors were updated in one tick");
    }
}
