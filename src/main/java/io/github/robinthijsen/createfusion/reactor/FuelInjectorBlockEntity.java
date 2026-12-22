package io.github.robinthijsen.createfusion.reactor;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import io.github.robinthijsen.createfusion.fuel.MachineTanks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Turns equal parts of deuterium and tritium into plasma density, at a rate set by its speed. */
public class FuelInjectorBlockEntity extends KineticBlockEntity {
    /** Density made from 1 mB of each fuel. */
    private static final double DENSITY_PER_MB = 0.01;
    /** Density injected per second at full speed. */
    private static final double MAX_RATE = 0.1;

    public final MachineTanks tanks = new MachineTanks(this::onTanksChanged,
            List.of(CFFluids.DEUTERIUM::getSource, CFFluids.TRITIUM::getSource), List.of());

    /** Fuel already taken from the tanks, as density. */
    private double pendingFuel;
    private boolean unsynced;

    public FuelInjectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(10);
    }

    private void onTanksChanged() {
        setChanged();
        unsynced = true;
    }

    /** Uses fuel for {@code dt} seconds at the current speed and returns the density it makes. */
    double inject(double dt) {
        double wanted = MAX_RATE * Math.min(1, Math.abs(getSpeed()) / ReactorControllerBlockEntity.FULL_SPEED) * dt;
        while (pendingFuel < wanted && !tanks.input(0).isEmpty() && !tanks.input(1).isEmpty()) {
            tanks.input(0).drain(1, FluidAction.EXECUTE);
            tanks.input(1).drain(1, FluidAction.EXECUTE);
            pendingFuel += DENSITY_PER_MB;
        }
        double injected = Math.min(wanted, pendingFuel);
        pendingFuel -= injected;
        return injected;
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
        tag.putDouble("PendingFuel", pendingFuel);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tanks.read(registries, tag, "Tanks");
        pendingFuel = tag.getDouble("PendingFuel");
        super.read(tag, registries, clientPacket);
    }
}
