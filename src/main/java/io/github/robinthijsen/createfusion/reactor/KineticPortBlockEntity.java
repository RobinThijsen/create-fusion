package io.github.robinthijsen.createfusion.reactor;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Machine that only needs to be spun: the controller reads its speed. */
public class KineticPortBlockEntity extends KineticBlockEntity {
    /** Share of the stress that is left to a coil supply when the magnets do not resist the current any more. */
    private static final float SUPERCONDUCTING_STRESS = 1 / 8F;

    /** Ticks without news from the controller before the magnets are considered gone. */
    private static final int TIMEOUT = 40;

    private boolean superconducting;
    private int ticksLeft = TIMEOUT;

    public KineticPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (superconducting && !level.isClientSide && --ticksLeft <= 0)
            setSuperconducting(false);
    }

    /** Has to be called again and again: the controller may be broken at any time. */
    void setSuperconducting(boolean superconducting) {
        ticksLeft = TIMEOUT;
        if (this.superconducting == superconducting)
            return;
        this.superconducting = superconducting;
        if (hasNetwork())
            getOrCreateNetwork().updateStressFor(this, calculateStressApplied());
        notifyUpdate();
    }

    @Override
    public float calculateStressApplied() {
        float stress = super.calculateStressApplied();
        if (superconducting)
            stress *= SUPERCONDUCTING_STRESS;
        lastStressApplied = stress;
        return stress;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putBoolean("Superconducting", superconducting);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        superconducting = tag.getBoolean("Superconducting");
        super.read(tag, registries, clientPacket);
    }
}
