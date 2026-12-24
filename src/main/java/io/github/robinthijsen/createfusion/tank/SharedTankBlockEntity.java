package io.github.robinthijsen.createfusion.tank;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Part of a {@link SharedTank}. */
public abstract class SharedTankBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    /** mB of each fluid per block. */
    public static final int CAPACITY = 1000;

    /**
     * What the goggles show, for the whole tank.
     *
     * @param machines the ones that it works with, above or below
     * @param flow     mB per second
     * @param note     something to tell the player, or 0
     */
    public record Status(int blocks, int machines, int input, int output, int flow, int note) {}

    int input;
    int output;
    SharedTank shared;
    protected Status status = new Status(1, 0, 0, 0, 0, 0);

    protected SharedTankBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** What pipes bring, if anything. */
    protected FluidStack inputFluid(int amount) {
        return FluidStack.EMPTY;
    }

    /** What pipes take away. */
    protected abstract FluidStack outputFluid(int amount);

    /** Where the blocks that share this tank can be. */
    protected Iterable<Direction> sharedSides() {
        return Direction.Plane.HORIZONTAL;
    }

    /** Called once per tick, whatever the number of blocks. */
    protected abstract void tickShared(SharedTank tank);

    protected abstract Status status(SharedTank tank);

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    SharedTankBlockEntity neighbor(Direction side) {
        BlockPos pos = worldPosition.relative(side);
        if (!level.isLoaded(pos))
            return null;
        BlockEntity neighbor = level.getBlockEntity(pos);
        return neighbor != null && neighbor.getClass() == getClass() && !neighbor.isRemoved()
                ? (SharedTankBlockEntity) neighbor : null;
    }

    @Override
    public void initialize() {
        super.initialize();
        // Something may have used it before its first tick, when the ones around already had their own
        if (shared != null)
            shared.dissolve();
        for (Direction side : sharedSides()) {
            SharedTankBlockEntity neighbor = neighbor(side);
            if (neighbor != null && neighbor.shared != null)
                neighbor.shared.dissolve();
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (shared != null)
            shared.dissolve();
    }

    public SharedTank shared() {
        if (shared == null)
            shared = SharedTank.around(this);
        return shared;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide)
            shared().tick(level);
    }

    void show(Status status) {
        if (status.equals(this.status))
            return;
        this.status = status;
        sendData();
    }

    /** Pipes keep this one, whatever happens to the shared tank. */
    public final IFluidHandler tanks = new IFluidHandler() {
        @Override
        public int getTanks() {
            return shared().getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return shared().getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return shared().getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return shared().isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return shared().fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return shared().drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return shared().drain(maxDrain, action);
        }
    };

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Input", input);
        tag.putInt("Amount", output);
        if (clientPacket)
            tag.putIntArray("Shared", new int[] {status.blocks, status.machines, status.input, status.output, status.flow, status.note});
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        input = tag.getInt("Input");
        output = tag.getInt("Amount");
        int[] s = tag.getIntArray("Shared");
        if (s.length == 6)
            status = new Status(s[0], s[1], s[2], s[3], s[4], s[5]);
        super.read(tag, registries, clientPacket);
    }
}
