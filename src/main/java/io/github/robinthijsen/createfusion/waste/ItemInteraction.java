package io.github.robinthijsen.createfusion.waste;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

/** Loading and unloading machines by hand. */
public class ItemInteraction {
    /** Puts what the player holds into the machine, if it takes it. */
    public static ItemInteractionResult insert(IItemHandler machine, ItemStack stack, Level level, Player player,
                                               InteractionHand hand) {
        if (stack.isEmpty() || ItemHandlerHelper.insertItem(machine, stack.copy(), true).getCount() == stack.getCount())
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        if (!level.isClientSide) {
            ItemStack rest = ItemHandlerHelper.insertItem(machine, stack.copy(), false);
            if (!player.hasInfiniteMaterials())
                player.setItemInHand(hand, rest);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Gives the player everything the machine lets go of. */
    public static InteractionResult takeOutput(IItemHandler machine, Level level, Player player) {
        boolean taken = false;
        for (int slot = 0; slot < machine.getSlots(); slot++) {
            ItemStack output = machine.extractItem(slot, 64, level.isClientSide);
            if (output.isEmpty())
                continue;
            taken = true;
            if (!level.isClientSide)
                ItemHandlerHelper.giveItemToPlayer(player, output);
        }
        return taken ? InteractionResult.sidedSuccess(level.isClientSide) : InteractionResult.PASS;
    }
}
