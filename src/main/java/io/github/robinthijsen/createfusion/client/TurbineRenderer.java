package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import io.github.robinthijsen.createfusion.steam.FusionTurbineBlock;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the rotor and the shaft when Flywheel is not available. */
public class TurbineRenderer extends KineticBlockEntityRenderer<FusionTurbineBlockEntity> {
    /** The gear on the shaft is smaller than the one on the rotor. */
    static final float ROTOR_SPEED = 0.6F;

    public TurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(FusionTurbineBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel()))
            return;
        BlockState state = be.getBlockState();
        VertexConsumer solid = buffer.getBuffer(RenderType.solid());
        Axis axis = state.getValue(FusionTurbineBlock.HORIZONTAL_AXIS);
        kineticRotationTransform(CachedBuffers.partialFacing(CFPartialModels.TURBINE_SHAFT, state,
                Direction.get(Direction.AxisDirection.POSITIVE, axis)), be, axis,
                getAngleForBe(be, be.getBlockPos(), axis), light).renderInto(ms, solid);
        kineticRotationTransform(CachedBuffers.partial(CFPartialModels.TURBINE_ROTOR, state), be, Axis.Y,
                getAngleForBe(be, be.getBlockPos(), Axis.Y) * ROTOR_SPEED, light).renderInto(ms, solid);
    }
}
