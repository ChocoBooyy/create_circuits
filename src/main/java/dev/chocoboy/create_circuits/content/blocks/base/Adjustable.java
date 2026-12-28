package dev.chocoboy.create_circuits.content.blocks.base;

import net.minecraft.network.chat.Component;

public interface Adjustable {

    void step(int direction);

    Component describeSetting();
}
