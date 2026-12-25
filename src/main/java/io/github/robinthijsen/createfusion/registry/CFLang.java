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
        add("reactor.ash", "Helium ash: %s%%");
        add("reactor.vacuum", "Vacuum: %s%%");
        add("reactor.hot_water", "Hot water: %s mB/s");
        add("reactor.turbines", "Heat for %s blocks of turbine");
        add("reactor.restart", "Click on it, or use redstone, to allow a restart");
        add("reactor.restarted", "Ready to start again");
        add("reactor.cooling_down", "Too hot to start again yet");

        add("reactor.charge", "Solenoid charge: %s%%");

        add("reactor.status.idle", "Cold");
        add("reactor.status.pumping", "Making a vacuum");
        add("reactor.status.overheating", "Overheating!");
        add("reactor.status.tripped", "Stopped: overheated");
        add("reactor.status.cooling", "Cooling the magnets");
        add("reactor.status.warming", "Magnets are warming up!");
        add("reactor.status.quenched", "Stopped: magnets too warm");
        add("reactor.status.charging", "Charging the solenoid");
        add("reactor.status.heating", "Heating");
        add("reactor.status.burning", "Burning");
        add("reactor.status.unstable", "Unstable!");
        add("reactor.status.shutdown", "Shut down by redstone");
        add("reactor.status.unloaded", "Partly unloaded");
        add("reactor.status.incomplete", "Incomplete");

        // Short, for screens and boards
        add("reading.temperature", "Temp.");
        add("reading.pressure", "Pressure");
        add("reading.power", "Power");
        add("reading.density", "Fuel");
        add("reading.ash", "Helium");
        add("reading.vacuum", "Vacuum");
        add("reading.charge", "Charge");
        add("desk.not_linked", "Not linked");
        add("desk.no_signal", "No signal");
        add("display_source.reactor_summary", "Reactor Status");
        add("display_source.reactor_temperature", "Plasma Temperature");
        add("display_source.reactor_pressure", "Plasma Pressure");
        add("display_source.reactor_power", "Reactor Power");
        desk("set", "Controller selected: now place the desk");
        desk("invalid", "Use it on a reactor controller first");
        desk("clear", "Selection cleared");
        desk("too_far", "Too far from the reactor controller");
        desk("success", "Desk linked to the reactor");

        add("size.title", "Tokamak Size");
        add("size.small", "Small");
        add("size.compact", "Compact");
        add("size.standard", "Standard");
        add("size.giant", "Giant");
        add("part.chamber", "Blocks to remove from the plasma chamber: %1$s");
        add("part.blanket", "Breeding Blanket: %s of %s");
        add("part.divertor", "Divertor: %s of %s");
        add("part.vessel", "Tungsten Casing: %s of %s");
        add("part.belt", "Tungsten Casing or machine, on the belt: %s of %s");
        add("part.toroidal_coil", "Toroidal Coil: %s of %s");
        add("part.poloidal_coil", "Poloidal Coil: %s of %s");
        add("part.solenoid", "Central Solenoid: %s of %s");
        add("structure.missing", "Blocks left to place: %s");
        add("structure.bottom", "The lowest layer is %s blocks below the controller");
        add("structure.show_plan", "Use a wrench to see where they go");
        add("structure.hide_plan", "Use a wrench to hide the plan");
        add("structure.chamber", "Plasma chamber must be empty at %s");
        add("structure.coils", "Coil supplies: %s of %s");
        add("structure.heaters", "Plasma heaters: %s of %s");
        add("structure.injectors", "Fuel injectors: %s of %s");
        add("structure.pumps", "Vacuum pumps: %s of %s");
        add("structure.divertor", "Alloy divertors need a divertor port, unlike pure ones");

        // Virtual fluids do not get a name on their own
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".heavy_water", "Heavy Water");
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".deuterium", "Deuterium");
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".tritium", "Tritium");
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".helium", "Helium");
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".liquid_helium", "Liquid Helium");
        REGISTRATE.addRawLang("fluid." + CreateFusion.ID + ".hot_water", "Pressurized Hot Water");

        add("blanket.lithium", "Lithium dust: %s");
        add("blanket.in_use", "Dust in use: %s%% left");
        add("blanket.empty", "Needs lithium dust: by hand, funnel or belt");
        add("blanket.full", "Full: pump the tritium out");
        add("reactor.divertor", "Alloy divertors: worn at %s%%");
        add("reactor.exposed", "Divertors are worn out! Walls worn at %s%%");
        add("divertor.title", "Divertors:");
        add("divertor.wear", "Worn at %s%%");
        add("divertor.stock", "Alloy tiles to repair them: %s");
        add("divertor.waste", "Activated tiles to remove: %s");
        add("divertor.pure", "All in pure tungsten: they never wear out");
        add("exchanger.title", "Heat exchanger:");
        add("exchanger.size", "Exchangers: %s, blocks of turbine: %s");
        add("exchanger.hot", "Hot water: %s of %s mB");
        add("exchanger.water", "Water to pump back: %s of %s mB");
        add("exchanger.flow", "Cooled: %s of %s mB/s");
        add("exchanger.no_tank", "Goes under a fluid tank");
        add("exchanger.no_turbine", "The tank above needs a turbine or steam engines on it");
        add("exchanger.no_water", "The boiler lacks water: 20 mB/t for each exchanger");
        add("exchanger.too_small", "Boiler too small: 8 blocks of tank for each exchanger");
        add("boiler.no_water", "Pump water into the boiler: 10 mB/t for each level");
        add("boiler.via_turbines", "via %s blocks of turbine");
        add("boiler.via_both", "via %s blocks of turbine and %s engines");
        add("exchanger.lost", "Steam is lost: more blocks of turbine could use it");
        add("exchanger.clogged", "Full: pump the water back to the reactor");
        add("turbine.title", "Fusion turbine:");
        add("turbine.size", "Size: %s x %s");
        add("turbine.power", "Steam: %s SU");
        add("turbine.idle", "No steam from the boiler below");
        add("turbine.no_shaft", "Place a shaft on top to take its rotation");
        add("turbine.no_shaft_middle", "Place a shaft on top, in the middle, to take its rotation");
        add("reactor.water", "Water in the walls: %s mB");
        add("reactor.overheat", "No water in the walls! Heat: %s%%");
        add("reactor.clogged", "Hot water is not pumped out! Heat: %s%%");
        add("jei.exchanging", "Goes under a boiler: a fluid tank with a turbine or steam engines on it, and water pumped into it. Pump the cooled water back to the reactor");
        add("electrolyzer.no_basin", "Needs a basin, two blocks below");
        add("electrolyzer.waiting", "Waiting for heavy water, or for room");
        add("cryostat.title", "Cryostat:");
        add("cryostat.size", "Cryostats: %s, liquefiers: %s");
        add("cryostat.amount", "Liquid helium: %s of %s mB");
        add("cryostat.flow", "Liquefied: %s mB/s");
        add("cryostat.full", "Full: the liquefiers are waiting");
        add("liquefier.no_cryostat", "Goes on top of a cryostat");
        add("reactor.superconducting", "Superconducting coils: %s of %s");
        add("reactor.cold", "Cold magnets: %s%%");
        add("reactor.helium", "Liquid helium in the coils: %s mB");
        add("reactor.helium_clogged", "Helium gas is not pumped out! Liquid: %s mB");
        add("jei.liquefying", "Needs rotation, and a cryostat below");
        add("jei.magnets", "Keeps the magnets cold. Pump the gas back to the liquefier");
        add("tape.done", "%s coils are now superconducting");
        add("tape.missing", "%s coils are now superconducting, %s more need tape");
        add("tape.none", "All these coils are already superconducting");
        add("jei.superconducting_tape", "Use it on a coil of a tokamak: this coil and all the ones attached to it become superconducting, one tape each, taken from the whole inventory. Once all of them are, and cold, the injectors can spin twice as fast.");
        add("cask.title", "Cooling cask:");
        add("cask.cooling", "Cooling: %s of %s");
        add("cask.ready", "Ready: %s");
        add("cask.next", "Next one in %s");
        add("sound.plasma_hum", "Plasma hums");
        add("sound.ignition", "Plasma ignites");
        add("sound.alarm", "Reactor alarm sounds");
        add("jei.title", "Fusion Reactor");
        add("jei.wire", "Needs rotation: the faster, the better");
        add("jei.tungsten_ore", "Found in the Nether from Y 8 to 60, more often near the bottom. Takes a netherite pickaxe. Furnaces are not hot enough for it: press raw tungsten in a basin, with lava.");
        add("jei.electrolysis", "Needs rotation: the faster, the better");
        add("jei.breeding", "While the plasma burns");
        add("jei.fusion", "Vacuum pumps push the helium out through the divertor port");
        add("jei.heating", "While the plasma burns");
        add("jei.tile", "Every %s at nominal power");
        add("jei.divertor", "Made of pure tungsten: it never wears out, unlike divertors made of tungsten alloy, and does without a divertor port.");
        add("jei.cooling", "Takes %s");
        add("jei.controller", "Runs a tokamak, a ring of plasma held by magnets, 19 to 35 blocks wide. Ponder about this block to see how to build it, light it and keep it stable.");
        add("jei.activated_wall", "What is left of tungsten casing when the plasma burns above worn out divertors. Replace it, then let it cool in a cooling cask.");
        add("turbine.speed", "Rotation speed");

        tooltip("reactor_controller", "Runs a tokamak, 19 to 35 blocks wide. Set the _size_ on its front, then use a _wrench_ to see where each block goes. A _redstone signal_ puts the plasma out safely; a _comparator_ reads its pressure.");
        tooltip("control_desk", "Shows and runs a reactor from _another room_. Use it on the _reactor controller_, then place it, up to _128 blocks_ away. A _click_ allows a restart, _redstone_ stops the reactor, and _comparators_ and _display links_ read it like the controller.");
        tooltip("magnetic_coil", "Powers the magnets that hold the plasma in place. Goes on the _belt_ of the reactor, which needs _4_ to _12_ of them, spun as _fast_ as possible.");
        tooltip("plasma_heater", "Heats the plasma up to ignition. Can be _stopped_ once the plasma burns by itself.");
        tooltip("fuel_injector", "Feeds the plasma with equal parts of _deuterium_ and _tritium_. Its _speed_ sets the fuel density: too slow and the plasma dies out, too fast and it collapses.");
        tooltip("breeding_blanket", "Lines the _inside_ of the vessel. Turns lithium into tritium under the neutrons of the plasma, through _blanket ports_.");
        tooltip("blanket_port", "Goes on the _belt_ of the reactor. Turns _lithium dust_ into _tritium_ while the plasma burns. _Three_ of them make as much as an injector uses.");
        tooltip("tungsten_casing", "The _vacuum vessel_ around the plasma. Any of them takes _water_ from a pump, or gives _hot water_ to one, and passes _deuterium_ and _tritium_ on to the injectors. Use a _wrench_ to open or close a _window_.");
        tooltip("heat_exchanger", "Goes under a _boiler_, like blaze burners: a _fluid tank_ with a _fusion turbine_ or _steam engines_ on it. The _hot water_ of the reactor heats it, and comes out as _water_, to be pumped back to the _walls_.");
        tooltip("fusion_turbine", "Goes on top of a _fluid tank_, which opens and becomes a _boiler_: heat it with _heat exchangers_, and pump _water_ into it all the time. Up to _3x3_ of them make a single large propeller. Place a _shaft_ on top, in the middle, to take the _rotation_.");
        tooltip("vacuum_pump", "Goes on the _belt_ of the reactor. Empties the chamber before the plasma is lit, then removes the _helium_ that smothers it.");
        tooltip("toroidal_coil", "Rings around the vessel that make the main _magnetic field_.");
        tooltip("poloidal_coil", "Horizontal rings that _shape_ the plasma and keep it from drifting.");
        tooltip("solenoid", "The column in the middle. Charged by the _coil supplies_, it starts the current in the plasma.");
        tooltip("superconducting_toroidal_coil", "Carries much more current than copper once it is _cold_. Any superconducting coil takes _liquid helium_ from a pump, and gives _helium_ back to one.");
        tooltip("superconducting_poloidal_coil", "Carries much more current than copper once it is _cold_. Any superconducting coil takes _liquid helium_ from a pump, and gives _helium_ back to one.");
        tooltip("superconducting_solenoid", "Carries much more current than copper once it is _cold_. Any superconducting coil takes _liquid helium_ from a pump, and gives _helium_ back to one.");
        tooltip("helium_liquefier", "Goes on top of a _cryostat_. Turns _helium_ into _liquid helium_: the faster it spins, the more it makes. Liquefiers in a row share one _shaft_.");
        tooltip("cryostat", "Insulated tank that keeps the _liquid helium_ of the _liquefiers_ on top, to be pumped into the _superconducting coils_. Cryostats that _touch each other_ work as one, on top of each other too: the window shows how much there is.");
        REGISTRATE.addRawLang("item.createfusion.superconducting_tape.tooltip.summary", "Use it on a _coil_ in place: it becomes _superconducting_, and so do all the coils attached to it. It takes _one tape_ each, from the whole inventory.");
        tooltip("divertor", "Lines the _bottom_ of the chamber, where the plasma sheds its excess heat. Made of _pure tungsten_: it _never wears out_.");
        tooltip("alloy_divertor", "Lines the _bottom_ of the chamber, where the plasma sheds its excess heat. _Wears out_: a _divertor port_ repairs it with _alloy divertor tiles_.");
        tooltip("divertor_port", "Goes on the _belt_ of the reactor. Its gauge shows how worn the _alloy divertors_ are. From _half_ wear, it repairs them with _alloy divertor tiles_, and hands back _activated_ ones. Once they are worn out, the _walls_ are damaged instead. The _helium_ taken out by the vacuum pumps also leaves through here.");
        tooltip("activated_tungsten_casing", "A wall ruined by neutrons. _Radioactive_: let it cool in a _cooling cask_.");
        tooltip("cooling_cask", "Holds up to 9 _activated_ items until they are safe. Only gives them back once they have _cooled down_.");
        REGISTRATE.addRawLang("item.createfusion.activated_tile.tooltip.summary", "_Radioactive_: carrying it makes you sick. Let it cool in a _cooling cask_.");
        tooltip("wire_drawer", "Pulls _copper sheets_ into _copper wire_, from belt to belt like a _mechanical saw_. The faster it spins, the faster it works.");
        tooltip("electrolyzer", "Goes _above a basin_, like a mechanical mixer. Splits its _heavy water_ into _deuterium_. The faster it spins, the more it makes.");
    }

    /** Kept apart because Ponder only exists on the client, like the data generator. */
    private static void addPonderTexts(RegistrateLangProvider provider) {
        CFPonderPlugin.provideLang(provider::add);
    }

    private static void add(String key, String text) {
        REGISTRATE.addRawLang(CreateFusion.ID + "." + key, text);
    }

    /** Create puts its own name in front of the messages of the items that link blocks. */
    private static void desk(String key, String text) {
        REGISTRATE.addRawLang("create." + CreateFusion.ID + ".control_desk." + key, text);
    }

    private static void tooltip(String block, String summary) {
        REGISTRATE.addRawLang("block." + CreateFusion.ID + "." + block + ".tooltip.summary", summary);
    }
}
