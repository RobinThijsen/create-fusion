package io.github.robinthijsen.createfusion.mixin;

import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import io.github.robinthijsen.createfusion.steam.FusionTurbineBlock;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Turbines turn the tank below them into a boiler, just like steam engines. */
@Mixin(value = BoilerData.class, remap = false)
public class BoilerDataMixin {
    @Shadow
    public int attachedEngines;

    /** Right after the engines are counted, and before the result is compared to the previous one. */
    @Inject(method = "evaluate", at = @At(value = "FIELD", opcode = Opcodes.PUTFIELD,
            target = "Lcom/simibubi/create/content/fluids/tank/BoilerData;needsHeatLevelUpdate:Z"))
    private void createfusion$countTurbines(FluidTankBlockEntity controller, CallbackInfoReturnable<Boolean> info) {
        attachedEngines += FusionTurbineBlock.LEVELS * FusionTurbineBlock.countOn(controller);
    }
}
