package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import io.github.robinthijsen.createfusion.steam.FusionTurbineBlockEntity;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the propeller when Flywheel is not available. */
public class TurbineRenderer extends KineticBlockEntityRenderer<FusionTurbineBlockEntity> {
    public TurbineRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    /** Compared to the shaft. Without a block in the middle, a pinion of 8 teeth drives the shaft, from the 20 teeth of the propeller. */
    static float rotorSpeed(int width) {
        return width == 2 ? -0.4F : 1;
    }

    @Override
    protected void renderSafe(FusionTurbineBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        if (VisualizationManager.supportsVisualization(be.getLevel()) || !be.isController())
            return;
        BlockState state = be.getBlockState();
        VertexConsumer solid = buffer.getBuffer(RenderType.solid());
        int width = be.getWidth();
        float angle = AnimationTickHolder.getRenderTime(be.getLevel()) * be.getShaftSpeed() * 0.3F * Mth.DEG_TO_RAD;
        FusionTurbineBlockEntity output = be.output();
        if (width == 2 && output != null) {
            BlockPos offset = output.getBlockPos().subtract(be.getBlockPos());
            ms.pushPose();
            ms.translate(offset.getX(), 0, offset.getZ());
            kineticRotationTransform(CachedBuffers.partial(CFPartialModels.TURBINE_PINION, state), be, Axis.Y, angle, light)
                    .renderInto(ms, solid);
            ms.popPose();
        }

        float middle = (width - 1) / 2F;
        ms.pushPose();
        ms.translate(middle, 0, middle);
        CachedBuffers.partial(CFPartialModels.turbineSupport(width), state).light(light).renderInto(ms, solid);
        kineticRotationTransform(CachedBuffers.partial(CFPartialModels.turbineRotor(width), state), be, Axis.Y,
                angle * rotorSpeed(width), light).renderInto(ms, solid);
        ms.popPose();
    }
}
