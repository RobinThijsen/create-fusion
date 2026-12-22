package io.github.robinthijsen.createfusion.client;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import io.github.robinthijsen.createfusion.reactor.FusionTurbineBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the rotor when Flywheel is not available. */
public class TurbineRenderer extends KineticBlockEntityRenderer<FusionTurbineBlockEntity> {
    public TurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(FusionTurbineBlockEntity be, BlockState state) {
        return CachedBuffers.partialFacing(CFPartialModels.TURBINE_ROTOR, state);
    }
}
