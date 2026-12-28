package dev.chocoboy.create_circuits.gametest;

import com.mojang.logging.LogUtils;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractFlipFlopBE;
import dev.chocoboy.create_circuits.registry.CircuitsBlocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Hud;
import net.minecraft.client.gui.screens.AccessibilityOnboardingScreen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.DisconnectedScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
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
import org.slf4j.Logger;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

import static dev.chocoboy.create_circuits.gametest.ClientCheck.check;

@EventBusSubscriber(modid = CircuitsTestMod.MOD_ID, value = Dist.CLIENT)
public final class MultiplayerCheck {

    public static final List<Consumer<ServerLevel>> HOST_SETUP = new ArrayList<>();
    public static final List<Consumer<Minecraft>> GUEST_CHECKS = new ArrayList<>();

    public static final BlockPos ORIGIN = new BlockPos(8, -60, 8);

    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String ROLE = System.getProperty("create_circuits.multiplayer", "");
    private static final int PORT = Integer.getInteger("create_circuits.multiplayerPort", 0);
    private static final long TIME_LIMIT = 120_000_000_000L;

    private static final BlockPos ADDER = ORIGIN;
    private static final BlockPos CONSTANT = ORIGIN.east(4);
    private static final BlockPos DISPLAY = CONSTANT.north();
    private static final BlockPos SOURCE = ORIGIN.north(4);
    private static final BlockPos CROSSING = SOURCE.east(3);
    private static final BlockPos LAMP = SOURCE.east(6);
    private static final BlockPos DIVIDER = ORIGIN.east(8);

    private static final long START = System.nanoTime();
    private static boolean titleSeen;
    private static boolean joined;
    private static boolean finished;
    private static int ticksInWorld;
    private static int retryIn;
    private static int step;
    private static int waited;

