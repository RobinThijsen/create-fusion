package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import io.github.robinthijsen.createfusion.reactor.DivertorPortBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** The needles of the gauge, one on each side. */
public class DivertorGaugeRenderer extends SafeBlockEntityRenderer<DivertorPortBlockEntity> {
    /** From one end of the scale to the other, in degrees. */
    private static final float SCALE = 180;
    /** Height of the middle of the dial. */
    private static final float PIVOT = 6 / 16F;

    public DivertorGaugeRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(DivertorPortBlockEntity port, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        float angle = SCALE * (0.5F - port.gauge.getValue(partialTicks));
        for (Direction side : Direction.Plane.HORIZONTAL) {
            // The block itself is opaque: the light is in front of it
            int sideLight = LevelRenderer.getLightColor(port.getLevel(), port.getBlockPos().relative(side));
            CachedBuffers.partial(CFPartialModels.DIVERTOR_NEEDLE, port.getBlockState())
                    .rotateCentered((float) Math.toRadians(-side.toYRot()), Direction.UP)
                    .translate(0.5F, PIVOT, 0)
                    .rotateZDegrees(angle)
                    .translate(-0.5F, -PIVOT, 0)
                    .light(sideLight)
                    .renderInto(ms, buffer.getBuffer(RenderType.solid()));
        }
    }
}
