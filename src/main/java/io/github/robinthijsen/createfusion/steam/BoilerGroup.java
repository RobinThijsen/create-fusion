package io.github.robinthijsen.createfusion.steam;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.function.ObjIntConsumer;
import java.util.function.ToIntFunction;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Boilers side by side, which share their water and their steam. The water is stored in the boilers themselves:
 * a group only lasts until one of them is added, removed or unloaded.
 */
class BoilerGroup implements IFluidHandler {
    private static final int MAX_SIZE = 64;
    private static final int HOT = 0;
    private static final int WATER = 1;
    private static final int COOLED = 2;

    private final List<SteamBoilerBlockEntity> members = new ArrayList<>();
    private long lastTick;
    /** mB of hot water used per tick, smoothed out: pipes do not deliver evenly. Negative at first. */
    private double flow = -1;
    private double evaporated;

    private BoilerGroup() {}

    static BoilerGroup around(SteamBoilerBlockEntity start) {
        BoilerGroup group = new BoilerGroup();
        ArrayDeque<SteamBoilerBlockEntity> queue = new ArrayDeque<>();
        group.join(start, queue);
        while (!queue.isEmpty()) {
            BlockPos pos = queue.remove().getBlockPos();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                SteamBoilerBlockEntity next = find(start.getLevel(), pos.relative(side));
                if (next != null && next.group == null && group.members.size() < MAX_SIZE)
                    group.join(next, queue);
            }
        }
        return group;
    }

    private void join(SteamBoilerBlockEntity boiler, ArrayDeque<SteamBoilerBlockEntity> queue) {
        boiler.group = this;
        members.add(boiler);
        queue.add(boiler);
    }

    static SteamBoilerBlockEntity find(Level level, BlockPos pos) {
        return level.isLoaded(pos) && level.getBlockEntity(pos) instanceof SteamBoilerBlockEntity boiler
                && !boiler.isRemoved() ? boiler : null;
    }

    void dissolve() {
        members.forEach(boiler -> boiler.group = null);
        members.clear();
    }

    /** Called by every member, but only does something once per tick. */
    void tick(Level level) {
        if (lastTick == level.getGameTime())
            return;
        lastTick = level.getGameTime();

        int boiled = Math.min(Math.min(sum(b -> b.hot), sum(b -> b.water) * SteamBoilerBlockEntity.WATER_SHARE),
                Math.min(capacity() - sum(b -> b.cooled), members.size() * SteamBoilerBlockEntity.MAX_RATE));
        if (boiled > 0) {
            add(HOT, -boiled);
            add(COOLED, boiled);
            evaporated += (double) boiled / SteamBoilerBlockEntity.WATER_SHARE;
            add(WATER, -(int) evaporated);
            evaporated -= (int) evaporated;
        }
        flow = flow < 0 ? boiled : flow + (boiled - flow) * 0.05;
        if (flow < 0.01)
            flow = 0;

        List<FusionTurbineBlockEntity> turbines = new ArrayList<>();
        for (SteamBoilerBlockEntity boiler : members) {
            if (level.getBlockEntity(boiler.getBlockPos().above()) instanceof FusionTurbineBlockEntity turbine)
                turbines.add(turbine);
        }
        double share = turbines.isEmpty() ? 0 : Math.min(SteamBoilerBlockEntity.MAX_RATE, flow / turbines.size());
        double power = share * CFConfig.NOMINAL_POWER.get() / ReactorControllerBlockEntity.HOT_WATER_RATE;
        turbines.forEach(turbine -> turbine.supply(power));

        if (lastTick % 10 == 0) {
            var status = new SteamBoilerBlockEntity.Status(members.size(), turbines.size(), sum(b -> b.hot),
                    sum(b -> b.water), sum(b -> b.cooled), (int) Math.round(flow * 20),
                    flow - share * turbines.size() > 0.5);
            members.forEach(boiler -> boiler.show(status));
        }
    }

    private int capacity() {
        return members.size() * SteamBoilerBlockEntity.CAPACITY;
    }

    private int sum(ToIntFunction<SteamBoilerBlockEntity> tank) {
        int sum = 0;
        for (SteamBoilerBlockEntity boiler : members)
            sum += tank.applyAsInt(boiler);
        return sum;
    }

    private int stored(int tank) {
        return sum(boiler -> amount(boiler, tank));
    }

    private static int amount(SteamBoilerBlockEntity boiler, int tank) {
        return tank == HOT ? boiler.hot : tank == WATER ? boiler.water : boiler.cooled;
    }

    /** Fills, or drains if negative, these tanks one after the other. There must be enough room, or fluid. */
    private void add(int tank, int amount) {
        ObjIntConsumer<SteamBoilerBlockEntity> setter = switch (tank) {
            case HOT -> (boiler, value) -> boiler.hot = value;
            case WATER -> (boiler, value) -> boiler.water = value;
            default -> (boiler, value) -> boiler.cooled = value;
        };
        for (SteamBoilerBlockEntity boiler : members) {
            if (amount == 0)
                return;
            int before = amount(boiler, tank);
            int after = Math.clamp((long) before + amount, 0, SteamBoilerBlockEntity.CAPACITY);
            if (after == before)
                continue;
            setter.accept(boiler, after);
            boiler.setChanged();
            amount -= after - before;
        }
    }

    private static FluidStack fluid(int tank, int amount) {
        return tank == HOT ? CFFluids.stack(CFFluids.HOT_WATER, amount) : new FluidStack(Fluids.WATER, amount);
    }

    @Override
    public int getTanks() {
        return 3;
    }

    @Override
    public FluidStack getFluidInTank(int tank) {
        int amount = stored(tank);
        return amount == 0 ? FluidStack.EMPTY : fluid(tank, amount);
    }

    @Override
    public int getTankCapacity(int tank) {
        return capacity();
    }

    @Override
    public boolean isFluidValid(int tank, FluidStack stack) {
        return stack.is(fluid(tank, 1).getFluid());
    }

    @Override
    public int fill(FluidStack resource, FluidAction action) {
        int tank = isFluidValid(HOT, resource) ? HOT : WATER;
        if (resource.isEmpty() || !isFluidValid(tank, resource))
            return 0;
        int filled = Math.min(resource.getAmount(), capacity() - stored(tank));
        if (action.execute())
            add(tank, filled);
        return filled;
    }

    @Override
    public FluidStack drain(FluidStack resource, FluidAction action) {
        return isFluidValid(COOLED, resource) ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
    }

    @Override
    public FluidStack drain(int maxDrain, FluidAction action) {
        int drained = Math.min(maxDrain, stored(COOLED));
        if (drained <= 0)
            return FluidStack.EMPTY;
        if (action.execute())
            add(COOLED, -drained);
        return fluid(COOLED, drained);
    }
}
