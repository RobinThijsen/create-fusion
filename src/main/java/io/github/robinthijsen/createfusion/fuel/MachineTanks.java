package io.github.robinthijsen.createfusion.fuel;

import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Stream;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/**
 * Tanks of a machine, each for a single fluid. From the outside, inputs can only be filled and outputs only be
 * drained, so that pipes never undo the work of the machine.
 */
public class MachineTanks implements IFluidHandler {
    public static final int CAPACITY = 1000;

    private final List<FluidTank> inputs;
    private final List<FluidTank> outputs;
    private final List<FluidTank> all;
    private final int capacity;

    public MachineTanks(Runnable onChange, List<Supplier<? extends Fluid>> inputs, List<Supplier<? extends Fluid>> outputs) {
        this(CAPACITY, onChange, inputs, outputs);
    }

    public MachineTanks(int capacity, Runnable onChange, List<Supplier<? extends Fluid>> inputs,
                        List<Supplier<? extends Fluid>> outputs) {
        this.capacity = capacity;
        this.inputs = inputs.stream().map(fluid -> tank(fluid, onChange)).toList();
        this.outputs = outputs.stream().map(fluid -> tank(fluid, onChange)).toList();
        this.all = Stream.concat(this.inputs.stream(), this.outputs.stream()).toList();
    }

    private FluidTank tank(Supplier<? extends Fluid> fluid, Runnable onChange) {
        return new FluidTank(capacity, stack -> stack.is(fluid.get())) {
            @Override
            protected void onContentsChanged() {
                onChange.run();
            }
        };
    }

    /** For the machine itself, which may use its tanks both ways. */
    public FluidTank input(int index) {
        return inputs.get(index);
    }

    /** For the machine itself, which may use its tanks both ways. */
    public FluidTank output(int index) {
        return outputs.get(index);
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        for (FluidTank tank : inputs) {
            if (tank.isFluidValid(resource))
                return tank.fill(resource, action);
        }
        return 0;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        for (FluidTank tank : outputs) {
            FluidStack drained = tank.drain(resource, action);
            if (!drained.isEmpty())
                return drained;
        }
        return FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        for (FluidTank tank : outputs) {
            FluidStack drained = tank.drain(maxDrain, action);
            if (!drained.isEmpty())
                return drained;
        }
        return FluidStack.EMPTY;
    }

    @Override
    public int getTanks() {
        return all.size();
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        return all.get(tank).getFluid();
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity;
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return all.get(tank).isFluidValid(stack);
    }

    public ListTag write(HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        for (FluidTank tank : all)
            list.add(tank.writeToNBT(registries, new CompoundTag()));
        return list;
    }

    public void read(HolderLookup.Provider registries, CompoundTag tag, String key) {
        ListTag list = tag.getList(key, Tag.TAG_COMPOUND);
        for (int i = 0; i < all.size(); i++)
            all.get(i).readFromNBT(registries, list.getCompound(i));
    }
}
