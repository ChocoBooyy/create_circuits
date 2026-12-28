package dev.chocoboy.create_circuits.compat.create.mixin;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import dev.chocoboy.create_circuits.compat.create.MachineWatcher;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = KineticBlockEntity.class, remap = false)
public abstract class KineticBlockEntityMixin {

    @Inject(
        method = {"setSpeed", "removeSource", "validateKinetics", "clearKineticInformation"},
        at = @At(
            value = "FIELD",
            target = "Lcom/simibubi/create/content/kinetics/base/KineticBlockEntity;speed:F",
            opcode = Opcodes.PUTFIELD,
            shift = At.Shift.AFTER))
    private void create_circuits$onSpeedSet(CallbackInfo ci) {
        create_circuits$reportChange();
    }

    @Inject(method = {"updateFromNetwork", "initialize"}, at = @At("TAIL"))
    private void create_circuits$onNetworkUpdate(CallbackInfo ci) {
        create_circuits$reportChange();
    }

    private void create_circuits$reportChange() {
        BlockEntity self = (BlockEntity) (Object) this;
        MachineWatcher.onMachineChanged(self.getLevel(), self.getBlockPos());
    }
}
