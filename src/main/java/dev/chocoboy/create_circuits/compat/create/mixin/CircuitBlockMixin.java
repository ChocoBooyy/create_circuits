package dev.chocoboy.create_circuits.compat.create.mixin;

import dev.chocoboy.create_circuits.compat.create.tools.WrenchableCircuit;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractFlipFlopBlock;
import dev.chocoboy.create_circuits.content.blocks.base.AbstractSignalBlock;
import org.spongepowered.asm.mixin.Mixin;

/** Create is optional, so the blocks can't implement this themselves. */
@Mixin({AbstractSignalBlock.class, AbstractFlipFlopBlock.class})
public abstract class CircuitBlockMixin implements WrenchableCircuit {
}
