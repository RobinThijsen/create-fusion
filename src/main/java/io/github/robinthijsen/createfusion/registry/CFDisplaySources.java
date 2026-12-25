package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import java.util.function.Supplier;

import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.tterrag.registrate.util.entry.RegistryEntry;

import io.github.robinthijsen.createfusion.control.ReactorDisplaySource;
import io.github.robinthijsen.createfusion.control.ReactorReading;

/** For the display links of Create. Blocks declare the ones that they have. */
public class CFDisplaySources {
    public static final RegistryEntry<DisplaySource, ReactorDisplaySource.Summary> REACTOR_SUMMARY =
            source("reactor_summary", ReactorDisplaySource.Summary::new);
    public static final RegistryEntry<DisplaySource, ReactorDisplaySource.Line> REACTOR_TEMPERATURE =
            source("reactor_temperature", () -> new ReactorDisplaySource.Line(ReactorReading.TEMPERATURE));
    public static final RegistryEntry<DisplaySource, ReactorDisplaySource.Gauge> REACTOR_PRESSURE =
            source("reactor_pressure", () -> new ReactorDisplaySource.Gauge(reactor -> reactor.getPlasma().pressure()));
    public static final RegistryEntry<DisplaySource, ReactorDisplaySource.Gauge> REACTOR_POWER =
            source("reactor_power", () -> new ReactorDisplaySource.Gauge(reactor -> reactor.getPlasma().output()));

    private static <T extends DisplaySource> RegistryEntry<DisplaySource, T> source(String name, Supplier<T> source) {
        return REGISTRATE.displaySource(name, source).register();
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
