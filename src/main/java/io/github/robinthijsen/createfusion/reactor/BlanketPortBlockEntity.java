package io.github.robinthijsen.createfusion.reactor;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.robinthijsen.createfusion.fuel.MachineTanks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFLang;
import io.github.robinthijsen.createfusion.registry.CFTags;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Turns lithium into tritium, in the breeding blanket and under the neutrons of the plasma. */
public class BlanketPortBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    /** mB of tritium per second at nominal power. An injector uses about 5: three ports make up for it. */
    private static final double RATE = 2;
    /** mB of tritium made from one lithium dust. */
    private static final int TRITIUM_PER_DUST = 100;

    public final ItemStackHandler lithium = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(CFTags.LITHIUM_DUSTS);
        }

        @Override
        protected void onContentsChanged(int slot) {
            onContentChanged();
        }
    };
    public final MachineTanks tanks = new MachineTanks(this::onContentChanged, List.of(), List.of(CFFluids.TRITIUM::getSource));

    /** mB that the dust being used can still give. */
    private int dustLeft;
    private double progress;
    private boolean unsynced;

    public BlanketPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(10);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    private void onContentChanged() {
        setChanged();
        unsynced = true;
    }

    /** Called by the controller. Lithium is only used if there is room for the tritium. */
    void irradiate(double fusionPower, double seconds) {
        if (tanks.output(0).getSpace() == 0 || dustLeft == 0 && lithium.getStackInSlot(0).isEmpty()) {
            progress = 0;
            return;
        }
        progress += fusionPower * RATE * seconds;
        if (progress < 1)
            return;
        progress -= 1;
        if (dustLeft == 0) {
            lithium.extractItem(0, 1, false);
            dustLeft = TRITIUM_PER_DUST;
        }
        dustLeft--;
        tanks.output(0).fill(CFFluids.stack(CFFluids.TRITIUM, 1), FluidAction.EXECUTE);
    }

    /** Gives each of these ports the same share of the lithium and the tritium that they hold together. */
    static void level(List<BlanketPortBlockEntity> ports) {
        int tritium = 0;
        int dust = 0;
        ItemStack kind = ItemStack.EMPTY;
        for (BlanketPortBlockEntity port : ports) {
            ItemStack stack = port.lithium.getStackInSlot(0);
            tritium += port.tanks.output(0).getFluidAmount();
            dust += stack.getCount();
            if (kind.isEmpty())
                kind = stack.copy();
            else if (!stack.isEmpty() && !ItemStack.isSameItemSameComponents(kind, stack))
                return;
        }
        for (int i = 0; i < ports.size(); i++) {
            BlanketPortBlockEntity port = ports.get(i);
            int left = ports.size() - i;
            int gas = tritium / left;
            int solid = dust / left;
            tritium -= gas;
            dust -= solid;
            if (port.tanks.output(0).getFluidAmount() == gas && port.lithium.getStackInSlot(0).getCount() == solid)
                continue;
            if (port.tanks.output(0).getFluidAmount() != gas)
                port.tanks.output(0).setFluid(gas == 0 ? FluidStack.EMPTY : CFFluids.stack(CFFluids.TRITIUM, gas));
            if (port.lithium.getStackInSlot(0).getCount() != solid)
                port.lithium.setStackInSlot(0, kind.copyWithCount(solid));
            port.onContentChanged();
        }
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if (unsynced && !level.isClientSide) {
            unsynced = false;
            sendData();
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                lithium.getStackInSlot(0));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CFLang.translate("blanket.lithium", lithium.getStackInSlot(0).getCount())
                .style(ChatFormatting.GRAY)
                .forGoggles(tooltip);
        // The dust being used has already left the slot
        if (dustLeft > 0)
            CFLang.translate("blanket.in_use", dustLeft * 100 / TRITIUM_PER_DUST).style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        else if (lithium.getStackInSlot(0).isEmpty())
            CFLang.translate("blanket.empty").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        if (tanks.output(0).getSpace() == 0)
            CFLang.translate("blanket.full").style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        containedFluidTooltip(tooltip, isPlayerSneaking, tanks);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Lithium", lithium.serializeNBT(registries));
        tag.put("Tanks", tanks.write(registries));
        tag.putInt("DustLeft", dustLeft);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        lithium.deserializeNBT(registries, tag.getCompound("Lithium"));
        tanks.read(registries, tag, "Tanks");
        dustLeft = tag.getInt("DustLeft");
        super.read(tag, registries, clientPacket);
    }
}
