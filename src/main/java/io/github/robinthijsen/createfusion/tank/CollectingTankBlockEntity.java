package io.github.robinthijsen.createfusion.tank;

import java.util.List;

import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Tank that machines fill, and pipes empty. */
public abstract class CollectingTankBlockEntity extends SharedTankBlockEntity {
    /** Start of the keys of the texts. */
    private final String name;
    private int collected;

    protected CollectingTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state, String name) {
        super(type, pos, state);
        this.name = name;
    }

    /** Whether there is a machine that fills this block. */
    protected abstract boolean hasMachine();

    @Override
    protected boolean takesFluid() {
        return false;
    }

    /**
     * Called by the machine.
     *
     * @return mB that fit
     */
    public int collect(int amount) {
        int added = shared().add(amount);
        collected += added;
        return added;
    }

    @Override
    protected void tickShared(SharedTank tank) {
        int sum = 0;
        for (SharedTankBlockEntity member : tank.members) {
            CollectingTankBlockEntity collector = (CollectingTankBlockEntity) member;
            sum += collector.collected;
            collector.collected = 0;
        }
        tank.smooth(sum);
    }

    @Override
    protected Status status(SharedTank tank) {
        int machines = (int) tank.members.stream()
                .filter(member -> ((CollectingTankBlockEntity) member).hasMachine())
                .count();
        return new Status(tank.members.size(), machines, tank.stored(), (int) Math.round(tank.flow * 20),
                tank.stored() >= tank.capacity());
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CFLang.translate(name + ".title").forGoggles(tooltip);
        CFLang.translate(name + ".size", status.blocks(), status.machines()).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate(name + ".amount", status.amount(), status.blocks() * CAPACITY).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate(name + ".flow", status.flow()).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (status.venting())
            CFLang.translate(name + ".full").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }
}
