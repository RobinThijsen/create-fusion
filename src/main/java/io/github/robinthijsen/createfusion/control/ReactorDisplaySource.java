package io.github.robinthijsen.createfusion.control;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

import org.jetbrains.annotations.Nullable;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.PercentOrProgressBarDisplaySource;
import com.simibubi.create.content.redstone.displayLink.source.SingleLineDisplaySource;
import com.simibubi.create.content.redstone.displayLink.target.DisplayTargetStats;
import com.simibubi.create.content.trains.display.FlapDisplayBlockEntity;
import com.simibubi.create.content.trains.display.FlapDisplayLayout;
import com.simibubi.create.content.trains.display.FlapDisplaySection;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import com.simibubi.create.foundation.utility.CreateLang;

import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

/** What display links read on a controller, or on the desk that is linked to it. */
public class ReactorDisplaySource {
    private static final int REFRESH_TICKS = 20;

    private static @Nullable ReactorControllerBlockEntity reactor(DisplayLinkContext context) {
        if (context.getSourceBlockEntity() instanceof ControlDeskBlockEntity desk)
            return desk.getController();
        return context.getSourceBlockEntity() instanceof ReactorControllerBlockEntity controller ? controller : null;
    }

    /** What is going on, then one value per line, for as many lines as there are. */
    public static class Summary extends DisplaySource {
        private static final String LAYOUT = "FusionReactor";
        /** Characters, for the names of the values. */
        private static final int LABEL_WIDTH = 11;

        @Override
        public List<MutableComponent> provideText(DisplayLinkContext context, DisplayTargetStats stats) {
            return provideFlapDisplayText(context, stats).stream()
                    .map(line -> line.stream().reduce((a, b) -> a.append(" ").append(b)).orElse(EMPTY_LINE))
                    .limit(stats.maxRows()).toList();
        }

        @Override
        public List<List<MutableComponent>> provideFlapDisplayText(DisplayLinkContext context, DisplayTargetStats stats) {
            ReactorControllerBlockEntity reactor = reactor(context);
            if (reactor == null)
                return List.of(List.of(Component.translatable("createfusion.desk.no_signal")));
            List<List<MutableComponent>> lines = new ArrayList<>();
            lines.add(List.of(reactor.getStatus().text().component()));
            for (ReactorReading reading : ReactorReading.values())
                lines.add(List.of(reading.label(), reading.value(reactor)));
            return lines;
        }

        @Override
        public void loadFlapDisplayLayout(DisplayLinkContext context, FlapDisplayBlockEntity board, FlapDisplayLayout layout,
                                          int line) {
            if (line == 0) {
                super.loadFlapDisplayLayout(context, board, layout, line);
                return;
            }
            if (layout.isLayout(LAYOUT))
                return;
            float label = LABEL_WIDTH * FlapDisplaySection.MONOSPACE;
            float value = Math.max(1, board.getMaxCharCount(1) - LABEL_WIDTH) * FlapDisplaySection.MONOSPACE;
            layout.configure(LAYOUT, List.of(new FlapDisplaySection(label, "alphabet", false, true),
                    new FlapDisplaySection(value, "alphabet", false, false)));
        }

        @Override
        public int getPassiveRefreshTicks() {
            return REFRESH_TICKS;
        }
    }

    public static class Line extends SingleLineDisplaySource {
        private final ReactorReading reading;

        public Line(ReactorReading reading) {
            this.reading = reading;
        }

        @Override
        protected MutableComponent provideLine(DisplayLinkContext context, DisplayTargetStats stats) {
            ReactorControllerBlockEntity reactor = reactor(context);
            return reactor == null ? EMPTY_LINE : reading.value(reactor);
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }

        @Override
        public int getPassiveRefreshTicks() {
            return REFRESH_TICKS;
        }
    }

    /** As a number or as a bar. */
    public static class Gauge extends PercentOrProgressBarDisplaySource {
        private final ToDoubleFunction<ReactorControllerBlockEntity> value;

        public Gauge(ToDoubleFunction<ReactorControllerBlockEntity> value) {
            this.value = value;
        }

        @Override
        protected Float getProgress(DisplayLinkContext context) {
            ReactorControllerBlockEntity reactor = reactor(context);
            return reactor == null ? null : (float) value.applyAsDouble(reactor);
        }

        /** Both can go past 100%. */
        @Override
        protected MutableComponent formatNumeric(DisplayLinkContext context, Float level) {
            return Component.literal(Math.round(level * 100) + "%");
        }

        @Override
        protected boolean progressBarActive(DisplayLinkContext context) {
            return context.sourceConfig().getInt("Mode") != 0;
        }

        @Override
        protected boolean allowsLabeling(DisplayLinkContext context) {
            return true;
        }

        @Override
        public int getPassiveRefreshTicks() {
            return REFRESH_TICKS;
        }

        @Override
        @OnlyIn(Dist.CLIENT)
        public void initConfigurationWidgets(DisplayLinkContext context, ModularGuiLineBuilder builder, boolean isFirstLine) {
            super.initConfigurationWidgets(context, builder, isFirstLine);
            if (isFirstLine)
                return;
            builder.addSelectionScrollInput(0, 120, (input, label) -> input
                    .forOptions(CreateLang.translatedOptions("display_source.fill_level", "percent", "progress_bar"))
                    .titled(CreateLang.translateDirect("display_source.fill_level.display")), "Mode");
        }
    }
}
