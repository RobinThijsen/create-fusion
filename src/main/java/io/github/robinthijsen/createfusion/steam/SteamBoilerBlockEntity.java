package io.github.robinthijsen.createfusion.steam;

import java.util.ArrayList;
import java.util.List;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFLang;
import io.github.robinthijsen.createfusion.tank.SharedTank;
import io.github.robinthijsen.createfusion.tank.SharedTankBlockEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/** Lets the hot water of the reactor turn into steam, for the turbines on top. */
public class SteamBoilerBlockEntity extends SharedTankBlockEntity {
    /** mB of hot water that a boiler can use per tick, and as much as a turbine can make use of. */
    public static final int MAX_RATE = 10;
    /** mB of hot water per tick of a turbine at nominal power. */
    public static final int NOMINAL_RATE = 8;

    public SteamBoilerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected FluidStack fluid(int amount) {
        return CFFluids.stack(CFFluids.HOT_WATER, amount);
    }

    @Override
    protected boolean takesFluid() {
        return true;
    }

    /** Turbines on top of any boiler of this tank. */
    static List<FusionTurbineBlockEntity> turbines(SharedTank tank) {
        List<FusionTurbineBlockEntity> turbines = new ArrayList<>();
        for (SharedTankBlockEntity boiler : tank.members) {
            if (boiler.getLevel().getBlockEntity(boiler.getBlockPos().above()) instanceof FusionTurbineBlockEntity turbine)
                turbines.add(turbine);
        }
        return turbines;
    }

    @Override
    protected void tickShared(SharedTank tank) {
        int boiled = -tank.add(-tank.members.size() * MAX_RATE);
        tank.smooth(boiled);
        List<FusionTurbineBlockEntity> turbines = turbines(tank);
        if (turbines.isEmpty())
            return;
        double power = Math.min(MAX_RATE, tank.flow / turbines.size())
                * CFConfig.NOMINAL_POWER.get() / ReactorControllerBlockEntity.HOT_WATER_RATE;
        // What is really boiled, not the smoothed flow: no water may appear out of nowhere
        int used = Math.min(boiled, turbines.size() * MAX_RATE);
        int offset = (int) (level.getGameTime() % turbines.size());
        for (int i = 0; i < turbines.size(); i++) {
            int steam = used / turbines.size() + ((i + offset) % turbines.size() < used % turbines.size() ? 1 : 0);
            turbines.get(i).supply(power, steam);
        }
    }

    @Override
    protected Status status(SharedTank tank) {
        int turbines = turbines(tank).size();
        return new Status(tank.members.size(), turbines, tank.stored(), (int) Math.round(tank.flow * 20),
                tank.flow > turbines * MAX_RATE + 0.5);
    }

    public boolean isVenting() {
        return status.venting();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CFLang.translate("boiler.title").forGoggles(tooltip);
        CFLang.translate("boiler.size", status.blocks(), status.machines()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate("boiler.hot", status.amount(), status.blocks() * CAPACITY)
                .style(status.amount() == 0 && status.flow() == 0 ? ChatFormatting.RED : ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate("boiler.flow", status.flow(), status.blocks() * MAX_RATE * 20)
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (status.venting())
            CFLang.translate("boiler.venting").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
