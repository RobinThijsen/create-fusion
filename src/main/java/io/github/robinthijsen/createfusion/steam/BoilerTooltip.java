package io.github.robinthijsen.createfusion.steam;

import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.stress.BlockStressValues;
import com.simibubi.create.content.fluids.tank.BoilerData;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.utility.CreateLang;

import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/** What the goggles show on a boiler that has turbines. */
public class BoilerTooltip {
    /** SU of a steam engine, whose capacity is given for its slowest speed. */
    private static final int ENGINE_SPEED = 16;

    /**
     * @param levels adds the size, water and heat, followed by the power of the engines if there are any
     */
    public static boolean add(FluidTankBlockEntity tank, List<Component> tooltip, BooleanSupplier levels) {
        Map<FusionTurbineBlockEntity, Integer> turbines = FusionTurbineBlockEntity.turbinesOn(tank);
        BoilerData boiler = tank.boiler;
        if (turbines.isEmpty() || !boiler.isActive())
            return levels.getAsBoolean();

        // For the turbines not to be shown as engines
        int attached = boiler.attachedEngines;
        int whistles = boiler.attachedWhistles;
        boiler.attachedEngines = 0;
        boiler.attachedWhistles = 1;
        try {
            levels.getAsBoolean();
        } finally {
            boiler.attachedEngines = attached;
            boiler.attachedWhistles = whistles;
        }

        tooltip.add(CommonComponents.EMPTY);
        int size = tank.getTotalTankSize();
        if (boiler.getMaxHeatLevelForWaterSupply() == 0) {
            CFLang.translate("boiler.no_water").style(ChatFormatting.GOLD).forGoggles(tooltip);
            return true;
        }
        int blocks = turbines.values().stream().mapToInt(Integer::intValue).sum();
        int engines = Math.max(0, attached - FusionTurbineBlock.LEVELS * blocks);
        double power = turbines.keySet().stream().mapToInt(FusionTurbineBlockEntity::getPower).sum()
                + engines * boiler.getEngineEfficiency(size) * ENGINE_SPEED * BlockStressValues.getCapacity(AllBlocks.STEAM_ENGINE.get());
        CreateLang.translate("tooltip.capacityProvided").style(ChatFormatting.GRAY).forGoggles(tooltip);
        CreateLang.number(power).translate("generic.unit.stress").style(ChatFormatting.AQUA).space()
                .add(CFLang.translate(engines == 0 ? "boiler.via_turbines" : "boiler.via_both", blocks, engines).style(ChatFormatting.DARK_GRAY))
                .forGoggles(tooltip, 1);
        return true;
    }
}
