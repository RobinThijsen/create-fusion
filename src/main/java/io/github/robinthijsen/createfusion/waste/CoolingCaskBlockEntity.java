package io.github.robinthijsen.createfusion.waste;

import java.util.List;

import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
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

/** Holds activated items, each in its own slot, until they can be handled safely. */
public class CoolingCaskBlockEntity extends SmartBlockEntity implements IHaveGoggleInformation {
    public static final int SLOTS = 9;

    /** Takes activated items only, and gives them back only once they have cooled down. */
    public final ItemStackHandler items = new ItemStackHandler(SLOTS) {
        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(CFTags.RADIOACTIVE);
        }

        @Override
        public int getSlotLimit(int slot) {
            return 1;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return getStackInSlot(slot).is(CFTags.RADIOACTIVE) ? ItemStack.EMPTY : super.extractItem(slot, amount, simulate);
        }

        @Override
        protected void onContentsChanged(int slot) {
            notifyUpdate();
        }
    };

    /** Ticks spent in the cask by the item of each slot. */
    private int[] ages = new int[SLOTS];

    public CoolingCaskBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Override
    public void tick() {
        super.tick();
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (!stack.is(CFTags.RADIOACTIVE)) {
                ages[slot] = 0;
                continue;
            }
            ages[slot]++;
            // The client only counts, for the goggles
            if (level.isClientSide)
                continue;
            setChanged();
            if (ages[slot] >= coolingTicks()) {
                ages[slot] = 0;
                items.setStackInSlot(slot, cooled(stack));
            }
        }
    }

    private static int coolingTicks() {
        return CFConfig.COOLING_TIME.get() * 20;
    }

    private static ItemStack cooled(ItemStack stack) {
        boolean wall = CFBlocks.ACTIVATED_TUNGSTEN_CASING.isIn(stack);
        return CFItems.SPENT_TILE.asStack(wall ? 2 : 1);
    }

    @Override
    public void destroy() {
        super.destroy();
        for (int slot = 0; slot < SLOTS; slot++)
            Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                    items.getStackInSlot(slot));
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        int cooling = 0;
        int ready = 0;
        int oldest = 0;
        for (int slot = 0; slot < SLOTS; slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            if (stack.is(CFTags.RADIOACTIVE)) {
                cooling++;
                oldest = Math.max(oldest, ages[slot]);
            } else if (!stack.isEmpty()) {
                ready++;
            }
        }
        CFLang.translate("cask.title").forGoggles(tooltip);
        CFLang.translate("cask.cooling", cooling, SLOTS).style(ChatFormatting.GOLD).forGoggles(tooltip, 1);
        CFLang.translate("cask.ready", ready).style(ChatFormatting.GREEN).forGoggles(tooltip, 1);
        if (cooling > 0) {
            int seconds = Math.max(0, coolingTicks() - oldest) / 20;
            CFLang.translate("cask.next", String.format("%d:%02d", seconds / 60, seconds % 60))
                    .style(ChatFormatting.GRAY).forGoggles(tooltip, 1);
        }
        return true;
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        tag.put("Items", items.serializeNBT(registries));
        tag.putIntArray("Ages", ages);
        super.write(tag, registries, clientPacket);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        items.deserializeNBT(registries, tag.getCompound("Items"));
        int[] saved = tag.getIntArray("Ages");
        ages = saved.length == SLOTS ? saved : new int[SLOTS];
        super.read(tag, registries, clientPacket);
    }
}
