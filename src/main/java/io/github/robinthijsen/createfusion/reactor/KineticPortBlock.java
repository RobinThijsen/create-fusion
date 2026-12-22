package io.github.robinthijsen.createfusion.reactor;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Magnetic coil or plasma heater. */
public class KineticPortBlock extends ReactorPortBlock implements IBE<KineticBlockEntity> {
    public KineticPortBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<KineticBlockEntity> getBlockEntityClass() {
        return KineticBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
        return CFBlockEntities.KINETIC_PORT.get();
    }
}
