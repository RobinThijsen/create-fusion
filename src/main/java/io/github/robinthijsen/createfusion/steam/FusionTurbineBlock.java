package io.github.robinthijsen.createfusion.steam;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Stands on a boiler. Its rotor is upright, and a bevel gear sends the rotation out through two sides. */
public class FusionTurbineBlock extends HorizontalAxisKineticBlock implements IBE<FusionTurbineBlockEntity> {
    public FusionTurbineBlock(Properties properties) {
        super(properties);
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
