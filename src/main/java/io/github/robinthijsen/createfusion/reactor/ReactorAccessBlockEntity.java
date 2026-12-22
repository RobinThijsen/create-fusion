package io.github.robinthijsen.createfusion.reactor;

import org.jetbrains.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Part of a reactor that pumps and pipes can reach the inside through. Does nothing on its own. */
public abstract class ReactorAccessBlockEntity extends BlockEntity {
    /** Not saved: the controller sets it again every second. */
    private @Nullable BlockPos controller;

    protected ReactorAccessBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    void setController(BlockPos controller) {
        this.controller = controller;
    }

    private @Nullable IFluidHandler reactor() {
        return controller != null && level != null && level.isLoaded(controller)
                && level.getBlockEntity(controller) instanceof ReactorControllerBlockEntity be
                ? reach(be) : null;
    }

    /** What is behind this block, or null if it is not part of this reactor. */
    protected abstract @Nullable IFluidHandler reach(ReactorControllerBlockEntity reactor);

    /** Always there, so that pipes connect even before the reactor is complete. */
    public final IFluidHandler fluids = new IFluidHandler() {
        @Override
        public int getTanks() {
            IFluidHandler reactor = reactor();
            return reactor == null ? 0 : reactor.getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            IFluidHandler reactor = reactor();
            return reactor == null ? FluidStack.EMPTY : reactor.getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            IFluidHandler reactor = reactor();
            return reactor == null ? 0 : reactor.getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            IFluidHandler reactor = reactor();
            return reactor != null && reactor.isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            IFluidHandler reactor = reactor();
            return reactor == null ? 0 : reactor.fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            IFluidHandler reactor = reactor();
            return reactor == null ? FluidStack.EMPTY : reactor.drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            IFluidHandler reactor = reactor();
            return reactor == null ? FluidStack.EMPTY : reactor.drain(maxDrain, action);
        }
    };
}
