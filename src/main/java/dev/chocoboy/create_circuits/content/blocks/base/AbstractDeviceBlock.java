package dev.chocoboy.create_circuits.content.blocks.base;

import dev.chocoboy.create_circuits.signal.SignalInputs;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;

public abstract class AbstractDeviceBlock extends AbstractFlipFlopBlock {

    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");

    public static final BooleanProperty INPUT_A = AbstractSignalBlock.INPUT_A;
    public static final BooleanProperty INPUT_B = AbstractSignalBlock.INPUT_B;
    public static final BooleanProperty INPUT_CONTROL = BooleanProperty.create("input_control");

    protected AbstractDeviceBlock(Properties properties) {
        super(properties);
        registerDefaultState(withInputs(withOutput(stateDefinition.any().setValue(FACING, Direction.NORTH), 0), SignalInputs.NONE));
    }

    protected boolean isTwoInput() {
        return false;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE, INPUT_A);
        if (isTwoInput()) builder.add(INPUT_B);
    }

    BlockState withInputs(BlockState state, SignalInputs inputs) {
        return state.trySetValue(INPUT_A, inputs.a() > 0)
            .trySetValue(INPUT_B, inputs.b() > 0)
            .trySetValue(INPUT_CONTROL, inputs.control() > 0);
    }

    protected BlockState withOutput(BlockState state, int output) {
        return state.setValue(ACTIVE, output > 0);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Adjustable adjustable)
                || !player.getMainHandItem().isEmpty() || !player.mayBuild() || !level.mayInteract(player, pos)) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            boolean down = player.isSecondaryUseActive();
            adjustable.step(down ? -1 : 1);
            player.displayClientMessage(adjustable.describeSetting(), true);
            level.playSound(null, pos, SoundEvents.COMPARATOR_CLICK, SoundSource.BLOCKS, 0.3f, down ? 0.5f : 0.55f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof AbstractDeviceBE device) device.tick();
    }

    @Override
    public void refresh(BlockState state, Level level, BlockPos pos) {
        if (level.getBlockEntity(pos) instanceof AbstractDeviceBE device && !device.isRestored()) device.onNeighborChanged();
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean isMoving) {
        if (level.isClientSide) return;
        boolean placed = !oldState.is(this);
        if (placed || oldState.getValue(FACING) != state.getValue(FACING)) {
            if (!placed) updateOutputSide(level, pos, oldState);
            if (level.getBlockEntity(pos) instanceof AbstractDeviceBE device) device.onPlacedOrTurned();
            updateOutputSide(level, pos, state);
        }
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        super.onRemove(state, level, pos, newState, isMoving);
        if (!level.isClientSide && !newState.is(this)) updateOutputSide(level, pos, state);
    }

    static void updateOutputSide(Level level, BlockPos pos, BlockState state) {
        if (state.isSignalSource()) {
            level.updateNeighborsAt(pos.relative(state.getValue(FACING).getOpposite()), state.getBlock());
        }
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
