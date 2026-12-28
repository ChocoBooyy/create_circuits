package dev.chocoboy.create_circuits.compat.create.threshold;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBoard;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import dev.chocoboy.create_circuits.CreateCircuits;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.BlockHitResult;

import java.util.List;

public class ThresholdBehaviour extends ScrollValueBehaviour {

    public static final int SPEED_ROW = 0;
    public static final int STRESS_ROW = 1;
    public static final int MAX_SPEED = 256;
    public static final int MAX_STRESS = 100;

    private static final int DEFAULT_SPEED = 64;
    private static final String STRESS = "ThresholdStress";

    private final KineticThresholdBlockEntity threshold;
    private boolean stress;

    public ThresholdBehaviour(KineticThresholdBlockEntity be) {
        super(text("title"), be, new ThresholdValueBox());
        threshold = be;
        value = DEFAULT_SPEED;
        withFormatter(shown -> stress ? shown + "%" : Integer.toString(shown));
    }

    private static MutableComponent text(String key, Object... args) {
        return Component.translatable(CreateCircuits.MOD_ID + ".kinetic_threshold." + key, args);
    }

    public boolean isStress() {
        return stress;
    }

    private static int clamp(int row, int value) {
        return Mth.clamp(value, 1, row == STRESS_ROW ? MAX_STRESS : MAX_SPEED);
    }

    @Override
    public ValueSettingsBoard createBoard(Player player, BlockHitResult hitResult) {
        return new ValueSettingsBoard(label, MAX_SPEED, 32, List.of(text("speed"), text("stress")),
            new ValueSettingsFormatter(settings -> text(settings.row() == STRESS_ROW ? "percent" : "rpm",
                clamp(settings.row(), settings.value()))));
    }

    @Override
    public void setValueSettings(Player player, ValueSettings settings, boolean ctrlDown) {
        int next = clamp(settings.row(), settings.value());
        boolean nextStress = settings.row() == STRESS_ROW;
        if (next == value && nextStress == stress) return;
        stress = nextStress;
        value = next;
        threshold.onSettingChanged();
        playFeedbackSound(this);
    }

    @Override
    public void setValue(int next) {
        next = clamp(stress ? STRESS_ROW : SPEED_ROW, next);
        if (next == value) return;
        value = next;
        threshold.onSettingChanged();
    }

    @Override
    public ValueSettings getValueSettings() {
        return new ValueSettings(stress ? STRESS_ROW : SPEED_ROW, value);
    }

    @Override
    public String getClipboardKey() {
        return "KineticThreshold";
    }

    @Override
    public void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        tag.putBoolean(STRESS, stress);
    }

    @Override
    public void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        stress = tag.getBoolean(STRESS);
        value = clamp(stress ? STRESS_ROW : SPEED_ROW, value);
    }
}
