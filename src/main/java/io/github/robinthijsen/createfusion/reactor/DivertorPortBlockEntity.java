package io.github.robinthijsen.createfusion.reactor;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.robinthijsen.createfusion.fuel.MachineTanks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.createmod.catnip.animation.LerpedFloat;
import net.createmod.catnip.animation.LerpedFloat.Chaser;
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
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Part of the shell that shows how worn the divertors made of alloy are, and repairs them with tiles. The helium also
 * leaves through here.
 */
public class DivertorPortBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    private static final int TILES = 0;
    private static final int WASTE = 1;

    /** Takes alloy tiles, gives activated ones. */
    public final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == TILES && CFItems.ALLOY_DIVERTOR_TILE.isIn(stack);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == WASTE ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        protected void onContentsChanged(int slot) {
            notifyUpdate();
        }
    };

    /** Ash of the plasma, on its way out. */
    public final MachineTanks helium = new MachineTanks(4000, this::onHeliumChanged, List.of(), List.of(CFFluids.HELIUM::getSource));
    private boolean unsynced;

    /** Wear of the divertors, 0 to 1, as told by the controller. */
    private double wear;
    /** Whether there is nothing to wear out. */
    private boolean pure;
    private int signal;

    /** Client only. */
    public final LerpedFloat gauge = LerpedFloat.linear().chase(0, 0.1, Chaser.EXP);

    public DivertorPortBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        setLazyTickRate(20);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide) {
            gauge.updateChaseTarget((float) wear);
            gauge.tickChaser();
        }
    }

    /**
     * Puts a new tile in the divertors.
     *
     * @return false if there is none left, or no room for the used one
     */
    public boolean useTile() {
        ItemStack stock = items.getStackInSlot(TILES);
        ItemStack waste = items.getStackInSlot(WASTE);
        if (stock.isEmpty() || waste.getCount() >= CFItems.ACTIVATED_TILE.asStack().getMaxStackSize())
            return false;
        items.setStackInSlot(TILES, stock.copyWithCount(stock.getCount() - 1));
        items.setStackInSlot(WASTE, CFItems.ACTIVATED_TILE.asStack(waste.getCount() + 1));
        return true;
    }

    /** Called every tick by the controller. */
    void show(double wear, boolean pure) {
        if (this.wear == wear && this.pure == pure)
            return;
        this.wear = wear;
        this.pure = pure;
        unsynced = true;
        setChanged();
        int signal = Mth.ceil(wear * 15);
        if (signal != this.signal) {
            this.signal = signal;
            level.updateNeighbourForOutputSignal(worldPosition, getBlockState().getBlock());
        }
    }

    public double getWear() {
        return wear;
    }

    /** 0 to 15, 15 when the divertors are worn out. */
    int getWearSignal() {
        return Mth.ceil(wear * 15);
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
        if (unsynced && !level.isClientSide) {
            unsynced = false;
            sendData();
        }
    }

    @Override
    public void destroy() {
        super.destroy();
        for (int slot = 0; slot < items.getSlots(); slot++)
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(), items.getStackInSlot(slot));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        int stock = items.getStackInSlot(TILES).getCount();
        CFLang.translate("divertor.title").forGoggles(tooltip);
        if (pure) {
            CFLang.translate("divertor.pure").style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        } else {
            CFLang.translate("divertor.wear", (int) (wear * 100))
                    .style(wear >= 1 ? ChatFormatting.RED : wear > ReactorControllerBlockEntity.REPAIR_AT ? ChatFormatting.GOLD : ChatFormatting.GREEN)
                    .forGoggles(tooltip, 1);
            CFLang.translate("divertor.stock", stock).style(stock == 0 ? ChatFormatting.GOLD : ChatFormatting.GRAY).forGoggles(tooltip, 1);
        }
        int waste = items.getStackInSlot(WASTE).getCount();
        if (waste > 0)
            CFLang.translate("divertor.waste", waste).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        containedFluidTooltip(tooltip, isPlayerSneaking, helium);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Items", items.serializeNBT(registries));
        tag.put("Helium", helium.write(registries));
        tag.putDouble("Wear", wear);
        tag.putBoolean("Pure", pure);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        items.deserializeNBT(registries, tag.getCompound("Items"));
        helium.read(registries, tag, "Helium");
        wear = tag.getDouble("Wear");
        pure = tag.getBoolean("Pure");
        super.read(tag, registries, clientPacket);
    }
}
