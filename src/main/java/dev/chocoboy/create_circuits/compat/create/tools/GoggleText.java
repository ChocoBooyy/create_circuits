package dev.chocoboy.create_circuits.compat.create.tools;

import com.simibubi.create.foundation.utility.CreateLang;
import dev.chocoboy.create_circuits.CreateCircuits;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

public final class GoggleText {

    private GoggleText() {}

    public static MutableComponent text(String key, Object... args) {
        return Component.translatable(CreateCircuits.MOD_ID + ".goggles." + key, args);
    }

    public static MutableComponent onOff(boolean on) {
        return text(on ? "on" : "off");
    }

    public static MutableComponent value(String key, Object value) {
        MutableComponent shown = value instanceof MutableComponent component
            ? component : Component.literal(String.valueOf(value));
        return text(key, shown.withStyle(ChatFormatting.AQUA)).withStyle(ChatFormatting.GRAY);
    }

    /** Client only. */
    public static void show(List<Component> tooltip, List<MutableComponent> lines) {
        for (int i = 0; i < lines.size(); i++) {
            CreateLang.builder().add(lines.get(i)).forGoggles(tooltip, i == 0 ? 0 : 1);
        }
    }
}