    private MultiplayerCheck() {}

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (ROLE.isEmpty() || finished) return;
        try {
            check(System.nanoTime() - START < TIME_LIMIT, "took too long");
            tick(Minecraft.getInstance());
        } catch (Throwable error) {
            LOGGER.error("MULTIPLAYER CHECK FAILED: {}", ROLE, error);
            Runtime.getRuntime().halt(1);
        }
    }

    private static void tick(Minecraft minecraft) throws Exception {
        if (minecraft.gui.overlay() != null) return;
        minecraft.options.pauseOnLostFocus = false;
        if (minecraft.gui.screen() instanceof AccessibilityOnboardingScreen) {
            minecraft.options.onboardAccessibility = false;
            minecraft.gui.setScreen(new TitleScreen());
        } else if (!titleSeen && minecraft.gui.screen() instanceof TitleScreen title) {
            titleSeen = true;
            if (ROLE.equals("host")) createWorld(minecraft, title);
            else connect(minecraft);
        } else if (minecraft.gui.screen() instanceof DisconnectedScreen) {
            check(!joined, "disconnected");
            if (--retryIn <= 0) connect(minecraft);
        }
        if (minecraft.level == null || minecraft.player == null) return;
        ticksInWorld++;
        if (ROLE.equals("host")) tickHost(minecraft);
        else tickGuest(minecraft);
    }

    private static void createWorld(Minecraft minecraft, TitleScreen title) {
        // A new name each time, old circuits would keep their data
        minecraft.createWorldOpenFlows().createFreshLevel("multiplayer_check_" + System.currentTimeMillis(),
            new LevelSettings("multiplayer_check", GameType.CREATIVE,
                        new LevelSettings.DifficultySettings(Difficulty.PEACEFUL, false, false), true, WorldDataConfiguration.DEFAULT),
            new WorldOptions(0, false, false),
            registries -> registries.lookupOrThrow(Registries.WORLD_PRESET)
                .getOrThrow(WorldPresets.FLAT).value().createWorldDimensions(), title);
    }

    private static void connect(Minecraft minecraft) {
        retryIn = 60;
        String address = "127.0.0.1:" + PORT;
        ConnectScreen.startConnecting(new TitleScreen(), minecraft, ServerAddress.parseString(address),
            new ServerData("Circuits", address, ServerData.Type.OTHER), false, null);
    }

    private static void tickHost(Minecraft minecraft) {
        IntegratedServer server = minecraft.getSingleplayerServer();
        if (ticksInWorld == 40) {
            server.submit(() -> {
                ServerLevel level = server.overworld();
                place(level);
                HOST_SETUP.forEach(setup -> setup.accept(level));
                // Dev accounts don't exist, and only this PC can connect
                server.setUsesAuthentication(false);
                try {
                    server.getConnection().startTcpServerListener(InetAddress.getByName("127.0.0.1"), PORT);
                } catch (java.io.IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            }).join();
            LOGGER.info("MULTIPLAYER CHECK: host is ready");
        }
        if (ticksInWorld <= 40) return;
        int players = server.getPlayerCount();
        if (!joined && players == 2) {
            joined = true;
            server.execute(() -> {
                for (ServerPlayer player : server.getPlayerList().getPlayers()) {
                    player.teleportTo(server.overworld(), CONSTANT.getX() + 0.5, CONSTANT.getY(), CONSTANT.getZ() + 2.5, Set.of(), 180, 40, true);
                }
            });
        } else if (joined && players == 1) {
            finish(minecraft);
        }
    }

    private static void finish(Minecraft minecraft) {
        finished = true;
        LOGGER.info("MULTIPLAYER CHECK PASSED: {}", ROLE);
        minecraft.stop();
    }

    private static void source(ServerLevel level, BlockPos pos, int strength) {
        level.setBlockAndUpdate(pos, Blocks.TARGET.defaultBlockState());
        level.setBlockAndUpdate(pos, Blocks.TARGET.defaultBlockState().setValue(BlockStateProperties.POWER, strength));
    }

    public static void circuit(ServerLevel level, BlockPos pos, Block block) {
        level.setBlockAndUpdate(pos, block.defaultBlockState().trySetValue(BlockStateProperties.HORIZONTAL_FACING, Direction.SOUTH));
    }

    private static void place(ServerLevel level) {
        circuit(level, ADDER, CircuitsBlocks.ADDER.get());
        source(level, ADDER.west(), 7);
        source(level, ADDER.east(), 5);
        circuit(level, CONSTANT, CircuitsBlocks.CONSTANT.get());
        circuit(level, DISPLAY, CircuitsBlocks.NUMBER_DISPLAY.get());
        circuit(level, DIVIDER, CircuitsBlocks.DIVIDER.get());
        source(level, DIVIDER.west(), 13);
        source(level, DIVIDER.east(), 4);
        for (int i = 1; i <= 5; i++) {
            circuit(level, SOURCE.east(i), i == 3 ? CircuitsBlocks.WIRE_CROSSING.get() : CircuitsBlocks.CIRCUIT_WIRE.get());
        }
        circuit(level, CROSSING.north(), CircuitsBlocks.CIRCUIT_WIRE.get());
        level.setBlockAndUpdate(SOURCE, Blocks.REDSTONE_BLOCK.defaultBlockState());
        level.setBlockAndUpdate(LAMP, Blocks.REDSTONE_LAMP.defaultBlockState());
    }

    private static void tickGuest(Minecraft minecraft) {
        joined = true;
        if (ticksInWorld < 60) return;
        try {
            GUEST_STEPS.get(step).accept(minecraft);
        } catch (AssertionError error) {
            if (++waited < 200) return;
            LOGGER.error("MULTIPLAYER CHECK: step {}, guest at {}, mode {}", step, minecraft.player.position(),
                minecraft.gameMode.getPlayerMode());
            throw error;
        }
        waited = 0;
        if (++step == GUEST_STEPS.size()) finish(minecraft);
    }

    private static final List<Consumer<Minecraft>> GUEST_STEPS = List.of(
        minecraft -> {
            check(minecraft.getSingleplayerServer() == null, "the guest runs its own world");
            check(minecraft.player.distanceToSqr(Vec3.atCenterOf(CONSTANT)) < 16, "the guest is too far away");
            assertOutput(minecraft, ADDER, 12);
            assertOutput(minecraft, CONSTANT, 15);
            assertOutput(minecraft, DIVIDER, 3);
            assertPower(minecraft, DISPLAY, 15);
            assertPower(minecraft, SOURCE.east(5), 15);
            assertPower(minecraft, CROSSING.north(), 0);
            check(minecraft.level.getBlockState(LAMP).getValue(RedstoneLampBlock.LIT), "the lamp is off");
            GUEST_CHECKS.forEach(more -> more.accept(minecraft));
            click(minecraft, CONSTANT);
        },
        minecraft -> {
            assertActionBar(minecraft, "Value: 0");
            assertOutput(minecraft, CONSTANT, 0);
            assertPower(minecraft, DISPLAY, 0);
            click(minecraft, DIVIDER);
        },
        minecraft -> {
            assertActionBar(minecraft, "Mode: Remainder");
            assertOutput(minecraft, DIVIDER, 1);
            minecraft.gameMode.startDestroyBlock(CROSSING, Direction.UP);
        },
        minecraft -> {
            check(minecraft.level.getBlockState(CROSSING).isAir(), "the crossing is still there");
            assertPower(minecraft, SOURCE.east(2), 15);
            assertPower(minecraft, SOURCE.east(5), 0);
            check(!minecraft.level.getBlockState(LAMP).getValue(RedstoneLampBlock.LIT), "the lamp is still on");
        });

    private static void click(Minecraft minecraft, BlockPos pos) {
        minecraft.gameMode.useItemOn(minecraft.player, InteractionHand.MAIN_HAND,
            new BlockHitResult(Vec3.atBottomCenterOf(pos).add(0, 0.125, 0), Direction.UP, pos, false));
    }

    public static void assertOutput(Minecraft minecraft, BlockPos pos, int expected) {
        var state = minecraft.level.getBlockState(pos);
        int output = state.getAnalogOutputSignal(minecraft.level, pos, Direction.NORTH);
        check(output == expected, "the guest sees output " + output + " instead of " + expected + " at " + state);
        if (minecraft.level.getBlockEntity(pos) instanceof AbstractFlipFlopBE be) {
            check(be.getOutput() == expected, "the guest's data has output " + be.getOutput() + " at " + state);
        }
    }

    private static void assertPower(Minecraft minecraft, BlockPos pos, int expected) {
        var state = minecraft.level.getBlockState(pos);
        check(state.getValue(BlockStateProperties.POWER) == expected, "the guest sees " + state + " instead of " + expected);
    }

    private static void assertActionBar(Minecraft minecraft, String expected) {
        Component shown = ObfuscationReflectionHelper.getPrivateValue(Hud.class, minecraft.gui.hud, "overlayMessageString");
        check(shown != null && shown.getString().equals(expected), "the guest's action bar shows " + shown);
    }
}
