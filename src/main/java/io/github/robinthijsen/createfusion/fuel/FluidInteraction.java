package io.github.robinthijsen.createfusion.fuel;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class FluidInteraction {
    /** Empties the bucket held by the player into the machine, or fills it from the machine. */
    public static ItemInteractionResult use(SmartBlockEntity machine, ItemStack stack, Level level, Player player,
                                            InteractionHand hand) {
        if (!stack.isEmpty() && (FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, machine)
                || FluidHelper.tryFillItemFromBE(level, player, hand, stack, machine)))
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }
}
