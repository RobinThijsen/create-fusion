package io.github.robinthijsen.createfusion.steam;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.content.kinetics.motor.KineticScrollValueBehaviour;
import com.simibubi.create.content.kinetics.steamEngine.SteamJetParticleData;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;

import io.github.robinthijsen.createfusion.registry.CFLang;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.math.VecHelper;
import net.createmod.catnip.nbt.NBTHelper;
import net.createmod.catnip.platform.CatnipServices;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Block of a turbine. One of them, the controller, gets the power of the steam. Another one, or the same, is under the
 * shaft and gives it. The player picks the speed: the total capacity stays the same, whatever the speed.
 */
public class FusionTurbineBlockEntity extends GeneratingKineticBlockEntity implements IMultiBlockEntityContainer {
    private static final int DEFAULT_SPEED = 64;
    private static final int MAX_SPEED = 256;
    private static final int MAX_WIDTH = 3;
    /** Power is rounded to this many SU, and small changes ignored, so that the network is not updated for nothing. */
    private static final int POWER_STEP = 1024;
    private static final int UPDATE_INTERVAL = 20;
    /** Ticks without steam before the turbine stops. */
    private static final int TIMEOUT = 40;

    /** From the top of the boiler to its water. */
    public static final float WATER_DEPTH = 0.4F;

    private ScrollValueBehaviour targetSpeed;

    private @Nullable BlockPos controller;
    private BlockPos lastKnownPos;
    private boolean updateConnectivity;
    private int width = 1;
    private boolean updateShape = true;

    // Controller only
    private double received;
    private int power;
    private int ticksSinceUpdate;
    private int ticksSinceSteam;

    /** Of the water seen in the boiler, from 0 to 1. On the client, for the controller only. */
    private final LerpedFloat waterLevel = LerpedFloat.linear();

    /** SU given to the shaft above. */
    private int generated;

