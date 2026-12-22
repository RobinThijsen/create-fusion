package io.github.robinthijsen.createfusion.cold;

import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.tank.CollectingTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;

/** Insulated tank that keeps helium liquid, under the liquefiers that fill it. */
public class CryostatBlockEntity extends CollectingTankBlockEntity {
    public CryostatBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, "cryostat");
    }

    @Override
    protected FluidStack outputFluid(int amount) {
        return CFFluids.stack(CFFluids.LIQUID_HELIUM, amount);
    }

    @Override
    protected boolean hasMachine() {
        return level.getBlockEntity(worldPosition.above()) instanceof HeliumLiquefierBlockEntity;
    }
}
