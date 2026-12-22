package io.github.robinthijsen.createfusion.reactor;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.robinthijsen.createfusion.fuel.MachineTanks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Takes the heat of the reactor away: water goes in, and comes out hot. */
public class CoolingPortBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final int CAPACITY = 8000;

    public final MachineTanks tanks = new MachineTanks(CAPACITY, this::onContentChanged,
            List.of(() -> Fluids.WATER), List.of(CFFluids.HOT_WATER::getSource));
    private boolean unsynced;

    public CoolingPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    private void onContentChanged() {
        setChanged();
        unsynced = true;
    }

    /**
     * Called by the controller.
     *
     * @return mB of water that were there to be heated, with room for them afterwards
     */
    public int heat(int amount) {
        int heated = Math.min(amount, Math.min(tanks.input(0).getFluidAmount(), tanks.output(0).getSpace()));
        if (heated > 0) {
            tanks.input(0).drain(heated, FluidAction.EXECUTE);
            tanks.output(0).fill(CFFluids.stack(CFFluids.HOT_WATER, heated), FluidAction.EXECUTE);
        }
        return heated;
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
