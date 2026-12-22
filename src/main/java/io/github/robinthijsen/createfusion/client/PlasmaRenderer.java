package io.github.robinthijsen.createfusion.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.TokamakShape;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Draws the plasma: a glowing ring that follows the chamber, in a few layers that add up. */
public class PlasmaRenderer extends SafeBlockEntityRenderer<ReactorControllerBlockEntity> {
    private static final int STEPS = 72;
    private static final int FACETS = 14;

    public PlasmaRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(ReactorControllerBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        if (!be.hasVisiblePlasma())
            return;
        float heat = be.heat.getValue(partialTicks);
        float strain = be.strain.getValue(partialTicks);
        TokamakShape shape = be.getSize().shape;
        // Thinner than the chamber, and even more so when there is little fuel
        float size = 0.6F + 0.4F * be.fill.getValue(partialTicks);
        float width = (float) shape.halfWidth * size;
        float height = (float) shape.halfHeight * size;
        float ring = (float) shape.majorRadius;
        // Wraps around, so that the angles below stay precise. A multiple of the periods, to avoid a jump.
        float time = AnimationTickHolder.getTicks(be.getLevel()) % 7200 + partialTicks;

        // Dim purple when it lights up, pink then nearly white when it burns, orange when it is about to collapse
        float red = Mth.lerp(strain, Mth.lerp(heat, 0.55F, 1), 1);
        float green = Mth.lerp(strain, Mth.lerp(heat, 0.2F, 0.5F), 0.35F);
        float blue = Mth.lerp(strain, 1, 0.15F);
        float strength = Mth.clamp(heat * 2, 0, 1);

        BlockPos offset = be.center().subtract(be.getBlockPos());
        ms.pushPose();
        ms.translate(offset.getX() + 0.5, offset.getY() + 0.5, offset.getZ() + 0.5);
        Matrix4f pose = ms.last().pose();
        VertexConsumer consumer = buffer.getBuffer(RenderType.lightning());
        // From the inside out: each layer shows through the next ones
        tube(consumer, pose, ring, width * 0.4F, height * 0.4F, time, strain, Mth.lerp(0.7F, red, 1), Mth.lerp(0.7F, green, 1),
                Mth.lerp(0.7F, blue, 1), strength * 0.9F);
        tube(consumer, pose, ring, width * 0.7F, height * 0.7F, time, strain, red, green, blue, strength * 0.5F);
        tube(consumer, pose, ring, width, height, time, strain, red, green * 0.7F, blue, strength * 0.35F);
        ms.popPose();
    }

    private static void tube(VertexConsumer consumer, Matrix4f pose, float ring, float width, float height,
                             float time, float strain, float red, float green, float blue, float alpha) {
        for (int step = 0; step < STEPS; step++) {
            for (int facet = 0; facet < FACETS; facet++) {
                vertex(consumer, pose, step, facet, ring, width, height, time, strain, red, green, blue, alpha);
                vertex(consumer, pose, step + 1, facet, ring, width, height, time, strain, red, green, blue, alpha);
                vertex(consumer, pose, step + 1, facet + 1, ring, width, height, time, strain, red, green, blue, alpha);
                vertex(consumer, pose, step, facet + 1, ring, width, height, time, strain, red, green, blue, alpha);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, int step, int facet, float ring, float width,
                               float height, float time, float strain, float red, float green, float blue, float alpha) {
        float around = Mth.TWO_PI * (step % STEPS) / STEPS;
        float angle = Mth.TWO_PI * (facet % FACETS) / FACETS;

        // Bright strands that wind around the tube and run along it
        float strand = 0.65F + 0.35F * Mth.sin(2 * angle + 9 * around - time * Mth.TWO_PI / 40);
        // Under strain, the tube writhes
        float sway = strain * 0.15F * width;
        float side = sway * Mth.sin(5 * around + time * Mth.TWO_PI / 15);
        float lift = sway * Mth.sin(4 * around - time * Mth.TWO_PI / 12);

        float distance = ring + side + width * Mth.cos(angle);
        consumer.addVertex(pose, distance * Mth.cos(around), lift + height * Mth.sin(angle), distance * Mth.sin(around))
                .setColor(red, green, blue, alpha * strand);
    }

    @Override
    public AABB getRenderBoundingBox(ReactorControllerBlockEntity be) {
        return new AABB(be.center()).inflate(be.getSize().shape.reach);
    }

    /** The plasma can be in sight when the controller is not. */
    @Override
    public boolean shouldRenderOffScreen(ReactorControllerBlockEntity be) {
        return true;
    }

    @Override
    public int getViewDistance() {
        return 128;
    }
}
