package io.github.robinthijsen.createfusion.cold;

import com.simibubi.create.content.kinetics.base.HorizontalAxisKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import net.minecraft.world.level.block.entity.BlockEntityType;

/** Stands on a cryostat. Its shaft goes through, so that the next one can use it too. */
public class HeliumLiquefierBlock extends HorizontalAxisKineticBlock implements IBE<HeliumLiquefierBlockEntity> {
    public HeliumLiquefierBlock(Properties properties) {
        super(properties);
    }

    @Override
    public Class<HeliumLiquefierBlockEntity> getBlockEntityClass() {
        return HeliumLiquefierBlockEntity.class;
    }

    @Override
    public BlockEntityType<? extends HeliumLiquefierBlockEntity> getBlockEntityType() {
        return CFBlockEntities.HELIUM_LIQUEFIER.get();
    }
}
