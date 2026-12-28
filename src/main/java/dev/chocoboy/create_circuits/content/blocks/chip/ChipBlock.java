package dev.chocoboy.create_circuits.content.blocks.chip;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.content.blocks.base.CircuitBlock;
import dev.chocoboy.create_circuits.registry.CircuitsBETypes;
import dev.chocoboy.create_circuits.registry.CircuitsComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

import java.util.List;

public class ChipBlock extends Block implements EntityBlock, CircuitBlock {

    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public static final EnumProperty<ChipSide> BACK = EnumProperty.create("back", ChipSide.class);
    public static final EnumProperty<ChipSide> LEFT = EnumProperty.create("left", ChipSide.class);
    public static final EnumProperty<ChipSide> FRONT = EnumProperty.create("front", ChipSide.class);
    public static final EnumProperty<ChipSide> RIGHT = EnumProperty.create("right", ChipSide.class);

    public static final List<EnumProperty<ChipSide>> SIDES = List.of(BACK, LEFT, FRONT, RIGHT);

    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 2, 16);

    public ChipBlock(Properties properties) {
        super(properties);
        BlockState state = stateDefinition.any().setValue(FACING, Direction.NORTH);
        for (EnumProperty<ChipSide> side : SIDES) state = state.setValue(side, ChipSide.NONE);
        registerDefaultState(state);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, BACK, LEFT, FRONT, RIGHT);
    }

    public static EnumProperty<ChipSide> property(Direction side, Direction facing) {
        return SIDES.get(side.get2DDataValue() - facing.get2DDataValue() & 3);
    }

    public static ChipSide getSide(BlockState state, Direction side) {
        return side.getAxis().isHorizontal() ? state.getValue(property(side, state.getValue(FACING))) : ChipSide.NONE;
    }

    public static Component sideName(Direction side, Direction facing) {
        return Component.translatable(CreateCircuits.MOD_ID + ".chip.side." + property(side, facing).getName());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = context.getHorizontalDirection().getOpposite();
        BlockState state = defaultBlockState().setValue(FACING, facing);
        // Wires connect when it is placed, so the sides must be set from the start
        ChipDesign design = context.getItemInHand().get(CircuitsComponents.CHIP_DESIGN.get());
        if (design == null) return state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (design.hasPort(side)) {
                state = state.setValue(property(side, design.facing()), ChipSide.of(design.isOutput(side), false));
            }
        }
        return state;
    }

    @Override
    protected boolean isSignalSource(BlockState state) {
        return true;
    }

    @Override
    protected int getSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        Direction side = direction.getOpposite();
        return getSide(state, side).isOutput() && level.getBlockEntity(pos) instanceof ChipBE chip ? chip.getSignal(side) : 0;
    }

    @Override
    protected int getDirectSignal(BlockState state, BlockGetter level, BlockPos pos, Direction direction) {
        Direction side = direction.getOpposite();
        return getSide(state, side).isOutput() && level.getBlockEntity(pos) instanceof ChipBE chip && chip.isStrong(side)
            ? chip.getSignal(side) : 0;
    }

    @Override
    public boolean canConnectRedstone(BlockState state, BlockGetter level, BlockPos pos, @Nullable Direction direction) {
        // The direction is from the other block to this one
        return direction != null && getSide(state, direction.getOpposite()) != ChipSide.NONE;
    }

    @Override
    public void refresh(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof ChipBE chip) chip.onNeighborChanged();
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean moving) {
        if (!level.isClientSide) refresh(state, level, pos);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof ChipBE chip) chip.tick();
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moving) {
        if (level.isClientSide || !oldState.is(this) || oldState.getValue(FACING) == state.getValue(FACING)) return;
        if (level.getBlockEntity(pos) instanceof ChipBE chip) chip.onTurned();
        level.updateNeighborsAt(pos, this);
        updateOutputSides(level, pos, oldState);
        updateOutputSides(level, pos, state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        super.onRemove(state, level, pos, newState, moving);
        if (level.isClientSide || newState.is(this)) return;
        level.updateNeighborsAt(pos, this);
        updateOutputSides(level, pos, state);
    }

    static void updateOutputSides(Level level, BlockPos pos, BlockState state) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (getSide(state, side).isOutput()) level.updateNeighborsAt(pos.relative(side), state.getBlock());
        }
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos pos, Player player) {
        ItemStack stack = super.getCloneItemStack(state, target, level, pos, player);
        if (level.getBlockEntity(pos) instanceof ChipBE chip) stack.applyComponents(chip.collectComponents());
        return stack;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ChipBE(CircuitsBETypes.CUSTOM_CHIP.get(), pos, state);
    }
}