    public FusionTurbineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        super.addBehaviours(behaviours);
        targetSpeed = new KineticScrollValueBehaviour(CFLang.translate("turbine.speed").component(), this,
                new SpeedBox());
        targetSpeed.between(-MAX_SPEED, MAX_SPEED);
        targetSpeed.value = DEFAULT_SPEED;
        targetSpeed.withCallback(this::onSpeedSet);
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
        if (level.isClientSide) {
            if (isController())
                CatnipServices.PLATFORM.executeOnClientOnly(() -> this::showBoiler);
            return;
        }
        if (lastKnownPos == null) {
            lastKnownPos = worldPosition;
        } else if (!lastKnownPos.equals(worldPosition)) {
            // Moved by a contraption or a schematic
            removeController(true);
            lastKnownPos = worldPosition;
            return;
        }
        if (updateConnectivity)
            updateConnectivity();
        if (!isController())
            return;
        if (updateShape)
            updateShape();
        useSteam();
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        updateShape = true;
    }

    /** The water of the boiler goes up as soon as a pump brings some. */
    private void showBoiler() {
        FluidTankBlockEntity tank = tankBelow();
        boolean water = tank != null && tank.boiler.waterSupply > 0;
        waterLevel.chase(water ? 1 : 0, 0.02, LerpedFloat.Chaser.LINEAR);
        waterLevel.tickChaser();
        if (power > 0)
            blowSteam();
    }

    private @Nullable FluidTankBlockEntity tankBelow() {
        return level.getBlockEntity(worldPosition.below()) instanceof FluidTankBlockEntity tank ? tank.getControllerBE() : null;
    }

    public static boolean isBoiling(FluidTankBlockEntity tank) {
        return tank.boiler.activeHeat > 0 || tank.boiler.passiveHeat;
    }

    public float getWaterLevel(float partialTicks) {
        return waterLevel.getValue(partialTicks);
    }

    /** Some of the steam gets out through the open roof, and between the blades. */
    private void blowSteam() {
        if (level.random.nextInt(16) >= width * width)
            return;
        double x = worldPosition.getX() + 0.2 + level.random.nextDouble() * (width - 0.4);
        double z = worldPosition.getZ() + 0.2 + level.random.nextDouble() * (width - 0.4);
        level.addParticle(new SteamJetParticleData(1), x, worldPosition.getY() - WATER_DEPTH, z, 0, 0.3, 0);
        FluidTankBlockEntity tank = tankBelow();
        if (tank != null)
            tank.boiler.queueSoundOnSide(worldPosition, Direction.UP);
    }

    /** Turbines right on top of this tank, with the number of their blocks that are. */
    public static Map<FusionTurbineBlockEntity, Integer> turbinesOn(FluidTankBlockEntity tank) {
        Map<FusionTurbineBlockEntity, Integer> turbines = new LinkedHashMap<>();
        for (int x = 0; x < tank.getWidth(); x++) {
            for (int z = 0; z < tank.getWidth(); z++) {
                if (tank.getLevel().getBlockEntity(tank.getBlockPos().offset(x, tank.getHeight(), z)) instanceof FusionTurbineBlockEntity turbine
                        && turbine.getControllerBE() != null)
                    turbines.merge(turbine.getControllerBE(), 1, Integer::sum);
            }
        }
        return turbines;
    }

    /** Called every tick by the heat exchangers, with the SU that their steam can provide. */
    void supply(double su) {
        received += su;
    }

    private void useSteam() {
        double su = received;
        received = 0;
        ticksSinceUpdate++;
        if (su > 0)
            ticksSinceSteam = 0;
        else if (power == 0 || ++ticksSinceSteam <= TIMEOUT)
            return;
        int rounded = (int) (su / POWER_STEP) * POWER_STEP;
        if (rounded == power || Math.abs(rounded - power) <= power / 50 && rounded != 0 || ticksSinceUpdate < UPDATE_INTERVAL)
            return;
        power = rounded;
        ticksSinceUpdate = 0;
        FusionTurbineBlockEntity output = output();
        if (output != null)
            output.generate(power);
        notifyUpdate();
    }

    /** All the blocks of this turbine. For the controller only. */
    private List<FusionTurbineBlockEntity> parts() {
        List<FusionTurbineBlockEntity> parts = new ArrayList<>();
        for (int x = 0; x < width; x++) {
            for (int z = 0; z < width; z++) {
                if (level.getBlockEntity(worldPosition.offset(x, 0, z)) instanceof FusionTurbineBlockEntity part
                        && part.getController().equals(worldPosition))
                    parts.add(part);
            }
        }
        return parts;
    }

    /** The one under the shaft. For the controller only. */
    public @Nullable FusionTurbineBlockEntity output() {
        for (FusionTurbineBlockEntity part : parts()) {
            if (part.isOutput())
                return part;
        }
        return null;
    }

    public boolean isOutput() {
        return getBlockState().getOptionalValue(FusionTurbineBlock.OUTPUT).orElse(false);
    }

    /** Right above the rotor, or anywhere if there is no block in the middle. */
    private boolean canBeOutput(FusionTurbineBlockEntity part) {
        return (width != 3 || part.worldPosition.equals(worldPosition.offset(1, 0, 1)))
                && FusionTurbineBlock.hasShaftAbove(level, part.worldPosition);
    }

    void onNeighborChanged() {
        FusionTurbineBlockEntity controller = getControllerBE();
        if (controller != null)
            controller.updateShape = true;
    }

    /** Finds the shaft, and the tanks to open. */
    private void updateShape() {
        updateShape = false;
        List<FusionTurbineBlockEntity> parts = parts();
        FusionTurbineBlockEntity output = parts.stream().filter(part -> part.isOutput() && canBeOutput(part)).findFirst()
                .or(() -> parts.stream().filter(this::canBeOutput).findFirst()).orElse(null);
        for (FusionTurbineBlockEntity part : parts) {
            BlockState state = part.getBlockState();
            BlockState wanted = state.setValue(FusionTurbineBlock.OPEN, FusionTurbineBlock.isOverTank(level, part.worldPosition))
                    .setValue(FusionTurbineBlock.OUTPUT, part == output);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                BlockPos inside = part.worldPosition.relative(side).subtract(worldPosition);
                wanted = wanted.setValue(FusionTurbineBlock.WALLS.get(side),
                        inside.getX() < 0 || inside.getZ() < 0 || inside.getX() >= width || inside.getZ() >= width
                                || FusionTurbineBlock.isOverTank(level, part.worldPosition) != FusionTurbineBlock.isOverTank(level, part.worldPosition.relative(side)));
            }
            if (wanted == state)
                continue;
            if (part.isOutput() && part != output)
                part.disconnect();
            level.setBlockAndUpdate(part.worldPosition, wanted);
        }
        if (output != null && output.generated != power)
            output.generate(power);
    }

    /** Before the shaft above goes to something else. */
    private void disconnect() {
        generate(0);
        if (hasNetwork())
            getOrCreateNetwork().remove(this);
        detachKinetics();
    }

    private void generate(int su) {
        boolean starting = generated == 0;
        generated = su;
        if (starting)
            followShaft();
        updateGeneratedRotation();
        setChanged();
    }

    /** Turns the same way as what already drives the shaft: two sources against each other would break it. */
    private void followShaft() {
        FusionTurbineBlockEntity controller = getControllerBE();
        if (controller != null && getTheoreticalSpeed() * targetSpeed.getValue() < 0)
            controller.setTargetSpeed(-targetSpeed.getValue());
    }

    /** Every block has the setting, for the player to find it on any side. */
    private void onSpeedSet(int speed) {
        FusionTurbineBlockEntity controller = level == null || level.isClientSide ? null : getControllerBE();
        if (controller == null)
            return;
        controller.setTargetSpeed(speed);
        FusionTurbineBlockEntity output = controller.output();
        if (output == null)
            return;
        if (output.hasSource())
            output.followShaft();
        output.updateGeneratedRotation();
    }

    private void setTargetSpeed(int speed) {
        for (FusionTurbineBlockEntity part : parts()) {
            part.targetSpeed.value = speed;
            part.setChanged();
            part.sendData();
        }
    }

    /** SU of the steam that the whole turbine gets. */
    public int getPower() {
        FusionTurbineBlockEntity controller = getControllerBE();
        return controller == null ? 0 : controller.power;
    }

    /** Speed of the shaft, or the one that it would have: steam turns the propeller even without any shaft. For the controller only. */
    public float getShaftSpeed() {
        FusionTurbineBlockEntity output = output();
        return output != null ? output.getSpeed() : power > 0 ? targetSpeed.getValue() : 0;
    }

    @Override
    public float getGeneratedSpeed() {
        return generated == 0 || !isOutput() ? 0 : targetSpeed.getValue();
    }

    @Override
    public float calculateAddedStressCapacity() {
        int speed = Math.abs(targetSpeed.getValue());
        lastCapacityProvided = speed == 0 || !isOutput() ? 0 : (float) generated / speed;
        return lastCapacityProvided;
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        FusionTurbineBlockEntity controller = getControllerBE();
        if (controller == null)
            return false;
        FusionTurbineBlockEntity output = controller.output();
        CFLang.translate("turbine.title").forGoggles(tooltip);
        CFLang.translate("turbine.size", controller.width, controller.width).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (controller.power == 0)
            CFLang.translate("turbine.idle").style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        else
            CFLang.translate("turbine.power", String.format("%,d", controller.power)).style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (output == null)
            CFLang.translate(controller.width == 3 ? "turbine.no_shaft_middle" : "turbine.no_shaft")
                    .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        else
            output.addKineticTooltip(tooltip, isPlayerSneaking);
        return true;
    }

    private void addKineticTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
    }

    // Several blocks as one

    public void updateConnectivity() {
        updateConnectivity = false;
        if (!level.isClientSide && isController())
            ConnectivityHandler.formMulti(this);
    }

    @Override
    public BlockPos getController() {
        return isController() ? worldPosition : controller;
    }

    @SuppressWarnings("unchecked")
    @Override
    public @Nullable FusionTurbineBlockEntity getControllerBE() {
        if (isController() || level == null)
            return this;
        return level.getBlockEntity(controller) instanceof FusionTurbineBlockEntity turbine ? turbine : null;
    }

    @Override
    public boolean isController() {
        return controller == null || controller.equals(worldPosition);
    }

    @Override
    public void setController(BlockPos pos) {
        if (level.isClientSide && !isVirtual() || pos.equals(controller))
            return;
        controller = pos;
        // The new controller finds out by itself how much steam there is
        power = 0;
        notifyUpdate();
    }

    @Override
    public void removeController(boolean keepContents) {
        if (level.isClientSide)
            return;
        updateConnectivity = true;
        updateShape = true;
        controller = null;
        width = 1;
        notifyUpdate();
    }

    @Override
    public BlockPos getLastKnownPos() {
        return lastKnownPos;
    }

    @Override
    public void preventConnectivityUpdate() {
        updateConnectivity = false;
    }

    @Override
    public void notifyMultiUpdated() {
        updateShape = true;
        // Not to stop until there is news from the exchangers
        ticksSinceUpdate = UPDATE_INTERVAL;
        notifyUpdate();
    }

    @Override
    public Direction.Axis getMainConnectionAxis() {
        return Direction.Axis.Y;
    }

    @Override
    public int getMaxLength(Direction.Axis longAxis, int width) {
        return 1;
    }

    @Override
    public int getMaxWidth() {
        return MAX_WIDTH;
    }

    @Override
    public int getHeight() {
        return 1;
    }

    @Override
    public void setHeight(int height) {}

    @Override
    public int getWidth() {
        return width;
    }

    @Override
    public void setWidth(int width) {
        this.width = width;
    }

    /** The controller draws the propeller, which is as large as the whole turbine. */
    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().inflate(MAX_WIDTH - 1, 0, MAX_WIDTH - 1);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        if (updateConnectivity)
            tag.putBoolean("Uninitialized", true);
        if (lastKnownPos != null)
            tag.put("LastKnownPos", NbtUtils.writeBlockPos(lastKnownPos));
        if (!isController())
            tag.put("Controller", NbtUtils.writeBlockPos(controller));
        tag.putInt("Size", width);
        tag.putInt("Power", power);
        tag.putInt("Generated", generated);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        BlockPos previous = controller;
        updateConnectivity = tag.contains("Uninitialized");
        lastKnownPos = tag.contains("LastKnownPos") ? NBTHelper.readBlockPos(tag, "LastKnownPos") : null;
        controller = tag.contains("Controller") ? NBTHelper.readBlockPos(tag, "Controller") : null;
        width = Math.max(1, tag.getInt("Size"));
        power = tag.getInt("Power");
        generated = tag.getInt("Generated");
        super.read(tag, registries, clientPacket);
        if (clientPacket && hasLevel() && !Objects.equals(previous, controller))
            invalidateRenderBoundingBox();
    }

    /** On every side of the turbine. */
    private static class SpeedBox extends ValueBoxTransform.Sided {
        @Override
        protected Vec3 getSouthLocation() {
            return VecHelper.voxelSpace(8, 8, 16);
        }

        @Override
        protected boolean isSideActive(BlockState state, Direction side) {
            return side.getAxis().isHorizontal() && state.getValue(FusionTurbineBlock.WALLS.get(side));
        }
    }
}
