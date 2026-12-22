package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateLangProvider;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.client.CFPonderPlugin;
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
        REGISTRATE.addDataGenerator(ProviderType.LANG, CFLang::addPonderTexts);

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
        add("reactor.exposed", "No lining! Walls worn at %s%%");
        add("divertor.title", "Divertor:");
        add("divertor.wear", "Plate in place worn at %s%%");
        add("divertor.stock", "Plates in stock: %s");
        add("divertor.waste", "Activated plates to remove: %s");
        add("cask.title", "Cooling cask:");
        add("cask.cooling", "Cooling: %s of %s");
        add("cask.ready", "Ready: %s");
        add("cask.next", "Next one in %s");
        add("sound.plasma_hum", "Plasma hums");
        add("sound.ignition", "Plasma ignites");
        add("sound.alarm", "Reactor alarm sounds");
        add("jei.title", "Fusion Reactor");
        add("jei.electrolysis", "Needs rotation: the faster, the better");
        add("jei.breeding", "While the plasma burns");
        add("jei.fusion", "The turbine gives the heat back as rotation");
        add("jei.lining", "Lasts %s at nominal power");
        add("jei.cooling", "Takes %s");
        add("jei.controller", "Runs a tokamak, a ring 7 blocks wide and 3 high. Ponder about this block to see how to build it, light it and keep it stable.");
        add("jei.activated_wall", "What is left of a reactor wall when the plasma burns without lining in a divertor. Replace it, then let it cool in a cooling cask.");
        add("turbine.speed", "Rotation speed");

        tooltip("reactor_controller", "Runs a tokamak: a ring 7 blocks wide and 3 high. _Right-click_ it to see what is missing. A _redstone signal_ puts the plasma out safely; a _comparator_ reads its pressure.");
        tooltip("magnetic_coil", "Holds the plasma in place. The reactor needs _4_, spun as _fast_ as possible.");
        tooltip("plasma_heater", "Heats the plasma up to ignition. Can be _stopped_ once the plasma burns by itself.");
        tooltip("fuel_injector", "Feeds the plasma with equal parts of _deuterium_ and _tritium_. Its _speed_ sets the fuel density: too slow and the plasma dies out, too fast and it collapses.");
        tooltip("breeding_blanket", "Replaces a reactor wall. Turns _lithium dust_ into _tritium_ while the plasma burns. _Six_ of them make as much as a reactor uses.");
        tooltip("divertor", "Replaces a reactor wall. Takes the wear of the plasma on _reactor lining_, and hands back _activated lining_. Without lining, the _walls_ are damaged instead.");
        tooltip("activated_reactor_wall", "A wall ruined by neutrons. _Radioactive_: let it cool in a _cooling cask_.");
        tooltip("cooling_cask", "Holds up to 9 _activated_ items until they are safe. Only gives them back once they have _cooled down_.");
        REGISTRATE.addRawLang("item.createfusion.activated_lining.tooltip.summary", "_Radioactive_: carrying it makes you sick. Let it cool in a _cooling cask_.");
        tooltip("electrolyzer", "Splits _heavy water_ into _deuterium_. The faster it spins, the more it makes.");
        tooltip("fusion_turbine", "Turns the heat of the plasma into _rotation_.");
    }

    /** Kept apart because Ponder only exists on the client, like the data generator. */
    private static void addPonderTexts(RegistrateLangProvider provider) {
        CFPonderPlugin.provideLang(provider::add);
    }

    private static void add(String key, String text) {
        REGISTRATE.addRawLang(CreateFusion.ID + "." + key, text);
    }

    private static void tooltip(String block, String summary) {
        REGISTRATE.addRawLang("block." + CreateFusion.ID + "." + block + ".tooltip.summary", summary);
    }
}
