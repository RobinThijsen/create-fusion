package io.github.robinthijsen.createfusion.client;

import org.joml.Matrix4f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

/** Draws the plasma: a glowing tube that follows the chamber, in a few layers that add up. */
public class PlasmaRenderer extends SafeBlockEntityRenderer<ReactorControllerBlockEntity> {
    /** Distance from the center of the reactor to the middle of the chamber. */
    private static final float RING = 2;
    private static final float CORNER_RADIUS = 0.6F;
    private static final int CORNER_STEPS = 5;
    private static final int SIDE_STEPS = 7;
    private static final int STEPS = 4 * (CORNER_STEPS + SIDE_STEPS);
    private static final int FACETS = 12;

    /** Points of the ring: x, z, then the horizontal direction pointing out of it. */
    private static final float[][] PATH = new float[STEPS][];

    static {
        int step = 0;
        float inner = RING - CORNER_RADIUS;
        for (int side = 0; side < 4; side++) {
            float turn = side * Mth.HALF_PI;
            // The side facing "turn", then the corner that follows
            for (int i = 0; i < SIDE_STEPS; i++)
                PATH[step++] = point(turn, RING, Mth.lerp((float) i / SIDE_STEPS, -inner, inner), 0);
            for (int i = 0; i < CORNER_STEPS; i++) {
                float angle = Mth.HALF_PI * i / CORNER_STEPS;
                PATH[step++] = point(turn, inner + CORNER_RADIUS * Mth.cos(angle),
                        inner + CORNER_RADIUS * Mth.sin(angle), angle);
            }
        }
    }

    public PlasmaRenderer(BlockEntityRendererProvider.Context context) {}

    private static float[] point(float turn, float forward, float along, float angle) {
        float cos = Mth.cos(turn);
        float sin = Mth.sin(turn);
        return new float[] {forward * cos - along * sin, -(forward * sin + along * cos),
                Mth.cos(turn + angle), -Mth.sin(turn + angle)};
    }

    @Override
    protected void renderSafe(ReactorControllerBlockEntity be, float partialTicks, PoseStack ms,
                              MultiBufferSource buffer, int light, int overlay) {
        if (!be.hasVisiblePlasma())
            return;
        float heat = be.heat.getValue(partialTicks);
        float strain = be.strain.getValue(partialTicks);
        float radius = 0.2F + 0.22F * be.fill.getValue(partialTicks);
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
        tube(consumer, pose, radius * 0.4F, time, strain, Mth.lerp(0.7F, red, 1), Mth.lerp(0.7F, green, 1),
                Mth.lerp(0.7F, blue, 1), strength * 0.9F);
        tube(consumer, pose, radius * 0.7F, time, strain, red, green, blue, strength * 0.5F);
        tube(consumer, pose, radius, time, strain, red, green * 0.7F, blue, strength * 0.35F);
        ms.popPose();
    }

    private static void tube(VertexConsumer consumer, Matrix4f pose, float radius, float time, float strain,
                             float red, float green, float blue, float alpha) {
        for (int step = 0; step < STEPS; step++) {
            for (int facet = 0; facet < FACETS; facet++) {
                vertex(consumer, pose, step, facet, radius, time, strain, red, green, blue, alpha);
                vertex(consumer, pose, step + 1, facet, radius, time, strain, red, green, blue, alpha);
                vertex(consumer, pose, step + 1, facet + 1, radius, time, strain, red, green, blue, alpha);
                vertex(consumer, pose, step, facet + 1, radius, time, strain, red, green, blue, alpha);
            }
        }
    }

    private static void vertex(VertexConsumer consumer, Matrix4f pose, int step, int facet, float radius, float time,
                               float strain, float red, float green, float blue, float alpha) {
        float[] point = PATH[step % STEPS];
        float around = Mth.TWO_PI * (step % STEPS) / STEPS;
        float angle = Mth.TWO_PI * (facet % FACETS) / FACETS;

        // Bright strands that wind around the tube and run along it
        float strand = 0.65F + 0.35F * Mth.sin(2 * angle + 6 * around - time * Mth.TWO_PI / 40);
        // Under strain, the tube writhes
        float sway = strain * 0.07F;
        float side = sway * Mth.sin(5 * around + time * Mth.TWO_PI / 15);
        float height = sway * Mth.sin(4 * around - time * Mth.TWO_PI / 12);

        float out = side + radius * Mth.cos(angle);
        consumer.addVertex(pose, point[0] + point[2] * out, height + radius * Mth.sin(angle), point[1] + point[3] * out)
                .setColor(red, green, blue, alpha * strand);
    }

    @Override
    public AABB getRenderBoundingBox(ReactorControllerBlockEntity be) {
        return new AABB(be.center()).inflate(3, 1, 3);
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
