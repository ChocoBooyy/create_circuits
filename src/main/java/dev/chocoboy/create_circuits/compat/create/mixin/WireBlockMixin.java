package dev.chocoboy.create_circuits.compat.create.mixin;

import dev.chocoboy.create_circuits.compat.create.tools.RemovableCircuit;
import dev.chocoboy.create_circuits.content.blocks.wire.AbstractWireBlock;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(AbstractWireBlock.class)
public abstract class WireBlockMixin implements RemovableCircuit {
}
