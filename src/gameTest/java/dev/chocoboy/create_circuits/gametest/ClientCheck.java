package dev.chocoboy.create_circuits.gametest;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipBlock;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPackerItem;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipPacking;
import dev.chocoboy.create_circuits.content.blocks.chip.ChipSide;
import dev.chocoboy.create_circuits.content.blocks.timing.clock.ClockBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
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
    private static BlockPos wires;
    private static BlockPos chips;

    static {
        addStep("number_displays", ClientCheck::placeDisplays, ClientCheck::checkDisplays);
        addStep("new_circuits", ClientCheck::placeNewCircuits, minecraft ->
            check(minecraft.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(clock), "not looking at the clock"));
        addStep("action_bar", minecraft -> KeyMapping.click(minecraft.options.keyUse.getKey()), ClientCheck::checkActionBar);
        addSettingStep(CircuitsBlocks.DELAY, "Delay: 40 ticks");
        addSettingStep(CircuitsBlocks.CONSTANT, "Value: 0");
        addSettingStep(CircuitsBlocks.DIVIDER, "Mode: Remainder");
        addStep("subtractor_off", minecraft -> placeSubtractor(minecraft, 12), minecraft -> checkSubtractor(minecraft, false));
        // Only the strength changes, the block state stays the same
        addStep("subtractor_on", minecraft -> placeSubtractor(minecraft, 5), minecraft -> checkSubtractor(minecraft, true));
        addStep("wires", ClientCheck::placeWires, ClientCheck::checkWires);
        addStep("chips", ClientCheck::placeChips, ClientCheck::checkChips);
        addStep("chip_packer", minecraft -> {
            lookAtChipCircuit(minecraft, 0);
            minecraft.player.getInventory().setSelectedSlot(0);
        }, minecraft -> KeyMapping.click(minecraft.options.keyUse.getKey()));
        addStep("chip_selection", minecraft -> lookAtChipCircuit(minecraft, 1), minecraft -> {
            checkCorner(minecraft, true);
            KeyMapping.click(minecraft.options.keyUse.getKey());
        });
        addStep("chip_packed", minecraft -> {}, minecraft -> {
            checkCorner(minecraft, false);
            checkActionBar(minecraft, "Packed 2 blocks. Inputs: left, right. Outputs: front");
        });
    }

    private static void addSettingStep(DeferredBlock<?> device, String expected) {
        String name = device.getId().getPath();
        addStep("look_at_" + name, minecraft -> lookAtDevice(minecraft, device), minecraft ->
            check(minecraft.hitResult instanceof BlockHitResult hit && hit.getBlockPos().equals(devicePos(device)), "not looking at " + name));
        addStep("set_" + name, minecraft -> KeyMapping.click(minecraft.options.keyUse.getKey()), minecraft -> checkActionBar(minecraft, expected));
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
            if (minecraft.gui.overlay() != null) return;
            if (minecraft.gui.screen() instanceof AccessibilityOnboardingScreen) {
                minecraft.options.onboardAccessibility = false;
                minecraft.gui.setScreen(new TitleScreen());
            } else if (minecraft.gui.screen() instanceof TitleScreen title) {
                titleSeen = true;
                LOGGER.info("CLIENT CHECK: title screen reached");
                minecraft.options.pauseOnLostFocus = false;
                minecraft.createWorldOpenFlows().createFreshLevel("client_check",
                    new LevelSettings("client_check", GameType.CREATIVE,
                        new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
                    new WorldOptions(0, false, false),
                    registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                        .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), title);
            }
            return;
        }
        if (minecraft.player == null || minecraft.level == null) return;
        ticksInWorld++;
        if (ticksInWorld == 40) {
            checkModelsAndTooltips(minecraft);
            origin = minecraft.player.blockPosition().offset(-3 * CircuitsBlocks.getAllBlocks().size() / 2, 0, -24);
            ServerLevel server = minecraft.getSingleplayerServer().overworld();
            minecraft.getSingleplayerServer().execute(() -> {
                // The player keeps items from the last run
                server.players().getFirst().getInventory().clearContent();
                placeCircuits(server);
            });
            minecraft.player.setXRot(25);
            minecraft.player.setYRot(180);
        } else if (ticksInWorld == 100) {
            checkSyncedOutputs(minecraft);
            EXTRA_CHECKS.forEach(Runnable::run);
            hideHud(minecraft, true);
            minecraft.gui.setScreen(null);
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

    private static void hideHud(Minecraft minecraft, boolean hidden) {
        if (minecraft.gui.hud.isHidden() != hidden) minecraft.gui.hud.toggle();
    }

    private static void screenshot(Minecraft minecraft, String name) {
        Screenshot.grab(minecraft.gameDirectory, name + ".png", minecraft.gameRenderer.mainRenderTarget(), 1, message -> {});
    }

    private static void checkModelsAndTooltips(Minecraft minecraft) {
        var models = minecraft.getModelManager();
        for (var circuit : CircuitsBlocks.getAllBlocks()) {
            ItemStack stack = circuit.toStack();
            for (var state : circuit.get().getStateDefinition().getPossibleStates()) {
                BlockStateModel model = models.getBlockStateModelSet().get(state);
                check(model != models.getBlockStateModelSet().missingModel(), "missing model for " + state);
                List<BakedQuad> quads = quads(minecraft, BlockPos.ZERO, state);
                check(!quads.isEmpty() && quads.stream().noneMatch(quad -> isMissing(quad.materialInfo().sprite())), "missing texture for " + state);
                check(quads.stream().noneMatch(quad -> quad.materialInfo().layer() == ChunkSectionLayer.TRANSLUCENT), "wrong layer for " + state);
            }
            ItemStackRenderState item = new ItemStackRenderState();
            minecraft.getItemModelResolver().updateForTopItem(item, stack, ItemDisplayContext.GUI, null, null, 0);
            check(!item.isEmpty() && !isMissing(item.pickParticleMaterial(RandomSource.create()).sprite()), "missing item model for " + stack);
            check(Language.getInstance().has(stack.getItem().getDescriptionId()), "no name for " + stack);
            check(Language.getInstance().has(stack.getItem().getDescriptionId() + ".tooltip"), "no tooltip text for " + stack);
            List<Component> lines = stack.getTooltipLines(Item.TooltipContext.EMPTY, null, TooltipFlag.NORMAL);
            String expected = I18n.get(stack.getItem().getDescriptionId() + ".tooltip");
            check(lines.stream().filter(line -> line.getString().equals(expected)).count() == 1, "tooltip not shown once: " + lines);
            LOGGER.info("CLIENT CHECK: {} | {}", lines.getFirst().getString(), expected);
        }
    }

    private static boolean isMissing(TextureAtlasSprite sprite) {
        return sprite.contents().name().equals(MissingTextureAtlasSprite.getLocation());
    }

    private static List<BakedQuad> quads(Minecraft minecraft, BlockPos pos, BlockState state) {
        BlockAndTintGetter level = minecraft.level == null ? BlockAndTintGetter.EMPTY : minecraft.level;
        List<BlockStateModelPart> parts = new ArrayList<>();
        minecraft.getModelManager().getBlockStateModelSet().get(state).collectParts(level, pos, state, RandomSource.create(), parts);
        List<BakedQuad> quads = new ArrayList<>();
        for (BlockStateModelPart part : parts) {
            quads.addAll(part.getQuads(null));
            for (Direction side : Direction.values()) quads.addAll(part.getQuads(side));
        }
        return quads;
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
                server.getBlockState(circuitPos).getAnalogOutputSignal(server, circuitPos, Direction.NORTH)).join();
            int onClient = state.getAnalogOutputSignal(minecraft.level, pos, Direction.NORTH);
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
        minecraft.gui.setScreen(null);
        hideHud(minecraft, false);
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
        lookAtDevice(minecraft, CircuitsBlocks.CLOCK);
    }

    private static BlockPos devicePos(DeferredBlock<?> device) {
        return clock.east(2 * CircuitBench.devices().indexOf(device));
    }

    private static void lookAtDevice(Minecraft minecraft, DeferredBlock<?> device) {
        Vec3 pos = Vec3.atBottomCenterOf(devicePos(device));
        view(minecraft, pos.add(0, 0.5, 2), pos);
    }

    private static void checkActionBar(Minecraft minecraft, String expected) {
        Component shown = ObfuscationReflectionHelper.getPrivateValue(Hud.class, minecraft.gui.hud, "overlayMessageString");
        check(shown != null && shown.getString().equals(expected), "the action bar shows " + shown);
    }

    private static BlockPos subtractor() {
        return displays.offset(-8, 0, 4);
    }

    private static void placeSubtractor(Minecraft minecraft, int right) {
        onServer(minecraft, level -> {
            BlockPos pos = subtractor();
            DeferredBlock<?>[] row = {CircuitsBlocks.SUBTRACTOR, CircuitsBlocks.DIVIDER, CircuitsBlocks.SELECTOR};
            for (int i = 0; i < row.length; i++) {
                BlockPos circuit = pos.east(4 * i);
                if (!level.getBlockState(circuit).is(row[i].get())) {
                    level.setBlockAndUpdate(circuit, row[i].get().defaultBlockState()
                        .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
                    level.setBlockAndUpdate(circuit.west(), Blocks.TARGET.defaultBlockState());
                    level.setBlockAndUpdate(circuit.east(), Blocks.TARGET.defaultBlockState());
                }
                level.setBlockAndUpdate(circuit.west(), Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, 7));
                level.setBlockAndUpdate(circuit.east(), Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, right));
            }
            level.setBlockAndUpdate(pos.offset(8, 0, 1), (right > 7 ? Blocks.REDSTONE_BLOCK : Blocks.AIR).defaultBlockState());
        });
        Vec3 middle = Vec3.atBottomCenterOf(subtractor()).add(4, 0, 0);
        view(minecraft, middle.add(0, 3, 4), middle);
    }

    private static void checkSubtractor(Minecraft minecraft, boolean lit) {
        BlockPos pos = subtractor();
        var state = minecraft.level.getBlockState(pos);
        check(state.getValue(AbstractSignalBlock.INPUT_A) && state.getValue(AbstractSignalBlock.INPUT_B), "an input of the subtractor is off");
        boolean shown = quads(minecraft, pos, state).stream()
            .anyMatch(quad -> quad.materialInfo().sprite().contents().name().getPath().endsWith("subtractor_10"));
        check(shown == lit, "the light of the subtractor is " + (shown ? "on" : "off"));
    }

    private static void placeWires(Minecraft minecraft) {
        BlockPos crossing = clock.offset(5, 0, 12);
        wires = crossing;
        onServer(minecraft, level -> {
            level.setBlockAndUpdate(crossing, CircuitsBlocks.WIRE_CROSSING.get().defaultBlockState());
            for (int i = 1; i < 4; i++) {
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    level.setBlockAndUpdate(crossing.relative(side, i), CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState());
                }
            }
            level.setBlockAndUpdate(crossing.offset(2, 0, -1), CircuitsBlocks.CIRCUIT_WIRE.get().defaultBlockState());
            level.setBlockAndUpdate(crossing.west(4), Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(crossing.east(4), Blocks.REDSTONE_LAMP.defaultBlockState());
            level.setBlockAndUpdate(crossing.south(4), Blocks.REDSTONE_LAMP.defaultBlockState());
        });
        Vec3 middle = Vec3.atBottomCenterOf(crossing);
        view(minecraft, middle.add(0, 4, 4), middle);
    }

    private static void checkWires(Minecraft minecraft) {
        check(minecraft.level.getBlockState(wires.east(3)).getValue(BlockStateProperties.POWER) == 15, "the wire is off");
        check(minecraft.level.getBlockState(wires.south(3)).getValue(BlockStateProperties.POWER) == 0, "the other wire is on");
    }

    private static void placeChips(Minecraft minecraft) {
        chips = wires.offset(0, 0, 14);
        onServer(minecraft, level -> {
            level.setBlockAndUpdate(chips, ChipTests.facing(CircuitsBlocks.AND_GATE.get(), Direction.SOUTH));
            level.setBlockAndUpdate(chips.north(), ChipTests.facing(CircuitsBlocks.NOT_GATE.get(), Direction.SOUTH));
            level.setBlockAndUpdate(chips.west(), Blocks.REDSTONE_BLOCK.defaultBlockState());
            level.setBlockAndUpdate(chips.east(), Blocks.TARGET.defaultBlockState());
            ItemStack chip = ChipTests.withDesign(ChipPacking.pack(level, chips, chips.north(), Direction.SOUTH).design());
            for (int i = 0; i < 4; i++) {
                Direction facing = Direction.from2DDataValue(i);
                BlockPos pos = chips.offset(3 * i - 5, 0, -3);
                ChipTests.place(level, pos, chip, facing);
                level.setBlockAndUpdate(pos.relative(facing.getClockWise()), Blocks.REDSTONE_BLOCK.defaultBlockState());
            }
            level.setBlockAndUpdate(chips.offset(-3, 0, 0), ChipTests.facing(CircuitsBlocks.CUSTOM_CHIP.get(), Direction.SOUTH));
            var inventory = level.players().getFirst().getInventory();
            inventory.setItem(0, CircuitsBlocks.CHIP_PACKER.toStack());
            inventory.setItem(1, CircuitsBlocks.CUSTOM_CHIP.toStack());
            inventory.setItem(2, chip);
        });
        Vec3 middle = Vec3.atBottomCenterOf(chips).add(0, 0, -1.5);
        view(minecraft, middle.add(0, 3.5, 3.5), middle);
    }

    private static void checkChips(Minecraft minecraft) {
        for (int i = 0; i < 4; i++) {
            var state = minecraft.level.getBlockState(chips.offset(3 * i - 5, 0, -3));
            check(state.is(CircuitsBlocks.CUSTOM_CHIP.get()) && state.getValue(ChipBlock.LEFT) == ChipSide.INPUT_ON
                && state.getValue(ChipBlock.RIGHT) == ChipSide.INPUT_OFF && state.getValue(ChipBlock.FRONT) == ChipSide.OUTPUT_ON
                && state.getValue(ChipBlock.BACK) == ChipSide.NONE, "chip " + i + " looks like " + state);
        }
    }

    private static void lookAtChipCircuit(Minecraft minecraft, int distance) {
        Vec3 pos = Vec3.atBottomCenterOf(chips.north(distance));
        view(minecraft, pos.add(0, 0.5, 2), pos);
    }

    private static void checkCorner(Minecraft minecraft, boolean selected) {
        BlockPos corner = ChipPackerItem.getCorner(minecraft.player.getInventory().getItem(0), minecraft.level);
        check(selected ? chips.equals(corner) : corner == null, "the first corner is " + corner);
    }

    private static void checkActionBar(Minecraft minecraft) {
        checkActionBar(minecraft, "Period: 40 ticks");
        onServer(minecraft, level -> check(((ClockBE) level.getBlockEntity(clock)).getPeriod() == 40, "the period did not change"));
    }

    public static void check(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }
}
