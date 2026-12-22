package io.github.robinthijsen.createfusion.reactor;

import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Piece of a magnet that liquid helium flows through. */
public class SuperconductingCoilBlock extends RotatedPillarBlock implements IBE<SuperconductingCoilBlockEntity> {
    public SuperconductingCoilBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<SuperconductingCoilBlockEntity> getBlockEntityClass() {
        return SuperconductingCoilBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends SuperconductingCoilBlockEntity> getBlockEntityType() {
        return CFBlockEntities.SUPERCONDUCTING_COIL.get();
    }
}
