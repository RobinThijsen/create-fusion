package io.github.robinthijsen.createfusion.reactor;

import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.world.level.block.entity.BlockEntityType;

public class FusionTurbineBlock extends ReactorPortBlock implements IBE<FusionTurbineBlockEntity> {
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
