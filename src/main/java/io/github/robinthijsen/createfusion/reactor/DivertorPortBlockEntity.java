package io.github.robinthijsen.createfusion.reactor;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.robinthijsen.createfusion.fuel.MachineTanks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.ItemStackHandler;

/** Part of the shell that takes the wear in place of the walls, on plates that belts can replace. */
public class DivertorPortBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final int LINING = 0;
    private static final int WASTE = 1;

    /** Takes lining, gives activated lining. */
    public final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == LINING && (CFItems.REACTOR_LINING.isIn(stack) || CFItems.PURE_LINING.isIn(stack));
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == WASTE ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        protected void onContentsChanged(int slot) {
            notifyUpdate();
            if (level != null)
                level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    };

    /** Ash of the plasma, on its way out. */
    public final MachineTanks helium = new MachineTanks(4000, this::onHeliumChanged, List.of(), List.of(CFFluids.HELIUM::getSource));
    private boolean unsynced;

    /** Whether a plate is in place, on top of those in stock. */
    private boolean lined;
    /** Wear of the plate in place, 0 to 1. */
    private double wear;

    public DivertorPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    /**
     * Takes some wear, in plates.
     *
     * @return false if there is no plate left to take it, or no room for the used one
     */
    public boolean absorb(double amount) {
        if (lined && wear >= 1) {
            ItemStack waste = items.getStackInSlot(WASTE);
            if (waste.getCount() >= CFItems.ACTIVATED_LINING.asStack().getMaxStackSize())
                return false;
            lined = false;
            items.setStackInSlot(WASTE, CFItems.ACTIVATED_LINING.asStack(waste.getCount() + 1));
        }
        if (!lined) {
            ItemStack stock = items.getStackInSlot(LINING);
            if (stock.isEmpty())
                return false;
            if (CFItems.PURE_LINING.isIn(stock))
                return true;
            lined = true;
            wear = 0;
            items.setStackInSlot(LINING, stock.copyWithCount(stock.getCount() - 1));
        }
        wear += amount;
        setChanged();
        return true;
    }

    private void onHeliumChanged() {
        setChanged();
        unsynced = true;
    }

    /** @return mB of helium that fit */
    int collect(int amount) {
        return helium.output(0).fill(CFFluids.stack(CFFluids.HELIUM, amount), FluidAction.EXECUTE);
    }

    @Override
    public void lazyTick() {
        super.lazyTick();
        if ((lined || unsynced) && !level.isClientSide) {
            unsynced = false;
            sendData();
        }
    }

    /** Plates left, 0 to 15. Meant to warn before the walls are exposed. */
    int getStockSignal() {
        int stock = items.getStackInSlot(LINING).getCount();
        if (CFItems.PURE_LINING.isIn(items.getStackInSlot(LINING)))
            return 15;
        return stock == 0 ? 0 : 1 + Mth.floor(stock / 64F * 14);
    }

    @Override
    public void destroy() {
        super.destroy();
        for (int slot = 0; slot < items.getSlots(); slot++)
            drop(items.getStackInSlot(slot));
        if (lined)
            drop(CFItems.ACTIVATED_LINING.asStack());
    }

    private void drop(ItemStack stack) {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), stack);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        CFLang.translate("divertor.title").forGoggles(tooltip);
        if (lined)
            CFLang.translate("divertor.wear", (int) Math.min(100, wear * 100)).style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        if (CFItems.PURE_LINING.isIn(items.getStackInSlot(LINING)))
            CFLang.translate("divertor.pure").style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        int stock = items.getStackInSlot(LINING).getCount();
        CFLang.translate("divertor.stock", stock)
                .style(stock == 0 ? ChatFormatting.RED : ChatFormatting.GRAY).forGoggles(tooltip, 1);
        CFLang.translate("divertor.waste", items.getStackInSlot(WASTE).getCount())
                .style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        containedFluidTooltip(tooltip, isPlayerSneaking, helium);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Items", items.serializeNBT(registries));
        tag.put("Helium", helium.write(registries));
        tag.putBoolean("Lined", lined);
        tag.putDouble("Wear", wear);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        items.deserializeNBT(registries, tag.getCompound("Items"));
        helium.read(registries, tag, "Helium");
        lined = tag.getBoolean("Lined");
        wear = tag.getDouble("Wear");
        super.read(tag, registries, clientPacket);
    }
}
