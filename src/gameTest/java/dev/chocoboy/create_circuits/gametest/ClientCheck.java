package dev.chocoboy.create_circuits.gametest;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;

@EventBusSubscriber(modid = CircuitsTestMod.MOD_ID, value = Dist.CLIENT)
public final class ClientCheck {

    public static final List<Runnable> EXTRA_CHECKS = new ArrayList<>();

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("create_circuits.clientCheck");

    private static boolean titleSeen;
    private static boolean placed;
    private static int ticksInWorld;
    private static BlockPos origin;

    private ClientCheck() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ENABLED) return;
        try {
            tick(Minecraft.getInstance());
        } catch (Throwable error) {
            LOGGER.error("CLIENT CHECK FAILED", error);
            Runtime.getRuntime().halt(1);
        }
    }

    private static void tick(Minecraft minecraft) {
        if (!titleSeen) {
            if (minecraft.getOverlay() != null) return;
            if (minecraft.screen instanceof AccessibilityOnboardingScreen) {
                minecraft.options.onboardAccessibility = false;
                minecraft.setScreen(new TitleScreen());
            } else if (minecraft.screen instanceof TitleScreen title) {
                titleSeen = true;
                LOGGER.info("CLIENT CHECK: title screen reached");
                checkModelsAndTooltips(minecraft);
                minecraft.options.pauseOnLostFocus = false;
                minecraft.createWorldOpenFlows().createFreshLevel("client_check",
                    new LevelSettings("client_check", GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                        new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(0, false, false),
                    registries -> registries.registryOrThrow(Registries.WORLD_PRESET)
                        .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), title);
            }
            return;
        }
        if (minecraft.player == null || minecraft.level == null) return;
        ticksInWorld++;
        if (ticksInWorld == 40) {
            origin = minecraft.player.blockPosition().offset(-18, 0, -12);
            ServerLevel server = minecraft.getSingleplayerServer().overworld();
            minecraft.getSingleplayerServer().execute(() -> placeCircuits(server));
            minecraft.player.setXRot(25);
            minecraft.player.setYRot(180);
        } else if (ticksInWorld == 100) {
            checkSyncedOutputs(minecraft);
            EXTRA_CHECKS.forEach(Runnable::run);
            minecraft.options.hideGui = true;
            minecraft.setScreen(null);
        } else if (ticksInWorld == 110) {
            Screenshot.grab(minecraft.gameDirectory, "circuits.png", minecraft.getMainRenderTarget(), message -> {});
        } else if (ticksInWorld == 130) {
            LOGGER.info("CLIENT CHECK PASSED");
            minecraft.stop();
        }
    }

    private static void checkModelsAndTooltips(Minecraft minecraft) {
        var models = minecraft.getModelManager();
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            ItemStack stack = circuit.toStack();
            for (var state : circuit.get().getStateDefinition().getPossibleStates()) {
                check(models.getBlockModelShaper().getBlockModel(state) != models.getMissingModel(), "missing model for " + state);
                check(ItemBlockRenderTypes.getRenderLayers(state).contains(RenderType.cutoutMipped()), "wrong layer for " + state);
            }
            check(minecraft.getItemRenderer().getModel(stack, null, null, 0) != models.getMissingModel(), "missing item model for " + stack);
            check(I18n.exists(stack.getDescriptionId()), "no name for " + stack);
            check(I18n.exists(stack.getDescriptionId() + ".tooltip"), "no tooltip text for " + stack);
            List<Component> lines = stack.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL);
            String expected = I18n.get(stack.getDescriptionId() + ".tooltip");
            check(lines.stream().filter(line -> line.getString().equals(expected)).count() == 1, "tooltip not shown once: " + lines);
            LOGGER.info("CLIENT CHECK: {} | {}", lines.getFirst().getString(), expected);
        }
    }

    private static void placeCircuits(ServerLevel level) {
        BlockPos pos = origin;
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            level.setBlockAndUpdate(pos, circuit.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            level.setBlockAndUpdate(pos.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            pos = pos.east(3);
        }
        placed = true;
    }

    private static void checkSyncedOutputs(Minecraft minecraft) {
        check(placed, "circuits were not placed");
        BlockPos pos = origin;
        var server = minecraft.getSingleplayerServer().overworld();
        int lit = 0;
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            var state = minecraft.level.getBlockState(pos);
            check(state.is(circuit.get()), "client does not see " + circuit.getId());
            BlockPos circuitPos = pos;
            // Block entities must be read on the thread of their level
            int onServer = server.getServer().submit(() ->
                server.getBlockState(circuitPos).getAnalogOutputSignal(server, circuitPos)).join();
            int onClient = state.getAnalogOutputSignal(minecraft.level, pos);
            check(onServer == onClient, circuit.getId() + " outputs " + onServer + " but the client has " + onClient);
            if (onClient > 0) lit++;
            pos = pos.east(3);
        }
        check(lit > 0, "no circuit has an output, so syncing was not tested");
        LOGGER.info("CLIENT CHECK: outputs synced to the client, {} of 13 active", lit);
    }

    public static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
