package dev.chocoboy.create_circuits.compat.create.mixin;

import dev.chocoboy.create_circuits.compat.create.tools.CircuitGoggleInformation;
import dev.chocoboy.create_circuits.content.blocks.base.SyncedBlockEntity;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(SyncedBlockEntity.class)
public abstract class SyncedBlockEntityMixin implements CircuitGoggleInformation {
}
