package io.github.robinthijsen.createfusion.cold;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Goes under helium liquefiers. The ones side by side work as one. */
public class CryostatBlock extends Block implements IBE<CryostatBlockEntity>, IWrenchable {
    public CryostatBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moving) {
        IBE.onRemove(state, level, pos, newState);
    }

    @Override
    public Class<CryostatBlockEntity> getBlockEntityClass() {
        return CryostatBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends CryostatBlockEntity> getBlockEntityType() {
        return CFBlockEntities.CRYOSTAT.get();
    }
}
