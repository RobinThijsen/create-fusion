package io.github.robinthijsen.createfusion.cold;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import io.github.robinthijsen.createfusion.fuel.MachineTanks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;

/** Compresses helium until it is liquid, and drops it into the cryostat below. */
public class HeliumLiquefierBlockEntity extends KineticBlockEntity {
    /** mB per tick at full speed: twice what the magnets of the smallest reactor use. */
    private static final float MAX_RATE = 4;
    private static final float FULL_SPEED = 256;

    public final MachineTanks tanks = new MachineTanks(this::onTanksChanged, List.of(CFFluids.HELIUM::getSource), List.of());
    private float progress;
    private boolean unsynced;

    public HeliumLiquefierBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(10);
    }

    private void onTanksChanged() {
        setChanged();
        unsynced = true;
    }

    private boolean hasCryostat() {
        return level.getBlockEntity(worldPosition.below()) instanceof CryostatBlockEntity;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide || getSpeed() == 0)
            return;
        if (tanks.input(0).isEmpty() || !(level.getBlockEntity(worldPosition.below()) instanceof CryostatBlockEntity cryostat)) {
            progress = 0;
            return;
        }
        progress += MAX_RATE * Math.min(1, Math.abs(getSpeed()) / FULL_SPEED);
        int amount = (int) progress;
        progress -= amount;
        int stored = cryostat.collect(Math.min(amount, tanks.input(0).getFluidAmount()));
        if (stored > 0)
            tanks.input(0).drain(stored, FluidAction.EXECUTE);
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
        containedFluidTooltip(tooltip, isPlayerSneaking, tanks);
        if (!hasCryostat())
            CFLang.translate("liquefier.no_cryostat").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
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
