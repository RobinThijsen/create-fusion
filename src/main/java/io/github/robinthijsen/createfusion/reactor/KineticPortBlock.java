package io.github.robinthijsen.createfusion.reactor;

import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Magnetic coil or plasma heater. */
public class KineticPortBlock extends FrontShaftBlock implements IBE<KineticPortBlockEntity> {
    public KineticPortBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<KineticPortBlockEntity> getBlockEntityClass() {
        return KineticPortBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends KineticPortBlockEntity> getBlockEntityType() {
        return CFBlockEntities.KINETIC_PORT.get();
    }
}
