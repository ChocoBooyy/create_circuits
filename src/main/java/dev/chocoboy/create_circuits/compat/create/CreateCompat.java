package dev.chocoboy.create_circuits.compat.create;

import dev.chocoboy.create_circuits.CreateCircuits;
import dev.chocoboy.create_circuits.compat.create.display.CircuitsDisplaySources;
import dev.chocoboy.create_circuits.compat.create.ponder.CircuitsPonderPlugin;
import dev.chocoboy.create_circuits.signal.SignalReaders;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;

import java.util.function.BiConsumer;

/** Only use after checking isCreateLoaded(), these classes need Create. */
public final class CreateCompat {

    private static final int MAX_RPM = 256;

    private CreateCompat() {}

    public static void init(IEventBus modEventBus) {
        SignalReaders.addSource((level, pos) -> CreateSignalHelper.getSpeedSignalFrom(level, pos, MAX_RPM));
        SignalReaders.addSource(CreateSignalHelper::getStressSignalFrom);
        MachineWatcher.init();
        CircuitsDisplaySources.register(modEventBus);
    }

    public static void onCircuitLoaded(Level level, BlockPos pos) {
        MachineWatcher.onCircuitLoaded(level, pos);
    }

    public static void registerPonder() {
        PonderIndex.addPlugin(new CircuitsPonderPlugin());
    }

    public static void providePonderLang(BiConsumer<String, String> consumer) {
        registerPonder();
        PonderIndex.getLangAccess().provideLang(CreateCircuits.MOD_ID, consumer);
    }
}
