package io.github.robinthijsen.createfusion.control;

import java.util.Locale;
import java.util.function.Function;

import io.github.robinthijsen.createfusion.reactor.ReactorControllerBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFLang;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** Values shown on boards, the most useful first. Their names are short. */
public enum ReactorReading {
    TEMPERATURE(reactor -> Math.round(reactor.getPlasma().temperature()) + " M\u00b0C"),
    PRESSURE(reactor -> percent(reactor.getPlasma().pressure())),
    POWER(reactor -> percent(reactor.getPlasma().output())),
    DENSITY(reactor -> percent(reactor.getPlasma().density())),
    ASH(reactor -> percent(reactor.getPlasma().ash())),
    VACUUM(reactor -> percent(reactor.getVacuum())),
    CHARGE(reactor -> percent(reactor.getCharge()));

    private final Function<ReactorControllerBlockEntity, String> value;

    ReactorReading(Function<ReactorControllerBlockEntity, String> value) {
        this.value = value;
    }

    public MutableComponent label() {
        return CFLang.translate("reading." + name().toLowerCase(Locale.ROOT)).component();
    }

    public MutableComponent value(ReactorControllerBlockEntity reactor) {
        return Component.literal(value.apply(reactor));
    }

    private static String percent(double value) {
        return Math.round(value * 100) + "%";
    }
}
