package io.github.robinthijsen.createfusion.reactor;

import org.jetbrains.annotations.Nullable;

import io.github.robinthijsen.createfusion.reactor.TokamakShape.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Lets pumps bring liquid helium to the magnets, and take the gas back, through any superconducting coil. */
public class SuperconductingCoilBlockEntity extends ReactorAccessBlockEntity {
    public SuperconductingCoilBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected @Nullable IFluidHandler reach(ReactorControllerBlockEntity reactor) {
        return reactor.isSuperconducting()
                && reactor.has(worldPosition, Part.TOROIDAL_COIL, Part.POLOIDAL_COIL, Part.SOLENOID) ? reactor.helium : null;
    }
}
