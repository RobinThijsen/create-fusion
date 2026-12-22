package io.github.robinthijsen.createfusion.steam;

import java.util.List;

import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Turns the steam that leaves the turbine below back into water, for the reactor. */
public class SteamCollectorBlockEntity extends SharedTankBlockEntity {
    private int collected;

    public SteamCollectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    FluidStack fluid(int amount) {
        return new FluidStack(Fluids.WATER, amount);
    }

    @Override
    boolean takesFluid() {
        return false;
    }

    /** Called by the turbine. What does not fit is lost. */
    void collect(int steam) {
        collected += shared().add(steam);
    }

    @Override
    void tickShared(SharedTank tank) {
        int sum = 0;
        for (SharedTankBlockEntity member : tank.members) {
            SteamCollectorBlockEntity collector = (SteamCollectorBlockEntity) member;
            sum += collector.collected;
            collector.collected = 0;
        }
        tank.smooth(sum);
    }

    @Override
    Status status(SharedTank tank) {
        int turbines = (int) tank.members.stream()
                .filter(member -> level.getBlockEntity(member.getBlockPos().below()) instanceof FusionTurbineBlockEntity)
                .count();
        return new Status(tank.members.size(), turbines, tank.stored(), (int) Math.round(tank.flow * 20),
                tank.stored() >= tank.capacity());
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CFLang.translate("collector.title").forGoggles(tooltip);
        CFLang.translate("collector.size", status.blocks(), status.turbines()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate("collector.water", status.amount(), status.blocks() * CAPACITY).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate("collector.flow", status.flow()).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (status.venting())
            CFLang.translate("collector.full").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
