package io.github.robinthijsen.createfusion.steam;

import java.util.List;

import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.KineticScrollValueBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import io.github.robinthijsen.createfusion.registry.CFLang;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Generator whose stress capacity is set by the boiler below. The player picks the speed: the total capacity stays
 * the same, whatever the speed.
 */
public class FusionTurbineBlockEntity extends GeneratingKineticBlockEntity {
    private static final int DEFAULT_SPEED = 64;
    private static final int MAX_SPEED = 256;
    /** Power is rounded to this many SU, and small changes ignored, so that the network is not updated for nothing. */
    private static final int POWER_STEP = 1024;
    private static final int UPDATE_INTERVAL = 20;
    /** Ticks without news from the boiler before the turbine stops. */
    private static final int TIMEOUT = 40;

    private ScrollValueBehaviour targetSpeed;
    private int power;
    private int ticksSinceUpdate;
    private int ticksSincePowered;

    public FusionTurbineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        targetSpeed = new KineticScrollValueBehaviour(CFLang.translate("turbine.speed").component(), this,
                new SpeedBox());
        targetSpeed.between(-MAX_SPEED, MAX_SPEED);
        targetSpeed.value = DEFAULT_SPEED;
        targetSpeed.withCallback(this::onSpeedChanged);
        behaviours.add(targetSpeed);
    }

    @Override
    public void initialize() {
        super.initialize();
        if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed())
            updateGeneratedRotation();
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide)
            return;
        ticksSinceUpdate++;
        if (power != 0 && ++ticksSincePowered > TIMEOUT)
            applyPower(0);
    }

    /** Called every tick by the boiler, with the SU this turbine can provide and the mB of water in its steam. */
    void supply(double su, int steam) {
        ticksSincePowered = 0;
        if (collector() instanceof SteamCollectorBlockEntity collector)
            collector.collect(steam);
        int rounded = (int) (su / POWER_STEP) * POWER_STEP;
        if ((Math.abs(rounded - power) > power / 50 || rounded == 0 && power != 0) && ticksSinceUpdate >= UPDATE_INTERVAL)
            applyPower(rounded);
    }

    /** Turbines of the same boiler are set together: they usually share their shafts. */
    private void onSpeedChanged(int speed) {
        updateGeneratedRotation();
        if (level != null && !level.isClientSide
                && level.getBlockEntity(worldPosition.below()) instanceof SteamBoilerBlockEntity boiler)
            SteamBoilerBlockEntity.turbines(boiler.shared()).forEach(turbine -> turbine.targetSpeed.setValue(speed));
    }

    private @Nullable BlockEntity collector() {
        return level.getBlockEntity(worldPosition.above());
    }

    /** Whether steam comes out at the top, for lack of a collector. */
    boolean isVenting() {
        return power != 0 && !(collector() instanceof SteamCollectorBlockEntity);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        // Create crashes when this returns true without adding anything
        if (!super.addToGoggleTooltip(tooltip, isPlayerSneaking))
            CFLang.translate("turbine.idle").style(ChatFormatting.GRAY).forGoggles(tooltip);
        if (isVenting())
            CFLang.translate("turbine.venting").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }

    private void applyPower(int su) {
        power = su;
        ticksSinceUpdate = 0;
        updateGeneratedRotation();
        setChanged();
    }

    public int getPower() {
        return power;
    }

    @Override
    public float getGeneratedSpeed() {
        if (power == 0 || !(getBlockState().getBlock() instanceof FusionTurbineBlock))
            return 0;
        return targetSpeed.getValue();
    }

    @Override
    public float calculateAddedStressCapacity() {
        int speed = Math.abs(targetSpeed.getValue());
        lastCapacityProvided = speed == 0 ? 0 : (float) power / speed;
        return lastCapacityProvided;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Power", power);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        power = tag.getInt("Power");
        super.read(tag, registries, clientPacket);
    }

    /** Speed setting above the openings: collectors go on the top. */
    private static class SpeedBox extends ValueBoxTransform.Sided {
        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 14.25, 16);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction direction) {
            return direction.getAxis().isHorizontal()
                    && direction.getAxis() != state.getValue(FusionTurbineBlock.HORIZONTAL_AXIS);
        }
    }
}
