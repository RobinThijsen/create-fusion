package io.github.robinthijsen.createfusion.reactor;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.fuel.FluidInteraction;
import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import io.github.robinthijsen.createfusion.registry.CFTags;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class BreedingBlanketBlock extends Block implements IBE<BreedingBlanketBlockEntity>, IWrenchable {
    public BreedingBlanketBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, blanket -> {
            if (!stack.is(CFTags.LITHIUM_DUSTS))
                return FluidInteraction.use(blanket, stack, level, player, hand);
            if (!level.isClientSide) {
                ItemStack rest = blanket.lithium.insertItem(0, stack.copy(), false);
                if (!player.hasInfiniteMaterials())
                    player.setItemInHand(hand, rest);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<BreedingBlanketBlockEntity> getBlockEntityClass() {
        return BreedingBlanketBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends BreedingBlanketBlockEntity> getBlockEntityType() {
        return CFBlockEntities.BREEDING_BLANKET.get();
    }
}
