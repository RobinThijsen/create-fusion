package io.github.robinthijsen.createfusion.reactor;

import io.github.robinthijsen.createfusion.registry.CFFluids;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * What pumps find in the walls of the reactor. Water goes in and comes out hot, and fuel is passed on to the
 * injectors. Only the hot water comes out: helium and tritium have their own ports.
 */
class ReactorFluids implements IFluidHandler {
    private static final int WATER = 0;
    private static final int HOT_WATER = 1;

    private final ReactorControllerBlockEntity controller;
    int water;
    int hotWater;

    ReactorFluids(ReactorControllerBlockEntity controller) {
        this.controller = controller;
    }

    /** @return mB of water that were there to be heated, with room for them afterwards */
    int heat(int amount) {
        int heated = Math.min(amount, Math.min(water, capacity() - hotWater));
        water -= heated;
        hotWater += heated;
        return heated;
    }

    /** For each of the two kinds of water. */
    int capacity() {
        return 8000 * controller.getSize().power;
    }

    @Override
    public int getTanks() {
        return 2;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        if (tank == WATER)
            return water == 0 ? FluidStack.EMPTY : new FluidStack(Fluids.WATER, water);
        return hotWater == 0 ? FluidStack.EMPTY : CFFluids.stack(CFFluids.HOT_WATER, hotWater);
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack.is(tank == WATER ? Fluids.WATER : CFFluids.HOT_WATER.getSource());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty())
            return 0;
        if (!isFluidValid(WATER, resource))
            return controller.fillInjectors(resource, action);
        int filled = Math.max(0, Math.min(resource.getAmount(), capacity() - water));
        if (action.execute()) {
            water += filled;
            controller.setChanged();
        }
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return isFluidValid(HOT_WATER, resource) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, hotWater);
        if (drained <= 0)
            return FluidStack.EMPTY;
        if (action.execute()) {
            hotWater -= drained;
            controller.setChanged();
        }
        return CFFluids.stack(CFFluids.HOT_WATER, drained);
    }
}
