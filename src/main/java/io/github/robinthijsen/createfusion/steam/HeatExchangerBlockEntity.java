package io.github.robinthijsen.createfusion.steam;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFLang;
import io.github.robinthijsen.createfusion.tank.SharedTank;
import io.github.robinthijsen.createfusion.tank.SharedTankBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Takes the heat out of the hot water of the reactor, which goes back to its walls. The heat makes steam in the boiler
 * above, for the turbines on top of it. How much depends on the size of the boiler and on the water that it gets. Exchangers side by side work as one.
 */
public class HeatExchangerBlockEntity extends SharedTankBlockEntity {
    /** mB of hot water that an exchanger can cool per tick, and as much as a block of turbine can make use of. */
    public static final int MAX_RATE = 10;
    /** mB of hot water per tick for a block of turbine at nominal power. */
    public static final int NOMINAL_RATE = 8;
    /** Levels of heat that an exchanger gives to a boiler, as much as a superheated blaze burner. */
    public static final int LEVELS = 2;
    /** Blocks of tank that it takes for each exchanger: 4 for each level, as for steam engines. */
    public static final int TANK_BLOCKS = 4 * LEVELS;

    private static final int NO_TANK = 1;
    private static final int NO_WATER = 2;
    private static final int TOO_SMALL = 3;
    private static final int LOST = 4;
    private static final int CLOGGED = 5;
    private static final int NO_TURBINE = 6;

    /** Tank above some of the exchangers, and how many mB per tick it can take the heat of. */
    private record Boiler(FluidTankBlockEntity tank, int exchangers, int rate) {}

    /** Levels for the boiler above. Not known at first, for the boiler to be told whatever it is. */
    private int heat = BoilerHeater.NO_HEAT - 1;

    public HeatExchangerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected FluidStack inputFluid(int amount) {
        return CFFluids.stack(CFFluids.HOT_WATER, amount);
    }

    @Override
    protected FluidStack outputFluid(int amount) {
        return new FluidStack(Fluids.WATER, amount);
    }

    /** What the boilers of Create ask to the blocks below them. */
    public static float getHeat(Level level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof HeatExchangerBlockEntity exchanger ? exchanger.heat : BoilerHeater.NO_HEAT;
    }

    private static List<Boiler> boilers(SharedTank tank) {
        Map<FluidTankBlockEntity, Integer> exchangers = new LinkedHashMap<>();
        for (SharedTankBlockEntity member : tank.members) {
            if (member.getLevel().getBlockEntity(member.getBlockPos().above()) instanceof FluidTankBlockEntity above
                    && above.getControllerBE() != null)
                exchangers.merge(above.getControllerBE(), 1, Integer::sum);
        }
        List<Boiler> boilers = new ArrayList<>();
        exchangers.forEach((above, count) -> {
            int levels = above.boiler.isActive() ? Math.min(sizeLevel(above), above.boiler.getMaxHeatLevelForWaterSupply()) : 0;
            boilers.add(new Boiler(above, count, Math.min(count * MAX_RATE, levels * MAX_RATE / LEVELS)));
        });
        return boilers;
    }

    private static int sizeLevel(FluidTankBlockEntity tank) {
        return tank.boiler.getMaxHeatLevelForBoilerSize(tank.getTotalTankSize());
    }

    private static int count(Map<FusionTurbineBlockEntity, Integer> turbines) {
        return turbines.values().stream().mapToInt(Integer::intValue).sum();
    }

    @Override
    protected void tickShared(SharedTank tank) {
        List<Boiler> boilers = boilers(tank);
        int rate = boilers.stream().mapToInt(Boiler::rate).sum();
        int cooled = Math.max(0, Math.min(Math.min(rate, tank.input()), tank.capacity() - tank.output()));
        tank.addInput(-cooled);
        tank.addOutput(cooled);
        tank.smooth(cooled);
        updateHeat(tank);

        double demand = demand(boilers);
        if (demand == 0)
            return;
        double share = Math.min(1, tank.flow / demand);
        for (Boiler boiler : boilers) {
            Map<FusionTurbineBlockEntity, Integer> turbines = FusionTurbineBlockEntity.turbinesOn(boiler.tank);
            // Steam engines on the same boiler get their part, as much as they would from blaze burners
            double steam = share * demand(boiler) * FusionTurbineBlock.LEVELS / Math.max(1, attached(boiler, turbines));
            turbines.forEach((turbine, count) -> turbine.supply(steam * count
                    * CFConfig.NOMINAL_POWER.get() / ReactorControllerBlockEntity.HOT_WATER_RATE));
        }
    }

