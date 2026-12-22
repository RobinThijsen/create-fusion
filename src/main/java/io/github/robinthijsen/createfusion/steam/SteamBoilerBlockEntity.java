package io.github.robinthijsen.createfusion.steam;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/**
 * Boils water with the hot water of the reactor. The two never mix: the hot water comes back cooled, and the other
 * one leaves as steam. See {@link BoilerGroup} for what happens in there.
 */
public class SteamBoilerBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    /** mB, for each of the three tanks. */
    static final int CAPACITY = 1000;
    /** mB of hot water that a boiler can use per tick, and as much as a turbine can make use of. */
    public static final int MAX_RATE = 10;
    /** mB of hot water per tick of a turbine at nominal power. */
    public static final int NOMINAL_RATE = 8;
    /** mB of hot water needed to boil one of water. */
    static final int WATER_SHARE = 4;

    /** What the goggles show, for the whole group. */
    record Status(int boilers, int turbines, int hot, int water, int cooled, int flow, boolean venting) {}

    int hot;
    int water;
    int cooled;
    BoilerGroup group;
    private Status status = new Status(1, 0, 0, 0, 0, 0, false);

    public SteamBoilerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void initialize() {
        super.initialize();
        for (Direction side : Direction.Plane.HORIZONTAL) {
            SteamBoilerBlockEntity neighbor = BoilerGroup.find(level, worldPosition.relative(side));
            if (neighbor != null && neighbor.group != null)
                neighbor.group.dissolve();
        }
    }

    @Override
    public void invalidate() {
        super.invalidate();
        if (group != null)
            group.dissolve();
    }

    private BoilerGroup group() {
        if (group == null)
            group = BoilerGroup.around(this);
        return group;
    }

    @Override
    public void tick() {
        super.tick();
        if (!level.isClientSide)
            group().tick(level);
    }

    void show(Status status) {
        if (status.equals(this.status))
            return;
        this.status = status;
        sendData();
    }

    public boolean isVenting() {
        return status.venting;
    }

    /** Pipes keep this one, whatever happens to the group. */
    public final IFluidHandler tanks = new IFluidHandler() {
        @Override
        public int getTanks() {
            return group().getTanks();
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return group().getFluidInTank(tank);
        }

        @Override
        public int getTankCapacity(int tank) {
            return group().getTankCapacity(tank);
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return group().isFluidValid(tank, stack);
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return group().fill(resource, action);
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return group().drain(resource, action);
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            return group().drain(maxDrain, action);
        }
    };

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        int capacity = status.boilers * CAPACITY;
        CFLang.translate("boiler.title").forGoggles(tooltip);
        CFLang.translate("boiler.size", status.boilers, status.turbines).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        tank(tooltip, "hot", status.hot, capacity, status.hot == 0);
        tank(tooltip, "water", status.water, capacity, status.water == 0);
        tank(tooltip, "cooled", status.cooled, capacity, status.cooled >= capacity);
        CFLang.translate("boiler.flow", status.flow, status.boilers * MAX_RATE * 20)
                .style(ChatFormatting.AQUA).forGoggles(tooltip, 1);
        if (status.venting)
            CFLang.translate("boiler.venting").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        return true;
    }

    /** In red when it is what stops the boiler. */
    private static void tank(List<Component> tooltip, String key, int amount, int capacity, boolean blocking) {
        CFLang.translate("boiler." + key, amount, capacity)
                .style(blocking ? ChatFormatting.RED : ChatFormatting.GRAY).forGoggles(tooltip, 1);
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.putInt("Hot", hot);
        tag.putInt("Water", water);
        tag.putInt("Cooled", cooled);
        if (clientPacket) {
            tag.putIntArray("Group", new int[] {status.boilers, status.turbines, status.hot, status.water, status.cooled, status.flow});
            tag.putBoolean("Venting", status.venting);
        }
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        hot = tag.getInt("Hot");
        water = tag.getInt("Water");
        cooled = tag.getInt("Cooled");
        int[] g = tag.getIntArray("Group");
        if (g.length == 6)
            status = new Status(g[0], g[1], g[2], g[3], g[4], g[5], tag.getBoolean("Venting"));
        super.read(tag, registries, clientPacket);
    }
}
