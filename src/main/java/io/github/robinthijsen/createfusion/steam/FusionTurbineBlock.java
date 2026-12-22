package io.github.robinthijsen.createfusion.steam;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Stands on a boiler. Its rotor is upright, and a bevel gear sends the rotation out through two sides. */
public class FusionTurbineBlock extends HorizontalAxisKineticBlock implements IBE<FusionTurbineBlockEntity> {
    public FusionTurbineBlock(Properties properties) {
        super(properties);
    }

    /** Without a collector on top, the steam gets away. */
    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!(level.getBlockEntity(pos) instanceof FusionTurbineBlockEntity turbine) || !turbine.isVenting()
                || !level.getBlockState(pos.above()).isAir())
            return;
        for (int i = 0; i < 3; i++)
            level.addParticle(ParticleTypes.CLOUD, pos.getX() + random.nextDouble(), pos.getY() + 1.05,
                    pos.getZ() + random.nextDouble(), 0, 0.12, 0);
    }

    @Override
    public Class<FusionTurbineBlockEntity> getBlockEntityClass() {
        return FusionTurbineBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends FusionTurbineBlockEntity> getBlockEntityType() {
        return CFBlockEntities.FUSION_TURBINE.get();
    }
}
