package io.github.robinthijsen.createfusion.material;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import io.github.robinthijsen.createfusion.waste.ItemInteraction;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Works like a mechanical saw: items go over it, from belt to belt, across the shaft. */
public class WireDrawerBlock extends HorizontalAxisKineticBlock implements IBE<WireDrawerBlockEntity> {
    private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

    public WireDrawerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (!WireDrawerBlockEntity.canDraw(stack))
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        return onBlockEntityUseItemOn(level, pos, be -> ItemInteraction.insert(be.inventory, stack, level, player, hand));
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
                                               BlockHitResult hit) {
        return onBlockEntityUse(level, pos, be -> be.takeAll(player));
    }

    /** Items can also be thrown on it. */
    @Override
    public void updateEntityAfterFallOn(BlockGetter level, Entity entity) {
        super.updateEntityAfterFallOn(level, entity);
        if (entity instanceof ItemEntity item && !entity.level().isClientSide)
            withBlockEntityDo(level, entity.blockPosition(), be -> be.catchItem(item));
    }

    @Override
    public Class<WireDrawerBlockEntity> getBlockEntityClass() {
        return WireDrawerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends WireDrawerBlockEntity> getBlockEntityType() {
        return CFBlockEntities.WIRE_DRAWER.get();
    }
}
