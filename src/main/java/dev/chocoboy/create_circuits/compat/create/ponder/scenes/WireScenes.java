package dev.chocoboy.create_circuits.compat.create.ponder.scenes;

import dev.chocoboy.create_circuits.content.blocks.wire.CircuitWireBlock;
import dev.chocoboy.create_circuits.content.blocks.wire.WireCrossingBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

public final class WireScenes {

    private WireScenes() {}

    private static void placeWire(DeviceScene scene, BlockPos pos, Direction... sides) {
        BlockState state = CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState();
        for (Direction side : sides) state = state.setValue(CircuitWireBlock.connection(side), true);
        scene.place(pos, state);
    }

    private static void power(DeviceScene scene, int strength, List<BlockPos> wires) {
        for (BlockPos pos : wires) {
            scene.scene.world().modifyBlock(pos, state -> state.setValue(CircuitWireBlock.POWER, strength), false);
        }
    }

    public static void circuitWire(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = new DeviceScene(builder, util, "circuit_wire", "Carrying signals with Circuit Wire");
        BlockPos first = new BlockPos(0, 1, 1);
        BlockPos second = new BlockPos(2, 1, 3);
        BlockPos number = new BlockPos(4, 1, 1);
        BlockPos corner = new BlockPos(2, 1, 1);
        List<BlockPos> wires = List.of(first.east(), corner, corner.east(), corner.south());
        placeWire(scene, first.east(), Direction.WEST, Direction.EAST);
        placeWire(scene, corner, Direction.WEST, Direction.EAST, Direction.SOUTH);
        placeWire(scene, corner.east(), Direction.WEST, Direction.EAST);
        placeWire(scene, corner.south(), Direction.NORTH, Direction.SOUTH);
        scene.placeLever(first);
        scene.placeLever(second);
        scene.placeNumber(number);
        scene.show();

        scene.say(corner, "Circuit Wire connects to other wires, circuits and redstone on its four sides");
        scene.lever(first, 7);
        power(scene, 7, wires);
        scene.number(number, 7);
        scene.say(number, "It carries a signal at its full strength, however far it goes");
        scene.lever(second, 12);
        power(scene, 12, wires);
        scene.number(number, 12);
        scene.say(second, "All connected wires share one signal: the strongest one that comes in");
        scene.lever(second, 0);
        power(scene, 7, wires);
        scene.number(number, 7);
        scene.say(number, "When that one turns off, the next strongest takes over");
        scene.say(corner, "Up to 1024 wires can be connected. A larger network carries no signal until it is split");
    }

    public static void wireCrossing(SceneBuilder builder, SceneBuildingUtil util) {
        DeviceScene scene = new DeviceScene(builder, util, "wire_crossing", "Crossing signals with the Wire Crossing");
        BlockPos crossing = new BlockPos(2, 1, 2);
        BlockPos west = crossing.west(2);
        BlockPos north = crossing.north(2);
        BlockPos east = crossing.east(2);
        BlockPos south = crossing.south(2);
        scene.place(crossing, CircuitsBlocks.WIRE_CROSSING.get().defaultBlockState());
        for (Direction side : Direction.Plane.HORIZONTAL) {
            placeWire(scene, crossing.relative(side), side, side.getOpposite());
        }
        scene.placeLever(west);
        scene.placeLever(north);
        scene.placeNumber(east);
        scene.placeNumber(south);
        scene.show();

        scene.say(crossing, "The Wire Crossing lets two signals cross without mixing");
        scene.lever(west, 5);
        power(scene, 5, List.of(crossing.west(), crossing.east()));
        scene.scene.world().modifyBlock(crossing, state -> state.setValue(WireCrossingBlock.EAST_WEST, 5), false);
        scene.number(east, 5);
        scene.say(east, "Whatever comes in on one side goes straight on to the opposite side");
        scene.lever(north, 14);
        power(scene, 14, List.of(crossing.north(), crossing.south()));
        scene.scene.world().modifyBlock(crossing, state -> state.setValue(WireCrossingBlock.NORTH_SOUTH, 14), false);
        scene.number(south, 14);
        scene.say(south, "The other direction is separate and has its own signal");
        scene.say(crossing, "Both directions work either way, also with plain redstone and circuits");
    }
}
