package dev.chocoboy.create_circuits.gametest;

import dev.chocoboy.create_circuits.CreateCircuits;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.registries.DeferredBlock;

import java.util.List;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.Collectors;

public final class DeviceTests {

    private DeviceTests() {}

    public static void click(GameTestHelper helper, BlockPos pos, boolean sneaking, GameType mode, ItemStack held) {
        ServerPlayer player = FakePlayerFactory.getMinecraft(helper.getLevel());
        player.gameMode.changeGameModeForPlayer(mode);
        player.getInventory().clearContent();
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        player.setShiftKeyDown(sneaking);
        BlockPos absolute = helper.absolutePos(pos);
        player.gameMode.useItemOn(player, helper.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));
        player.setShiftKeyDown(false);
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
    }

    public static void click(GameTestHelper helper, boolean sneaking) {
        click(helper, CircuitBench.CENTER, sneaking, GameType.SURVIVAL, ItemStack.EMPTY);
    }

    public static void checkSetting(GameTestHelper helper, List<Integer> values, int initial, Supplier<Integer> setting) {
        int start = values.indexOf(initial);
        for (int direction : new int[] {1, -1}) {
            for (int i = 0; i <= values.size(); i++) {
                helper.assertValueEqual(setting.get(), values.get(Math.floorMod(start + direction * i, values.size())),
                    "setting after " + i + " clicks, direction " + direction);
                if (i < values.size()) click(helper, direction < 0);
            }
        }
        click(helper, CircuitBench.CENTER, false, GameType.ADVENTURE, ItemStack.EMPTY);
        helper.assertValueEqual(setting.get(), initial, "setting after a click in adventure mode");
        click(helper, CircuitBench.CENTER, false, GameType.SPECTATOR, ItemStack.EMPTY);
        helper.assertValueEqual(setting.get(), initial, "setting after a click in spectator mode");
        click(helper, CircuitBench.CENTER, false, GameType.SURVIVAL, new ItemStack(Items.STICK));
        helper.assertValueEqual(setting.get(), initial, "setting after a click with an item");

        // Same as spawn protection and the world border
        ServerLevel level = helper.getLevel();
        var border = level.getWorldBorder();
        double size = border.getSize();
        double x = border.getCenterX();
        double z = border.getCenterZ();
        BlockPos pos = helper.absolutePos(CircuitBench.CENTER);
        border.setCenter(pos.getX() + 1000, pos.getZ());
        border.setSize(10);
        try {
            click(helper, false);
        } finally {
            border.setCenter(x, z);
            border.setSize(size);
        }
        helper.assertValueEqual(setting.get(), initial, "setting after a click where building is not allowed");
    }

    /** These are saved in worlds and must never change. */
    public static void checkSavedNames(GameTestHelper helper, DeferredBlock<?> block, String id,
                                       Set<String> properties, Set<String> savedKeys) {
        helper.assertValueEqual(block.getId(), CreateCircuits.asResource(id), "block id");
        helper.assertTrue(BuiltInRegistries.ITEM.containsKey(block.getId()), "missing item " + id);
        helper.assertTrue(BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(block.getId()), "missing block entity type " + id);
        helper.assertValueEqual(block.get().getStateDefinition().getProperties().stream()
            .map(Property::getName).collect(Collectors.toSet()), properties, "properties of " + id);
        CircuitBench.place(helper, block.get(), Direction.NORTH);
        CompoundTag saved = helper.getBlockEntity(CircuitBench.CENTER, BlockEntity.class).saveCustomOnly(helper.getLevel().registryAccess());
        helper.assertValueEqual(saved.keySet(), savedKeys, "saved keys of " + id);
    }

    public static void checkReload(GameTestHelper helper, int offset, BlockState state, ChunkAction before, ChunkAction after) {
        ReloadedChunk chunk = new ReloadedChunk(helper, offset);
        BlockPos pos = chunk.pos(8, 8);
        CompoundTag[] saved = new CompoundTag[1];
        BlockState[] shown = new BlockState[1];
        helper.startSequence()
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenExecute(() -> chunk.set(pos, state))
            .thenIdle(3)
            .thenExecute(() -> before.run(chunk, pos))
            .thenIdle(3)
            .thenExecute(() -> {
                saved[0] = save(helper, chunk.blockEntity(pos));
                shown[0] = chunk.state(pos);
            })
            .thenExecute(chunk::unload)
            .thenWaitUntil(chunk::assertUnloaded)
            .thenExecute(chunk::load)
            .thenWaitUntil(chunk::assertTicking)
            .thenIdle(5)
            .thenExecute(() -> {
                helper.assertValueEqual(save(helper, chunk.blockEntity(pos)), saved[0], "data after loading");
                helper.assertValueEqual(chunk.state(pos), shown[0], "state after loading");
                after.run(chunk, pos);
            })
            .thenExecute(() -> chunk.clear(pos, pos.north(), pos.east(), pos.south(), pos.west()))
            .thenSucceed();
    }

    private static CompoundTag save(GameTestHelper helper, BlockEntity blockEntity) {
        return blockEntity.saveCustomOnly(helper.getLevel().registryAccess());
    }

    @FunctionalInterface
    public interface ChunkAction {
        void run(ReloadedChunk chunk, BlockPos pos);
    }
}
