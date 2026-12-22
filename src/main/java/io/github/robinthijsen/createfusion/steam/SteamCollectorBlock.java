package io.github.robinthijsen.createfusion.steam;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.fuel.FluidInteraction;
import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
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

/** Goes on top of a turbine, and turns its steam back into water. The ones side by side work as one. */
public class SteamCollectorBlock extends Block implements IBE<SteamCollectorBlockEntity>, IWrenchable {
    public SteamCollectorBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        return onBlockEntityUseItemOn(level, pos, collector -> FluidInteraction.use(collector, stack, level, player, hand));
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<SteamCollectorBlockEntity> getBlockEntityClass() {
        return SteamCollectorBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SteamCollectorBlockEntity> getBlockEntityType() {
        return CFBlockEntities.STEAM_COLLECTOR.get();
    }
}
