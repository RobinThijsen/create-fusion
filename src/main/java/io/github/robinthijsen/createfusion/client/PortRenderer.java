package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.reactor.FrontShaftBlock;
import io.github.robinthijsen.createfusion.reactor.FuelInjectorBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What moves in the opening of the machines of the wall. Their models come from tools/ports_look.py: they face up, and
 * what is there several times is on the north side, to be turned around the shaft.
 */
public class PortRenderer<T extends KineticBlockEntity> extends HalfShaftRenderer<T> {
    private static final PartialModel ROTOR = part("magnetic_coil/rotor");
    private static final PartialModel CURRENT = part("magnetic_coil/current");
    /** On the sides, then in the corners. */
    private static final PartialModel[] COLD_RODS = {part("plasma_heater/cold"), part("plasma_heater/cold_corner")};
    private static final PartialModel[] HOT_RODS = {part("plasma_heater/hot"), part("plasma_heater/hot_corner")};
    private static final PartialModel BLADES = part("vacuum_pump/blades");
    private static final PartialModel HUB = part("vacuum_pump/hub");
    private static final PartialModel CAM = part("fuel_injector/cam");
    private static final PartialModel PLUNGER = part("fuel_injector/plunger");
    /** In the same order as the tanks of the injector. */
    private static final PartialModel[] FUELS = {part("fuel_injector/deuterium"), part("fuel_injector/tritium")};

    /** How far the cam pushes the plungers each way, in blocks. */
    private static final float CAM_THROW = 0.6F / 16;
    /** RPM above which lights do not go faster, or they would only flicker. */
    private static final float MAX_LIGHT_SPEED = 32;
    private static final float QUARTER = Mth.HALF_PI;

    public PortRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    /** Models have to be known before they are all loaded. */
    public static void init() {}

    private static PartialModel part(String name) {
        return PartialModel.of(CreateFusion.id("block/" + name));
    }

    @Override
    protected void renderSafe(T be, float partialTicks, PoseStack ms, MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(be, partialTicks, ms, buffer, light, overlay);
        BlockState state = be.getBlockState();
        Direction front = state.getValue(FrontShaftBlock.FACING);
        float angle = getAngleForBe(be, be.getBlockPos(), front.getAxis());
        if (front.getAxisDirection() == Direction.AxisDirection.NEGATIVE)
            angle = -angle;
        float speed = Math.min(Math.abs(be.getSpeed()), MAX_LIGHT_SPEED);
        float phase = AnimationTickHolder.getRenderTime(be.getLevel()) * speed * 0.3F * Mth.DEG_TO_RAD % Mth.TWO_PI;

        ms.pushPose();
        ms.translate(0.5F, 0.5F, 0.5F);
        ms.mulPose(front.getRotation());
        Painter painter = new Painter(state, ms, buffer.getBuffer(RenderType.solid()),
                LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().relative(front)));
        if (CFBlocks.MAGNETIC_COIL.has(state))
            renderCoil(painter, angle, phase, speed > 0);
        else if (CFBlocks.PLASMA_HEATER.has(state))
            renderHeater(painter, phase, speed > 0);
        else if (CFBlocks.VACUUM_PUMP.has(state))
            renderPump(painter, angle);
        else if (be instanceof FuelInjectorBlockEntity injector)
            renderInjector(painter, injector, angle);
        ms.popPose();
    }

    /** The current goes from two of the windings to the two others. */
    private static void renderCoil(Painter painter, float angle, float phase, boolean running) {
        painter.draw(ROTOR, angle, 0);
        for (int i = 0; running && i < 4; i++) {
            float current = Mth.cos(2 * (phase - i * QUARTER));
            if (current > 0)
                painter.glow(CURRENT, i * QUARTER, 0.55F + 0.45F * current);
        }
    }

    /** The heat goes around. */
    private static void renderHeater(Painter painter, float phase, boolean running) {
        for (int i = 0; i < 8; i++) {
            int kind = i % 2;
            float turn = i / 2 * QUARTER;
            if (!running) {
                painter.draw(COLD_RODS[kind], turn, 0);
                continue;
            }
            float heat = (1 + Mth.cos(phase - turn + kind * QUARTER / 2)) / 2;
            painter.glow(HOT_RODS[kind], turn, 0.4F + 0.6F * heat * heat);
        }
    }

    private static void renderPump(Painter painter, float angle) {
        painter.draw(BLADES, angle, 0);
        painter.draw(BLADES, angle + QUARTER / 2, 0);
        painter.draw(HUB, angle, 0);
    }

    /** Each plunger follows the cam, and pushes the fuel when it goes back into its cylinder. */
    private static void renderInjector(Painter painter, FuelInjectorBlockEntity injector, float angle) {
        painter.draw(CAM, angle, 0);
        for (int i = 0; i < 4; i++) {
            float turn = i * QUARTER;
            float push = Mth.cos(angle - turn);
            painter.draw(PLUNGER, turn, -push * CAM_THROW);
            int tank = i % 2;
            if (!injector.tanks.input(tank).isEmpty())
                painter.glow(FUELS[tank], turn, injector.getSpeed() == 0 ? 0.6F : 0.75F + 0.25F * push);
        }
    }

    /** Draws models around the shaft, which goes up. */
    private record Painter(BlockState state, PoseStack ms, VertexConsumer buffer, int light) {
        void draw(PartialModel model, float angle, float outwards) {
            draw(model, angle, outwards, light, 255);
        }

        void glow(PartialModel model, float angle, float brightness) {
            draw(model, angle, 0, LightTexture.FULL_BRIGHT, (int) (255 * brightness));
        }

        private void draw(PartialModel model, float angle, float along, int light, int brightness) {
            ms.pushPose();
            ms.mulPose(Axis.YP.rotation(angle));
            ms.translate(-0.5F, -0.5F, -0.5F + along);
            CachedBuffers.partial(model, state).light(light).color(brightness, brightness, brightness, 255).renderInto(ms, buffer);
            ms.popPose();
        }
    }
}
