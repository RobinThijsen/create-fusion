package io.github.robinthijsen.createfusion.material;

import java.util.List;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import io.github.robinthijsen.createfusion.registry.CFItems;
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
import net.neoforged.neoforge.items.ItemStackHandler;

/** Pulls copper sheets through a die to make wire. The faster it spins, the faster it works. */
public class WireDrawerBlockEntity extends KineticBlockEntity {
    public static final int WIRES_PER_SHEET = 8;
    /** Work for one sheet, in RPM times ticks: 2 seconds at 64 RPM. */
    private static final float WORK = 64 * 40;
    private static final int SHEETS = 0;
    private static final int WIRES = 1;

    /** Takes copper sheets, gives wire. */
    public final ItemStackHandler items = new ItemStackHandler(2) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return slot == SHEETS && stack.is(CFTags.COPPER_SHEETS);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return slot == WIRES ? super.extractItem(slot, amount, simulate) : ItemStack.EMPTY;
        }

        @Override
        protected void onContentsChanged(int slot) {
            notifyUpdate();
        }
    };
    private float progress;

    public WireDrawerBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void tick() {
        super.tick();
        if (level.isClientSide || getSpeed() == 0)
            return;
        int wires = items.getStackInSlot(WIRES).getCount();
        if (items.getStackInSlot(SHEETS).isEmpty()
                || wires + WIRES_PER_SHEET > CFItems.COPPER_WIRE.asStack().getMaxStackSize()) {
            progress = 0;
            return;
        }
        progress += Math.abs(getSpeed());
        if (progress < WORK)
            return;
        progress = 0;
        ItemStack sheets = items.getStackInSlot(SHEETS);
        items.setStackInSlot(SHEETS, sheets.copyWithCount(sheets.getCount() - 1));
        items.setStackInSlot(WIRES, CFItems.COPPER_WIRE.asStack(wires + WIRES_PER_SHEET));
    }

    @Override
    public void destroy() {
        super.destroy();
        for (int slot = 0; slot < items.getSlots(); slot++)
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    items.getStackInSlot(slot));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        super.addToGoggleTooltip(tooltip, isPlayerSneaking);
        CFLang.translate("wire_drawer.sheets", items.getStackInSlot(SHEETS).getCount())
                .style(ChatFormatting.GRAY).forGoggles(tooltip);
        CFLang.translate("wire_drawer.wires", items.getStackInSlot(WIRES).getCount())
                .style(ChatFormatting.GOLD).forGoggles(tooltip);
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Items", items.serializeNBT(registries));
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        items.deserializeNBT(registries, tag.getCompound("Items"));
        super.read(tag, registries, clientPacket);
    }
}
