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
 * Takes the heat out of the hot water of the reactor, which goes back to its walls. The heat makes steam in the fluid
 * tank above, for the turbines on top of it. Exchangers side by side work as one.
 */
public class HeatExchangerBlockEntity extends SharedTankBlockEntity {
    /** mB of hot water that an exchanger can cool per tick, and as much as a block of turbine can make use of. */
    public static final int MAX_RATE = 10;
    /** mB of hot water per tick for a block of turbine at nominal power. */
    public static final int NOMINAL_RATE = 8;
    /** Blocks of tank that it takes for each exchanger. */
    public static final int TANK_BLOCKS = 4;
    /** mB of water in each block of tank for it to work. None of it is used up. */
    private static final int WATER = 1000;

    private static final int NO_TANK = 1;
    private static final int NO_WATER = 2;
    private static final int TOO_SMALL = 3;
    private static final int LOST = 4;
    private static final int CLOGGED = 5;

    /** Tank above some of the exchangers, and how many mB per tick it can take the heat of. */
    private record Boiler(FluidTankBlockEntity tank, int exchangers, int rate) {}

    /** Heat for the steam engines of Create, as much as a blaze burner. */
    private int heat = BoilerHeater.NO_HEAT;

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
        exchangers.forEach((above, count) -> boilers.add(new Boiler(above, count,
                hasWater(above) ? MAX_RATE * Math.min(count * TANK_BLOCKS, above.getTotalTankSize()) / TANK_BLOCKS : 0)));
        return boilers;
    }

    private static boolean hasWater(FluidTankBlockEntity tank) {
        // With engines on it, a tank does not hold any fluid: it counts how much water comes in
        return tank.boiler.isActive() ? tank.boiler.waterSupply > 0
                : tank.getFluid(0).is(Fluids.WATER) && tank.getFluid(0).getAmount() >= tank.getTotalTankSize() * WATER;
    }

    /** Turbines right on top of this tank, with the number of their blocks that are. */
    private static Map<FusionTurbineBlockEntity, Integer> turbines(FluidTankBlockEntity tank) {
        Map<FusionTurbineBlockEntity, Integer> turbines = new LinkedHashMap<>();
        for (int x = 0; x < tank.getWidth(); x++) {
            for (int z = 0; z < tank.getWidth(); z++) {
                if (tank.getLevel().getBlockEntity(tank.getBlockPos().offset(x, tank.getHeight(), z)) instanceof FusionTurbineBlockEntity turbine
                        && turbine.getControllerBE() != null)
                    turbines.merge(turbine.getControllerBE(), 1, Integer::sum);
            }
        }
        return turbines;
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
        for (SharedTankBlockEntity member : tank.members)
            ((HeatExchangerBlockEntity) member).setHeat(tank.flow / tank.members.size());

        double demand = demand(boilers);
        if (demand == 0)
            return;
        double share = Math.min(1, tank.flow / demand);
        for (Boiler boiler : boilers) {
            Map<FusionTurbineBlockEntity, Integer> turbines = turbines(boiler.tank);
            int blocks = count(turbines);
            double steam = share * Math.min(boiler.rate, blocks * MAX_RATE);
            turbines.forEach((turbine, count) -> turbine.supply(steam * count / blocks
                    * CFConfig.NOMINAL_POWER.get() / ReactorControllerBlockEntity.HOT_WATER_RATE));
        }
    }

    /** mB per tick whose heat the turbines can use. */
    private static double demand(List<Boiler> boilers) {
        return boilers.stream().mapToInt(boiler -> Math.min(boiler.rate, count(turbines(boiler.tank)) * MAX_RATE)).sum();
    }

    private void setHeat(double flow) {
        int heat = flow >= NOMINAL_RATE / 2.0 ? 2 : flow >= 1 ? 1 : BoilerHeater.NO_HEAT;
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
        else if (boilers.stream().anyMatch(boiler -> boiler.rate == 0))
            note = NO_WATER;
        else if (boilers.stream().anyMatch(boiler -> boiler.rate < boiler.exchangers * MAX_RATE))
            note = TOO_SMALL;
        else if (tank.output() >= tank.capacity())
            note = CLOGGED;
        else if (tank.flow > demand(boilers) + 0.5 && boilers.stream().noneMatch(boiler -> boiler.tank.boiler.isActive()))
            note = LOST;
        return new Status(tank.members.size(), boilers.stream().mapToInt(boiler -> count(turbines(boiler.tank))).sum(),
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
