package io.github.robinthijsen.createfusion.tank;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Tank made of blocks of the same kind that touch each other. The fluid is stored in the blocks themselves: a shared tank
 * only lasts until one of them is added, removed or unloaded.
 */
public class SharedTank implements IFluidHandler {
    private static final int MAX_SIZE = 64;

    public final List<SharedTankBlockEntity> members = new ArrayList<>();
    private final SharedTankBlockEntity first;
    private long lastTick;
    /** mB going through per tick, smoothed out: pipes do not deliver evenly. Negative at first. */
    public double flow = -1;

    private SharedTank(SharedTankBlockEntity first) {
        this.first = first;
    }

    static SharedTank around(SharedTankBlockEntity start) {
        SharedTank tank = new SharedTank(start);
        ArrayDeque<SharedTankBlockEntity> queue = new ArrayDeque<>();
        tank.join(start, queue);
        while (!queue.isEmpty()) {
            SharedTankBlockEntity member = queue.remove();
            for (Direction side : member.sharedSides()) {
                SharedTankBlockEntity next = member.neighbor(side);
                if (next != null && next.shared == null && tank.members.size() < MAX_SIZE)
                    tank.join(next, queue);
            }
        }
        return tank;
    }

    private void join(SharedTankBlockEntity member, ArrayDeque<SharedTankBlockEntity> queue) {
        member.shared = this;
        members.add(member);
        queue.add(member);
    }

    void dissolve() {
        members.forEach(member -> member.shared = null);
        members.clear();
    }

    /** Called by every member, but only does something once per tick. */
    void tick(Level level) {
        if (lastTick == level.getGameTime())
            return;
        lastTick = level.getGameTime();
        first.tickShared(this);
        if (lastTick % 10 == 0) {
            SharedTankBlockEntity.Status status = first.status(this);
            members.forEach(member -> member.show(status));
        }
    }

    /** Takes this tick into account in the flow. */
    public void smooth(int amount) {
        flow = flow < 0 ? amount : flow + (amount - flow) * 0.05;
        if (flow < 0.01)
            flow = 0;
    }

    public int capacity() {
        return members.size() * SharedTankBlockEntity.CAPACITY;
    }

    /** mB that pipes can take. */
    public int output() {
        int sum = 0;
        for (SharedTankBlockEntity member : members)
            sum += member.output;
        return sum;
    }

    /** mB waiting for the machine. */
    public int input() {
        int sum = 0;
        for (SharedTankBlockEntity member : members)
            sum += member.input;
        return sum;
    }

    /** @return mB that fit, or that were there to be taken if negative */
    public int addInput(int amount) {
        int left = amount;
        for (SharedTankBlockEntity member : members) {
            int after = Math.clamp((long) member.input + left, 0, SharedTankBlockEntity.CAPACITY);
            if (after == member.input)
                continue;
            left -= after - member.input;
            member.input = after;
            member.setChanged();
        }
        return amount - left;
    }

    /** @return mB that fit, or that were there to be taken if negative */
    public int addOutput(int amount) {
        int left = amount;
        for (SharedTankBlockEntity member : members) {
            if (left == 0)
                break;
            int after = Math.clamp((long) member.output + left, 0, SharedTankBlockEntity.CAPACITY);
            if (after == member.output)
                continue;
            left -= after - member.output;
            member.output = after;
            member.setChanged();
        }
        return amount - left;
    }

    /** Which fluids there are does not change: machines take one, give one, or both. */
    private boolean isInput(int tank) {
        return tank == 0 && !first.inputFluid(1).isEmpty();
    }

    @Override
    public int getTanks() {
        return first.inputFluid(1).isEmpty() ? 1 : 2;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        int amount = isInput(tank) ? input() : output();
        return amount == 0 ? FluidStack.EMPTY : isInput(tank) ? first.inputFluid(amount) : first.outputFluid(amount);
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack.is((isInput(tank) ? first.inputFluid(1) : first.outputFluid(1)).getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        if (resource.isEmpty() || !isInput(0) || !isFluidValid(0, resource))
            return 0;
        return action.execute() ? addInput(resource.getAmount()) : Math.min(resource.getAmount(), capacity() - input());
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return isFluidValid(getTanks() - 1, resource) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, output());
        if (drained <= 0)
            return FluidStack.EMPTY;
        if (action.execute())
            addOutput(-drained);
        return first.outputFluid(drained);
    }
}