    /** Steam engines, and turbines as Create counts them. */
    private static int attached(Boiler boiler, Map<FusionTurbineBlockEntity, Integer> turbines) {
        return Math.max(boiler.tank.boiler.attachedEngines, FusionTurbineBlock.LEVELS * count(turbines));
    }

    /** mB per tick whose heat can be used by what is on the boiler. */
    private static int demand(Boiler boiler) {
        return Math.min(boiler.rate, attached(boiler, FusionTurbineBlockEntity.turbinesOn(boiler.tank)) * MAX_RATE / LEVELS);
    }

    private static double demand(List<Boiler> boilers) {
        return boilers.stream().mapToInt(HeatExchangerBlockEntity::demand).sum();
    }

    /** Shares the levels of heat between the exchangers. Create only takes whole ones. */
    private static void updateHeat(SharedTank tank) {
        int size = tank.members.size();
        // When hot water piles up, heat is not what is lacking
        boolean plenty = tank.input() > tank.capacity() / 2 && tank.output() < tank.capacity();
        double wanted = plenty ? size * LEVELS : Math.min(size * LEVELS, tank.flow * LEVELS / NOMINAL_RATE);
        int current = tank.members.stream().mapToInt(member -> Math.max(0, ((HeatExchangerBlockEntity) member).heat)).sum();
        // Not to go back and forth between two levels
        int levels = Math.abs(wanted - current) > 0.75 || wanted == 0 ? (int) Math.round(wanted) : current;
        for (int i = 0; i < size; i++)
            ((HeatExchangerBlockEntity) tank.members.get(i)).setHeat(levels * (i + 1) / size - levels * i / size);
    }

    private void setHeat(int levels) {
        int heat = levels == 0 ? BoilerHeater.NO_HEAT : levels;
        if (heat == this.heat)
            return;
        this.heat = heat;
        if (level.getBlockEntity(worldPosition.above()) instanceof FluidTankBlockEntity above)
            above.updateBoilerTemperature();
    }

    @Override
    protected Status status(SharedTank tank) {
        List<Boiler> boilers = boilers(tank);
        int under = boilers.stream().mapToInt(Boiler::exchangers).sum();
        int note = 0;
        if (under < tank.members.size())
            note = NO_TANK;
        else if (boilers.stream().anyMatch(boiler -> !boiler.tank.boiler.isActive()))
            note = NO_TURBINE;
        else if (boilers.stream().anyMatch(boiler -> sizeLevel(boiler.tank) < boiler.exchangers * LEVELS))
            note = TOO_SMALL;
        else if (boilers.stream().anyMatch(boiler -> boiler.rate < boiler.exchangers * MAX_RATE))
            note = NO_WATER;
        else if (tank.output() >= tank.capacity())
            note = CLOGGED;
        else if (tank.flow > demand(boilers) + 0.5)
            note = LOST;
        return new Status(tank.members.size(), boilers.stream().mapToInt(boiler -> count(FusionTurbineBlockEntity.turbinesOn(boiler.tank))).sum(),
                tank.input(), tank.output(), (int) Math.round(tank.flow * 20), note);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        int capacity = status.blocks() * CAPACITY;
        CFLang.translate("exchanger.title").forGoggles(tooltip);
        CFLang.translate("exchanger.size", status.blocks(), status.machines()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate("exchanger.hot", status.input(), capacity)
                .style(status.input() == 0 && status.flow() == 0 ? ChatFormatting.RED : ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate("exchanger.water", status.output(), capacity).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate("exchanger.flow", status.flow(), status.blocks() * MAX_RATE * 20)
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        String note = switch (status.note()) {
            case NO_TANK -> "no_tank";
            case NO_TURBINE -> "no_turbine";
            case NO_WATER -> "no_water";
            case TOO_SMALL -> "too_small";
            case LOST -> "lost";
            case CLOGGED -> "clogged";
            default -> null;
        };
        if (note != null)
            CFLang.translate("exchanger." + note).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
