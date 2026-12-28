package dev.chocoboy.create_circuits.compat.create.tools;

import dev.chocoboy.create_circuits.content.blocks.wire.WireBlockEntity;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

final class WireGoggles {

    private WireGoggles() {}

    static List<MutableComponent> lines(WireBlockEntity wire) {
        return List.of(wire.getBlockState().getBlock().getName(), GoggleText.value("signal", wire.getOutput()));
    }
}
