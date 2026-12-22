package io.github.robinthijsen.createfusion.fuel;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import io.github.robinthijsen.createfusion.registry.CFFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Turns heavy water into as much deuterium, at a rate set by its speed. */
public class ElectrolyzerBlockEntity extends KineticBlockEntity {
    /** mB per tick at full speed: 20 mB per second, enough for 4 reactors at nominal power. */
    private static final float MAX_RATE = 1;
    private static final float FULL_SPEED = 256;

    public final MachineTanks tanks = new MachineTanks(this::onTanksChanged,
            List.of(CFFluids.HEAVY_WATER::getSource), List.of(CFFluids.DEUTERIUM::getSource));
    private float progress;
    private boolean unsynced;

    public ElectrolyzerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(10);
    }

    private void onTanksChanged() {
        setChanged();
        unsynced = true;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide || getSpeed() == 0)
            return;
        if (tanks.input(0).isEmpty() || tanks.output(0).getSpace() == 0) {
            progress = 0;
            return;
        }
        progress += MAX_RATE * Math.min(1, Math.abs(getSpeed()) / FULL_SPEED);
        if (progress >= 1) {
            progress -= 1;
            tanks.input(0).drain(1, FluidAction.EXECUTE);
            tanks.output(0).fill(CFFluids.stack(CFFluids.DEUTERIUM, 1), FluidAction.EXECUTE);
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (unsynced && !level.isClientSide) {
            unsynced = false;
            sendData();
        }
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        return containedFluidTooltip(tooltip, isPlayerSneaking, tanks);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Tanks", tanks.write(registries));
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tanks.read(registries, tag, "Tanks");
        super.read(tag, registries, clientPacket);
    }
}
