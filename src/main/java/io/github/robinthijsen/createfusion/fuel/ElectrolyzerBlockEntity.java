package io.github.robinthijsen.createfusion.fuel;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;

import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Turns the heavy water of the basin below into as much deuterium, at a rate set by its speed. Its electrodes hang from a
 * winch, which lowers them as long as there is something to do.
 */
public class ElectrolyzerBlockEntity extends KineticBlockEntity {
    /** mB per tick at full speed: 20 mB per second, enough for 4 reactors at nominal power. */
    private static final float MAX_RATE = 1;
    private static final float FULL_SPEED = 256;
    /** mB at once. */
    private static final int BATCH = 10;
    /** RPM times ticks to lower the electrodes, and the least time that it takes. */
    private static final float WINCH_WORK = 64 * 20;
    private static final float WINCH_TICKS = 10;
    /** The electrodes stay down for a while, in case more heavy water comes. */
    private static final int PATIENCE = 40;

    private float progress;
    private int idleTicks;
    private boolean working;
    /** From 0, up, to 1, in the basin. */
    private float depth;
    private float lastDepth;
    private boolean known;

    public ElectrolyzerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    private BasinBlockEntity getBasin() {
        return level.getBlockEntity(worldPosition.below(2)) instanceof BasinBlockEntity basin ? basin : null;
    }

    /** mB that can be split now, or 0. */
    private static int available(BasinBlockEntity basin) {
        if (basin == null || !basin.canContinueProcessing())
            return 0;
        int amount = basin.inputTank.getCapability()
                .drain(CFFluids.stack(CFFluids.HEAVY_WATER, BATCH), IFluidHandler.FluidAction.SIMULATE).getAmount();
        return amount > 0 && basin.acceptOutputs(List.of(), List.of(CFFluids.stack(CFFluids.DEUTERIUM, amount)), true) ? amount : 0;
    }

    @Override
    public void tick() {
        super.tick();
        lastDepth = depth;
        if (getSpeed() == 0)
            return;
        if (!level.isClientSide || isVirtual())
            work();
        float step = Math.min(Math.abs(getSpeed()) / WINCH_WORK, 1 / WINCH_TICKS);
        depth = Mth.clamp(depth + (working ? step : -step), 0, 1);
        if (level.isClientSide && working && depth == 1)
            spawnBubbles();
    }

    private void work() {
        BasinBlockEntity basin = getBasin();
        int amount = available(basin);
        idleTicks = amount > 0 ? 0 : idleTicks + 1;
        boolean needed = amount > 0 || working && basin != null && idleTicks < PATIENCE;
        if (needed != working) {
            working = needed;
            sendData();
        }
        if (amount == 0 || depth < 1) {
            progress = 0;
            return;
        }
        progress += MAX_RATE * Math.min(1, Math.abs(getSpeed()) / FULL_SPEED);
        if (progress < amount)
            return;
        progress -= amount;
        IFluidHandler input = basin.inputTank.getCapability();
        FluidStack drained = input.drain(CFFluids.stack(CFFluids.HEAVY_WATER, amount), IFluidHandler.FluidAction.EXECUTE);
        basin.acceptOutputs(List.of(), List.of(CFFluids.stack(CFFluids.DEUTERIUM, drained.getAmount())), false);
        basin.notifyChangeOfContents();
    }

    private void spawnBubbles() {
        RandomSource random = level.random;
        if (random.nextInt(3) != 0)
            return;
        BlockPos basin = worldPosition.below(2);
        double x = basin.getX() + 0.25 + random.nextDouble() / 2;
        double z = basin.getZ() + 0.25 + random.nextDouble() / 2;
        level.addParticle(ParticleTypes.BUBBLE_POP, x, basin.getY() + 0.8, z, 0, 0.03, 0);
        if (random.nextInt(8) == 0)
            level.playLocalSound(basin, SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, SoundSource.BLOCKS, 0.3F, 0.9F + random.nextFloat() / 5, false);
    }

    /** From 0, up, to 1, in the basin. */
    public float getDepth(float partialTicks) {
        return Mth.lerp(partialTicks, lastDepth, depth);
    }

    public boolean isWorking() {
        return working;
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return new AABB(worldPosition).expandTowards(0, -2, 0);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        if (getBasin() == null)
            CFLang.translate("electrolyzer.no_basin").style(ChatFormatting.GOLD).forGoggles(tooltip);
        else if (!working)
            CFLang.translate("electrolyzer.waiting").style(ChatFormatting.GRAY).forGoggles(tooltip);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putBoolean("Working", working);
        tag.putFloat("Depth", depth);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        working = tag.getBoolean("Working");
        // Then it moves on its own
        if (!clientPacket || !known)
            depth = lastDepth = tag.getFloat("Depth");
        known = true;
        super.read(tag, registries, clientPacket);
    }
}
