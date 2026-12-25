package io.github.robinthijsen.createfusion.steam;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.fuel.FluidInteraction;
import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Goes under Create's fluid tanks, like blaze burners, and heats them with the hot water of the reactor. */
public class HeatExchangerBlock extends Block implements IBE<HeatExchangerBlockEntity>, IWrenchable {
    public HeatExchangerBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, exchanger -> FluidInteraction.use(exchanger, stack, level, player, hand));
    }

    /** Not what is between two exchangers. */
    @Override
    protected boolean skipRendering(BlockState state, BlockState other, Direction side) {
        return other.is(this) || super.skipRendering(state, other, side);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        IBE.onRemove(state, level, pos, newState);
        // The engines on this tank lose their heat
        if (!state.is(newState.getBlock()))
            FluidTankBlock.updateBoilerState(state, level, pos.above());
    }

    @Override
    public Class<HeatExchangerBlockEntity> getBlockEntityClass() {
        return HeatExchangerBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HeatExchangerBlockEntity> getBlockEntityType() {
        return CFBlockEntities.HEAT_EXCHANGER.get();
    }
}
