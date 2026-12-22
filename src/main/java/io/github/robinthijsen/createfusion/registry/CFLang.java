package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import io.github.robinthijsen.createfusion.CreateFusion;
import net.createmod.catnip.lang.LangBuilder;

/** English texts, exported to en_us.json by the data generator. Keep fr_fr.json in step. */
public class CFLang {
    /** Starts a text whose keys are relative to this mod. */
    public static LangBuilder builder() {
        return new LangBuilder(CreateFusion.ID);
    }

    public static LangBuilder translate(String key, Object... args) {
        return builder().translate(key, args);
    }

    public static void register() {
        add("reactor.title", "Fusion reactor:");
        add("reactor.temperature", "Temperature: %s M°C");
        add("reactor.density", "Fuel density: %s%%");
        add("reactor.confinement", "Confinement: %s%%");
        add("reactor.pressure", "Pressure: %s%% of the limit");
        add("reactor.instability", "Collapse in progress: %s%%");
        add("reactor.power", "Power: %s SU");

        add("reactor.status.idle", "Cold");
        add("reactor.status.heating", "Heating");
        add("reactor.status.burning", "Burning");
        add("reactor.status.unstable", "Unstable!");
        add("reactor.status.shutdown", "Shut down by redstone");
        add("reactor.status.unloaded", "Partly unloaded");
        add("reactor.status.incomplete", "Incomplete");

        add("structure.casing", "Reactor wall or glass expected at %s");
        add("structure.port", "Reactor wall, glass or outward-facing reactor part expected at %s");
        add("structure.chamber", "Plasma chamber must be empty at %s");
        add("structure.coils", "Magnetic coils: %s of 4");
        add("structure.heater", "A plasma heater is needed");
        add("structure.injector", "A fuel injector is needed");
        add("structure.turbine", "A fusion turbine is needed");

        // Virtual fluids do not get a name on their own
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".heavy_water", "Heavy Water");
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".deuterium", "Deuterium");
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".tritium", "Tritium");

        add("blanket.lithium", "Lithium dust: %s");
        add("turbine.speed", "Rotation speed");

        tooltip("reactor_controller", "Runs a tokamak: a ring 7 blocks wide and 3 high. _Right-click_ it to see what is missing. A _redstone signal_ puts the plasma out safely; a _comparator_ reads its pressure.");
        tooltip("magnetic_coil", "Holds the plasma in place. The reactor needs _4_, spun as _fast_ as possible.");
        tooltip("plasma_heater", "Heats the plasma up to ignition. Can be _stopped_ once the plasma burns by itself.");
        tooltip("fuel_injector", "Feeds the plasma with equal parts of _deuterium_ and _tritium_. Its _speed_ sets the fuel density: too slow and the plasma dies out, too fast and it collapses.");
        tooltip("breeding_blanket", "Replaces a reactor wall. Turns _lithium dust_ into _tritium_ while the plasma burns. _Six_ of them make as much as a reactor uses.");
        tooltip("electrolyzer", "Splits _heavy water_ into _deuterium_. The faster it spins, the more it makes.");
        tooltip("fusion_turbine", "Turns the heat of the plasma into _rotation_.");
    }

    private static void add(String key, String text) {
        REGISTRATE.addRawLang(CreateFusion.ID + "." + key, text);
    }

    private static void tooltip(String block, String summary) {
        REGISTRATE.addRawLang("block." + CreateFusion.ID + "." + block + ".tooltip.summary", summary);
    }
}
