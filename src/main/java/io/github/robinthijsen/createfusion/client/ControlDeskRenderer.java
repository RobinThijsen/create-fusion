package io.github.robinthijsen.createfusion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;

import io.github.robinthijsen.createfusion.control.ControlDeskBlock;
import io.github.robinthijsen.createfusion.control.ControlDeskBlockEntity;
import io.github.robinthijsen.createfusion.control.ReactorReading;
import io.github.robinthijsen.createfusion.reactor.PlasmaModel;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity.Status;
import net.createmod.catnip.render.CachedBuffers;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import net.minecraft.util.Mth;

/** What is on the screen: the state of the reactor, then three gauges. Same place and tilt as in tools/desk_look.py. */
public class ControlDeskRenderer extends SafeBlockEntityRenderer<ControlDeskBlockEntity> {
    private static final float TILT = 22.5F;
    /** What the monitor is tilted around, then its top left corner when seen from the front, in pixels. */
    private static final float PIVOT_Y = 6;
    private static final float PIVOT_Z = 7;
    private static final float LEFT = 14.75F;
    private static final float TOP = 15.75F;
    private static final float FRONT = 7.45F;
    /** Of the text. The screen is 72 by 46 of these units. */
    private static final float SCALE = 3 / 256F;
    private static final int WIDTH = 72;
    private static final int LINE = 12;

    private static final int LABEL = 0x8FA3AD;
    private static final int VALUE = 0xE6F1F2;
    private static final int EMPTY = 0x24343A;
    private static final int CYAN = 0x5CC8D6;
    private static final int GREEN = 0x6FD06A;
    private static final int GOLD = 0xF2B544;
    private static final int RED = 0xF0523D;

    private final Font font;

    public ControlDeskRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
    }

    @Override
    protected void renderSafe(ControlDeskBlockEntity desk, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        ms.pushPose();
        ms.translate(0.5F, 0, 0.5F);
        ms.mulPose(Axis.YP.rotationDegrees(180 - desk.getBlockState().getValue(ControlDeskBlock.FACING).toYRot()));
        ms.translate(-0.5F, PIVOT_Y / 16, PIVOT_Z / 16 - 0.5F);
        ms.mulPose(Axis.XP.rotationDegrees(TILT));
        ms.translate(LEFT / 16, (TOP - PIVOT_Y) / 16, (FRONT - PIVOT_Z) / 16);
        ms.mulPose(Axis.YP.rotationDegrees(180));
        ms.scale(SCALE, -SCALE, SCALE);

        ReactorControllerBlockEntity reactor = desk.getReactor();
        if (reactor == null)
            title(ms, buffer, desk.problem(), RED);
        else
            screen(desk, reactor, ms, buffer);
        ms.popPose();
    }

    private void screen(ControlDeskBlockEntity desk, ReactorControllerBlockEntity reactor, PoseStack ms, MultiBufferSource buffer) {
        Status status = reactor.getStatus();
        Component text = status.text().component();
        TextColor color = text.getStyle().getColor();
        title(ms, buffer, text, color == null ? VALUE : color.getValue());
        if (status == Status.INCOMPLETE)
            return;

        PlasmaModel plasma = reactor.getPlasma();
        double pressure = plasma.pressure();
        // Before the plasma is there, what it is waiting for
        if (reactor.isLit()) {
            gauge(desk, reactor, ReactorReading.PRESSURE, 1, pressure, pressure > 1 ? RED : pressure > 0.85 ? GOLD : GREEN, ms, buffer);
            gauge(desk, reactor, ReactorReading.POWER, 2, plasma.output(), GOLD, ms, buffer);
        } else {
            gauge(desk, reactor, ReactorReading.VACUUM, 1, reactor.getVacuum(), CYAN, ms, buffer);
            gauge(desk, reactor, ReactorReading.CHARGE, 2, reactor.getCharge(), CYAN, ms, buffer);
        }
        gauge(desk, reactor, ReactorReading.TEMPERATURE, 3, plasma.temperature() / PlasmaModel.PEAK_TEMPERATURE, RED, ms, buffer);
    }

    private void title(PoseStack ms, MultiBufferSource buffer, Component text, int color) {
        float scale = Math.min(1, (float) WIDTH / font.width(text));
        text(ms, buffer, text, (WIDTH - font.width(text) * scale) / 2, 1, scale, color);
    }

    private void gauge(ControlDeskBlockEntity desk, ReactorControllerBlockEntity reactor, ReactorReading reading, int line,
                       double level, int color, PoseStack ms, MultiBufferSource buffer) {
        Component label = reading.label();
        Component value = reading.value(reactor);
        float scale = Math.min(0.85F, (WIDTH - 4F) / (font.width(label) + font.width(value)));
        float y = line * LINE;
        text(ms, buffer, label, 0, y, scale, LABEL);
        text(ms, buffer, value, WIDTH - font.width(value) * scale, y, scale, VALUE);
        float filled = WIDTH * (float) Mth.clamp(level, 0, 1);
        bar(desk, ms, buffer, 0, filled, y + 8, color);
        bar(desk, ms, buffer, filled, WIDTH, y + 8, EMPTY);
    }

    private void text(PoseStack ms, MultiBufferSource buffer, Component text, float x, float y, float scale, int color) {
        ms.pushPose();
        // In the middle of the line when it is smaller
        ms.translate(x, y + 4 * (1 - scale), 0);
        ms.scale(scale, scale, 1);
        font.drawInBatch(text.getString(), 0, 0, 0xFF000000 | color, false, ms.last().pose(), buffer, Font.DisplayMode.NORMAL, 0,
                LightTexture.FULL_BRIGHT);
        ms.popPose();
    }

    private static void bar(ControlDeskBlockEntity desk, PoseStack ms, MultiBufferSource buffer, float from, float to, float y,
                            int color) {
        if (to - from < 0.1F)
            return;
        CachedBuffers.partial(CFPartialModels.DESK_BAR, desk.getBlockState())
                .translate(from, y, 0)
                .scale(to - from, 2, 1)
                .color(color >> 16 & 255, color >> 8 & 255, color & 255, 255)
                .disableDiffuse()
                .light(LightTexture.FULL_BRIGHT)
                .renderInto(ms, buffer.getBuffer(RenderType.cutout()));
    }
}
