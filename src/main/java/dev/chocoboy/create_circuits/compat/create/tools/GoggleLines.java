package dev.chocoboy.create_circuits.compat.create.tools;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.List;

public interface GoggleLines extends IHaveGoggleInformation {

    List<MutableComponent> getGoggleLines();

    @Override
    default boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        GoggleText.show(tooltip, getGoggleLines());
        return true;
    }
}
