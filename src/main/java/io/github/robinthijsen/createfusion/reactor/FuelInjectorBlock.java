package io.github.robinthijsen.createfusion.reactor;

import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import io.github.robinthijsen.createfusion.registry.CFItems;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

public class FuelInjectorBlock extends ReactorPortBlock implements IBE<FuelInjectorBlockEntity> {
    public FuelInjectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!CFItems.FUEL_CAPSULE.isIn(stack))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return onBlockEntityUseItemOn(level, pos, injector -> {
            if (!level.isClientSide) {
                ItemStack rest = injector.capsules.insertItem(0, stack.copy(), false);
                if (!player.hasInfiniteMaterials())
                    player.setItemInHand(hand, rest);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        });
    }

    @Override
    public Class<FuelInjectorBlockEntity> getBlockEntityClass() {
        return FuelInjectorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FuelInjectorBlockEntity> getBlockEntityType() {
        return CFBlockEntities.FUEL_INJECTOR.get();
    }
}
