package io.github.robinthijsen.createfusion.mixin;

import java.util.List;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import io.github.robinthijsen.createfusion.steam.BoilerTooltip;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Goggles on a boiler: the levels are the ones of Create, but not the power. */
@Mixin(value = FluidTankBlockEntity.class, remap = false)
public class FluidTankBlockEntityMixin {
    @WrapOperation(method = "addToGoggleTooltip", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/fluids/tank/BoilerData;addToGoggleTooltip(Ljava/util/List;ZI)Z"))
    private boolean createfusion$showTurbines(BoilerData boiler, List<Component> tooltip, boolean isPlayerSneaking,
                                              int boilerSize, Operation<Boolean> original) {
        FluidTankBlockEntity controller = ((FluidTankBlockEntity) (Object) this).getControllerBE();
        return BoilerTooltip.add(controller, tooltip, () -> original.call(boiler, tooltip, isPlayerSneaking, boilerSize));
    }
}
