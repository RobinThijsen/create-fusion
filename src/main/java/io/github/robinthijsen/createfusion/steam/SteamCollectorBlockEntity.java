package io.github.robinthijsen.createfusion.steam;

import io.github.robinthijsen.createfusion.tank.CollectingTankBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Turns the steam that leaves the turbine below back into water, for the reactor. What does not fit is lost. */
public class SteamCollectorBlockEntity extends CollectingTankBlockEntity {
    public SteamCollectorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state, "collector");
    }

    @Override
    protected FluidStack fluid(int amount) {
        return new FluidStack(Fluids.WATER, amount);
    }

    @Override
    protected boolean hasMachine() {
        return level.getBlockEntity(worldPosition.below()) instanceof FusionTurbineBlockEntity;
    }
}
