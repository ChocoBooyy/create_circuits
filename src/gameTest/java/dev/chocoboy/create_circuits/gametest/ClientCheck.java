package dev.chocoboy.create_circuits.gametest;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.CreateCompat;
import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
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
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.util.ObfuscationReflectionHelper;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

@EventBusSubscriber(modid = CircuitsTestMod.MOD_ID, value = Dist.CLIENT)
public final class ClientCheck {

    public static final List<Runnable> EXTRA_CHECKS = new ArrayList<>();

    private static final List<Step> STEPS = new ArrayList<>();
    private static final int FIRST_STEP = 120;
    private static final int STEP_LENGTH = 30;

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("create_circuits.clientCheck");

    private static boolean titleSeen;
    private static boolean placed;
    private static int ticksInWorld;
    private static BlockPos origin;

    private static BlockPos displays;
    private static BlockPos clock;

    static {
        addStep("number_displays", ClientCheck::placeDisplays, ClientCheck::checkDisplays);
        addStep("new_circuits", ClientCheck::placeNewCircuits, minecraft ->
            check(minecraft.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(clock), "not looking at the clock"));
        addStep("action_bar", minecraft -> KeyMapping.click(minecraft.options.keyUse.getKey()), ClientCheck::checkActionBar);
    }

    private ClientCheck() {}

    private record Step(String name, Consumer<Minecraft> prepare, Consumer<Minecraft> verify) {}

    public static void addStep(String name, Consumer<Minecraft> prepare, Consumer<Minecraft> verify) {
        STEPS.add(new Step(name, prepare, verify));
    }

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
            origin = minecraft.player.blockPosition().offset(-27, 0, -14);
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
            screenshot(minecraft, "circuits");
        } else if (ticksInWorld >= FIRST_STEP && ticksInWorld < FIRST_STEP + STEPS.size() * STEP_LENGTH) {
            Step step = STEPS.get((ticksInWorld - FIRST_STEP) / STEP_LENGTH);
            int tick = (ticksInWorld - FIRST_STEP) % STEP_LENGTH;
            if (tick == 0) {
                step.prepare().accept(minecraft);
            } else if (tick == 22) {
                screenshot(minecraft, step.name());
            } else if (tick == 25) {
                step.verify().accept(minecraft);
                LOGGER.info("CLIENT CHECK: {} passed", step.name());
            }
        } else if (ticksInWorld == FIRST_STEP + STEPS.size() * STEP_LENGTH + 20) {
            LOGGER.info("CLIENT CHECK PASSED");
            minecraft.stop();
        }
    }

    private static void screenshot(Minecraft minecraft, String name) {
        Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.getMainRenderTarget(), message -> {});
    }

    private static List<DeferredBlock<?>> allBlocks() {
        List<DeferredBlock<?>> blocks = new ArrayList<>(CircuitsBlocks.getAllBlocks());
        if (CreateCircuits.isCreateLoaded()) blocks.addAll(CreateCompat.getBlocks());
        return blocks;
    }

    private static void checkModelsAndTooltips(Minecraft minecraft) {
        var models = minecraft.getModelManager();
        for (var circuit : allBlocks()) {
            ItemStack stack = circuit.toStack();
            for (var state : circuit.get().getStateDefinition().getPossibleStates()) {
                check(models.getBlockModelShaper().getBlockModel(state) != models.getMissingModel(), "missing model for " + state);
                check(models.getBlockModelShaper().getBlockModel(state).getRenderTypes(state, RandomSource.create(), ModelData.EMPTY)
                    .contains(RenderType.cutoutMipped()), "wrong layer for " + state);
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
                .trySetValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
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
            if (circuit == CircuitsBlocks.CLOCK) {
                pos = pos.east(3);
                continue;
            }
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
        LOGGER.info("CLIENT CHECK: outputs synced to the client, {} of {} active", lit, CircuitsBlocks.getAllBlocks().size());
    }

    private static void onServer(Minecraft minecraft, Consumer<ServerLevel> action) {
        var server = minecraft.getSingleplayerServer();
        server.submit(() -> action.accept(server.overworld())).join();
    }

    private static void view(Minecraft minecraft, Vec3 feet, Vec3 target) {
        var player = minecraft.player;
        minecraft.setScreen(null);
        minecraft.options.hideGui = false;
        player.getAbilities().flying = true;
        player.onUpdateAbilities();
        player.setDeltaMovement(Vec3.ZERO);
        player.setPos(feet);
        player.lookAt(EntityAnchorArgument.Anchor.EYES, target);
        float yaw = player.getYRot();
        float pitch = player.getXRot();
        onServer(minecraft, level -> level.players().getFirst().connection.teleport(feet.x, feet.y, feet.z, yaw, pitch));
    }

    private static void placeDisplays(Minecraft minecraft) {
        displays = minecraft.player.blockPosition().offset(-7, 0, 14);
        onServer(minecraft, level -> {
            for (int value = 0; value < 16; value++) {
                BlockPos pos = displayPos(value);
                level.setBlockAndUpdate(pos, CircuitsBlocks.NUMBER_DISPLAY.get().defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                level.setBlockAndUpdate(pos.north(), Blocks.TARGET.defaultBlockState());
                level.setBlockAndUpdate(pos.north(), Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, value));
            }
        });
        Vec3 middle = Vec3.atBottomCenterOf(displays).add(7, 0, 1.5);
        view(minecraft, middle.add(0, 6, 4), middle);
    }

    private static BlockPos displayPos(int value) {
        return displays.offset(value % 8 * 2, 0, value / 8 * 3);
    }

    private static void checkDisplays(Minecraft minecraft) {
        for (int value = 0; value < 16; value++) {
            check(minecraft.level.getBlockState(displayPos(value)).getValue(BlockStateProperties.POWER) == value,
                "the display for " + value + " shows " + minecraft.level.getBlockState(displayPos(value)));
        }
    }

    private static void placeNewCircuits(Minecraft minecraft) {
        clock = displays.offset(7, 0, 12);
        List<DeferredBlock<?>> devices = CircuitBench.devices();
        onServer(minecraft, level -> {
            for (int i = 0; i < devices.size(); i++) {
                level.setBlockAndUpdate(clock.east(2 * i), devices.get(i).get().defaultBlockState()
                    .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
            }
        });
        view(minecraft, Vec3.atBottomCenterOf(clock).add(0, 0.5, 2), Vec3.atBottomCenterOf(clock));
    }

    private static void checkActionBar(Minecraft minecraft) {
        Component shown = ObfuscationReflectionHelper.getPrivateValue(Gui.class, minecraft.gui, "overlayMessageString");
        check(shown != null && shown.getString().equals("Period: 40 ticks"), "the action bar shows " + shown);
        onServer(minecraft, level -> check(((ClockBE) level.getBlockEntity(clock)).getPeriod() == 40, "the period did not change"));
    }

    public static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
