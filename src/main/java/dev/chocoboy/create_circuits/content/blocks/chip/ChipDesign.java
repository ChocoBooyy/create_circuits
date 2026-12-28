package dev.chocoboy.create_circuits.content.blocks.chip;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Saved in items and worlds, so the format must never change. Ports are south, west, north, east. */
public record ChipDesign(int width, Direction facing, List<Block> palette, List<Integer> cells, List<Integer> ports) {

    public static final int MAX_SIZE = 8;

    private static final int MAX_SETTING = 255;

    private static final Codec<Direction> FACING_CODEC = Direction.CODEC.validate(side -> side.getAxis().isHorizontal()
        ? DataResult.success(side) : DataResult.error(() -> "Not a horizontal side: " + side));

    public static final Codec<ChipDesign> CODEC = RecordCodecBuilder.<ChipDesign>create(instance -> instance.group(
            Codec.intRange(1, MAX_SIZE).fieldOf("width").forGetter(ChipDesign::width),
            FACING_CODEC.fieldOf("facing").forGetter(ChipDesign::facing),
            BuiltInRegistries.BLOCK.byNameCodec().listOf(1, MAX_SIZE * MAX_SIZE).fieldOf("blocks").forGetter(ChipDesign::palette),
            Codec.INT.listOf(1, MAX_SIZE * MAX_SIZE).fieldOf("cells").forGetter(ChipDesign::cells),
            Codec.INT.listOf(4, 4).fieldOf("ports").forGetter(ChipDesign::ports))
        .apply(instance, ChipDesign::new)).validate(ChipDesign::validate);

    public static final StreamCodec<ByteBuf, ChipDesign> STREAM_CODEC = ByteBufCodecs.fromCodec(CODEC, NbtAccounter::defaultQuota);

    public ChipDesign {
        palette = List.copyOf(palette);
        cells = List.copyOf(cells);
        ports = List.copyOf(ports);
    }

    static int cell(int paletteIndex, Direction facing, int setting) {
        return paletteIndex + 1 | facing.get2DDataValue() << 8 | setting << 10;
    }

    static int port(int cell, boolean output) {
        return cell + 1 << 1 | (output ? 1 : 0);
    }

    /** Items and commands can contain anything. */
    private static DataResult<ChipDesign> validate(ChipDesign design) {
        if (design.cells.size() % design.width != 0 || design.depth() > MAX_SIZE) return DataResult.error(() -> "Wrong number of cells");
        for (Block block : design.palette) {
            if (!ChipParts.canPack(block)) return DataResult.error(() -> "Not allowed in a chip: " + block);
        }
        for (int cell : design.cells) {
            if (cell != 0 && (cell < 0 || (cell & 255) == 0 || (cell & 255) > design.palette.size() || cell >> 10 > MAX_SETTING)) {
                return DataResult.error(() -> "Unknown cell " + cell);
            }
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int port = design.ports.get(side.get2DDataValue());
            if (port == 0) continue;
            int cell = design.portCell(side);
            if (port < 2 || cell >= design.cells.size() || design.isEmpty(cell) || !design.isAtEdge(cell, side)) {
                return DataResult.error(() -> "Unknown port " + port);
            }
        }
        return DataResult.success(design);
    }

    private boolean isAtEdge(int cell, Direction side) {
        int x = cell % width + side.getStepX();
        int z = cell / width + side.getStepZ();
        return x < 0 || z < 0 || x >= width || z >= depth();
    }

    public int depth() {
        return cells.size() / width;
    }

    public boolean isEmpty(int cell) {
        return cells.get(cell) == 0;
    }

    Block block(int cell) {
        return palette.get((cells.get(cell) & 255) - 1);
    }

    Direction cellFacing(int cell) {
        return Direction.from2DDataValue(cells.get(cell) >> 8 & 3);
    }

    int setting(int cell) {
        return cells.get(cell) >> 10;
    }

    public int size() {
        return (int) cells.stream().filter(cell -> cell != 0).count();
    }

    public boolean hasPort(Direction side) {
        return ports.get(side.get2DDataValue()) != 0;
    }

    public boolean isOutput(Direction side) {
        return (ports.get(side.get2DDataValue()) & 1) != 0;
    }

    int portCell(Direction side) {
        return (ports.get(side.get2DDataValue()) >> 1) - 1;
    }

    boolean isWirePort(Direction side) {
        return ChipParts.isWire(block(portCell(side)));
    }

    Direction toInside(Direction side, Direction chipFacing) {
        return Direction.from2DDataValue(side.get2DDataValue() - chipFacing.get2DDataValue() + facing.get2DDataValue() + 4);
    }

    Direction toOutside(Direction side, Direction chipFacing) {
        return Direction.from2DDataValue(side.get2DDataValue() + chipFacing.get2DDataValue() - facing.get2DDataValue() + 4);
    }
}
