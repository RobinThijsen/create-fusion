package io.github.robinthijsen.createfusion.reactor;

import org.jetbrains.annotations.Nullable;

import io.github.robinthijsen.createfusion.reactor.TokamakShape.Part;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;

/** Lets pumps bring water and fuel to the reactor, and take the hot water, through any of its walls. */
public class TungstenCasingBlockEntity extends ReactorAccessBlockEntity {
    public TungstenCasingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    protected @Nullable IFluidHandler reach(ReactorControllerBlockEntity reactor) {
        return reactor.has(worldPosition, Part.VESSEL, Part.BELT) ? reactor.water : null;
    }
}
