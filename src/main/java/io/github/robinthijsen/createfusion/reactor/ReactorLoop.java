package io.github.robinthijsen.createfusion.reactor;

import java.util.function.Supplier;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Fluid that goes through the reactor to cool a part of it. It goes in cold, and only comes out once it is hot. */
class ReactorLoop implements IFluidHandler {
    private static final int COLD = 0;

    private final ReactorControllerBlockEntity controller;
    private final Supplier<? extends Fluid> coldFluid;
    private final Supplier<? extends Fluid> hotFluid;
    private final int baseCapacity;
    int cold;
    int hot;

    /** @param baseCapacity mB of each of the two in the smallest reactor */
    ReactorLoop(ReactorControllerBlockEntity controller, Supplier<? extends Fluid> coldFluid,
                Supplier<? extends Fluid> hotFluid, int baseCapacity) {
        this.controller = controller;
        this.coldFluid = coldFluid;
        this.hotFluid = hotFluid;
        this.baseCapacity = baseCapacity;
    }

    /** @return mB that were there to be heated, with room for them afterwards */
    int heat(int amount) {
        int heated = Math.max(0, Math.min(amount, Math.min(cold, capacity() - hot)));
        cold -= heated;
        hot += heated;
        return heated;
    }

    int capacity() {
        return baseCapacity * controller.getSize().power;
    }

    boolean isClogged() {
        return hot >= capacity();
    }

    void write(CompoundTag tag, String coldKey, String hotKey) {
        tag.putInt(coldKey, cold);
        tag.putInt(hotKey, hot);
    }

    void read(CompoundTag tag, String coldKey, String hotKey) {
        cold = tag.getInt(coldKey);
        hot = tag.getInt(hotKey);
    }

    @Override
    public int getTanks() {
        return 2;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        int amount = tank == COLD ? cold : hot;
        return amount == 0 ? FluidStack.EMPTY : new FluidStack((tank == COLD ? coldFluid : hotFluid).get(), amount);
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack.is((tank == COLD ? coldFluid : hotFluid).get());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !isFluidValid(COLD, resource))
            return 0;
        int filled = Math.max(0, Math.min(resource.getAmount(), capacity() - cold));
        if (action.execute()) {
            cold += filled;
            controller.setChanged();
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return resource.is(hotFluid.get()) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, hot);
        if (drained <= 0)
            return FluidStack.EMPTY;
        if (action.execute()) {
            hot -= drained;
            controller.setChanged();
        }
        return new FluidStack(hotFluid.get(), drained);
    }
}
