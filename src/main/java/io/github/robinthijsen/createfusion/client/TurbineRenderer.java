package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the rotor when Flywheel is not available. */
public class TurbineRenderer extends KineticBlockEntityRenderer<FusionTurbineBlockEntity> {
    public TurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    /** Compared to the shaft. Without a block in the middle, a small gear drives the shaft, the other way round. */
    static float rotorSpeed(int width) {
        return width == 2 ? -0.4F : 1;
    }

    @Override
    protected void renderSafe(FusionTurbineBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        FusionTurbineBlockEntity controller = be.getControllerBE();
        if (VisualizationManager.supportsVisualization(be.getLevel()) || !be.isOutput() || controller == null)
            return;
        BlockState state = be.getBlockState();
        VertexConsumer solid = buffer.getBuffer(RenderType.solid());
        float angle = getAngleForBe(be, be.getBlockPos(), Axis.Y);
        int width = controller.getWidth();
        if (width == 2)
            kineticRotationTransform(CachedBuffers.partial(CFPartialModels.TURBINE_PINION, state), be, Axis.Y, angle, light)
                    .renderInto(ms, solid);

        BlockPos corner = controller.getBlockPos().subtract(be.getBlockPos());
        float middle = (width - 1) / 2F;
        ms.pushPose();
        ms.translate(corner.getX() + middle, 0, corner.getZ() + middle);
        kineticRotationTransform(CachedBuffers.partial(CFPartialModels.turbineRotor(width), state), be, Axis.Y,
                angle * rotorSpeed(width), light).renderInto(ms, solid);
        ms.popPose();
    }
}
