package dev.chocoboy.create_circuits.compat.create.tools;

import dev.chocoboy.create_circuits.content.blocks.wire.WireBlockEntity;
import dev.chocoboy.create_circuits.content.blocks.wire.WireCrossingBlock;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

final class WireGoggles {

    private WireGoggles() {}

    static List<MutableComponent> lines(WireBlockEntity wire) {
        MutableComponent name = wire.getBlockState().getBlock().getName();
        if (wire.getBlockState().getBlock() instanceof WireCrossingBlock) {
            return List.of(name,
                GoggleText.value("north_south", wire.getPower(Direction.Axis.Z)),
                GoggleText.value("east_west", wire.getPower(Direction.Axis.X)));
        }
        return List.of(name, GoggleText.value("signal", wire.getOutput()));
    }
}
