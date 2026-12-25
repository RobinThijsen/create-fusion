package io.github.robinthijsen.createfusion.control;

import java.util.List;
import java.util.Objects;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.api.contraption.transformable.TransformableBlockEntity;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Knows where its controller is, and sends to players what the controller would, as they may be too far from it
 * for the game to do so.
 */
public class ControlDeskBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation, TransformableBlockEntity {
    private static final int REFRESH_INTERVAL = 10;

    /** From here to the controller. */
    private @Nullable BlockPos target;
    private boolean powered;
    private int pressureSignal;
    private int ticksToRefresh;
    /** What players are told about the controller. Null when it cannot be reached. */
    private @Nullable CompoundTag reading;
    /** Client only: the controller, as the desk knows it. It is not in the world. */
    private @Nullable ReactorControllerBlockEntity reactor;

    public ControlDeskBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    public boolean isLinked() {
        return target != null;
    }

    /** @return the controller, or null when there is none or it is not loaded. Server only. */
    public @Nullable ReactorControllerBlockEntity getController() {
        if (target == null)
            return null;
        BlockPos pos = worldPosition.offset(target);
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof ReactorControllerBlockEntity controller
                ? controller : null;
    }

    /** What to show on the client, or null when the controller cannot be reached. */
    public @Nullable ReactorControllerBlockEntity getReactor() {
        return reactor;
    }

    /** Whether redstone here keeps this controller stopped. */
    public boolean isStopping(BlockPos controller) {
        return powered && target != null && worldPosition.offset(target).equals(controller);
    }

    public int getPressureSignal() {
        return pressureSignal;
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide)
            return;
        boolean signal = level.hasNeighborSignal(worldPosition);
        if (signal != powered) {
            powered = signal;
            setChanged();
        }
        ReactorControllerBlockEntity controller = getController();
        if (powered && controller != null)
            controller.stopFrom(worldPosition);
        if (--ticksToRefresh <= 0)
            refresh(controller);
    }

    private void refresh(@Nullable ReactorControllerBlockEntity controller) {
        ticksToRefresh = REFRESH_INTERVAL;
        CompoundTag latest = controller == null ? null : controller.writeClient(new CompoundTag(), level.registryAccess());
        if (!Objects.equals(latest, reading)) {
            reading = latest;
            sendData();
        }
        int pressure = controller == null ? 0 : controller.getPressureSignal();
        if (pressure != pressureSignal) {
            pressureSignal = pressure;
            setChanged();
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    /** Same as a click on the controller. */
    Component press() {
        ReactorControllerBlockEntity controller = getController();
        if (controller == null)
            return problem();
        controller.restart();
        return controller.describe();
    }

    /** Why there is nothing to show. */
    public Component problem() {
        return CFLang.translate(isLinked() ? "desk.no_signal" : "desk.not_linked").component();
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (reactor != null)
            return reactor.addToGoggleTooltip(tooltip, isPlayerSneaking);
        CFLang.translate("reactor.title").forGoggles(tooltip);
        CFLang.builder().add(problem()).style(ChatFormatting.RED).forGoggles(tooltip, 1);
        return true;
    }

    @Override
    public void transform(net.minecraft.world.level.block.entity.BlockEntity be, StructureTransform transform) {
        if (target != null)
            target = transform.applyWithoutOffset(target);
        notifyUpdate();
    }

    /** For schematics. */
    @Override
    public void writeSafe(CompoundTag tag, HolderLookup.Provider registries) {
        super.writeSafe(tag, registries);
        writeTarget(tag);
    }

    private void writeTarget(CompoundTag tag) {
        if (target != null)
            tag.put("TargetOffset", NbtUtils.writeBlockPos(target));
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        writeTarget(tag);
        tag.putBoolean("Powered", powered);
        tag.putInt("PressureSignal", pressureSignal);
        if (clientPacket && reading != null)
            tag.put("Reading", reading.copy());
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        target = NbtUtils.readBlockPos(tag, "TargetOffset").orElse(null);
        powered = tag.getBoolean("Powered");
        pressureSignal = tag.getInt("PressureSignal");
        if (!clientPacket)
            return;
        if (!tag.contains("Reading")) {
            reactor = null;
            return;
        }
        if (reactor == null)
            reactor = new ReactorControllerBlockEntity(CFBlockEntities.REACTOR_CONTROLLER.get(), worldPosition,
                    CFBlocks.REACTOR_CONTROLLER.getDefaultState());
        reactor.readClient(tag.getCompound("Reading"), registries);
    }
}
