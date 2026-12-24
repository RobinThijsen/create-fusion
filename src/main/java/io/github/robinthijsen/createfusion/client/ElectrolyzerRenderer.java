package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.ShaftRenderer;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.robinthijsen.createfusion.fuel.ElectrolyzerBlockEntity;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** The winch of the electrolyzer, and the electrodes that hang from it. */
public class ElectrolyzerRenderer extends ShaftRenderer<ElectrolyzerBlockEntity> {
    /** How far the electrodes go down, in blocks. */
    private static final float TRAVEL = 15.5F / 16;
    private static final float DRUM_RADIUS = 1.6F / 16;
    /** From the middle of the block to the axis of the drums, and to the wires on their inner side. */
    private static final float DRUM_SIDE = 4F / 16;
    private static final float WIRE_SIDE = 2.4F / 16;
    /** From the axis of the drums to the electrodes, when they are up. */
    private static final float WIRE_LENGTH = 11.25F / 16;

    public ElectrolyzerRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(ElectrolyzerBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
        float travel = be.getDepth(partialTicks) * TRAVEL;
        int lightBelow = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().below());
        VertexConsumer solid = buffer.getBuffer(RenderType.solid());
        ms.pushPose();
        ms.translate(0.5F, 0.5F, 0.5F);
        // The models are along z
        if (KineticBlockEntityRenderer.getRotationAxisOf(be) == Direction.Axis.X)
            ms.mulPose(Axis.YP.rotationDegrees(90));
        for (int side = -1; side <= 1; side += 2) {
            boolean copper = side < 0;
            // The drums turn opposite ways, so that both wires come down between them
            ms.pushPose();
            ms.translate(side * DRUM_SIDE, 0, 0);
            ms.mulPose(Axis.ZP.rotation(side * travel / DRUM_RADIUS));
            draw(be, CFPartialModels.ELECTROLYZER_DRUM, ms, solid, light);
            ms.popPose();

            float length = WIRE_LENGTH + travel;
            ms.pushPose();
            ms.translate(side * WIRE_SIDE, -length / 2, 0);
            ms.scale(1, length, 1);
            draw(be, copper ? CFPartialModels.COPPER_WIRE : CFPartialModels.STEEL_WIRE, ms, solid, lightBelow);
            ms.popPose();

            ms.pushPose();
            ms.translate(0, -travel, 0);
            draw(be, copper ? CFPartialModels.COPPER_ELECTRODE : CFPartialModels.STEEL_ELECTRODE, ms, solid, lightBelow);
            ms.popPose();
        }
        ms.popPose();
    }

    private static void draw(ElectrolyzerBlockEntity be, PartialModel model, PoseStack ms, VertexConsumer buffer, int light) {
        ms.translate(-0.5F, -0.5F, -0.5F);
        CachedBuffers.partial(model, be.getBlockState()).light(light).renderInto(ms, buffer);
    }
}
