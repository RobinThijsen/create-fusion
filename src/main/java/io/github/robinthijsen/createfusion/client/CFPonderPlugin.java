package io.github.robinthijsen.createfusion.client;

import java.util.function.BiConsumer;

import com.tterrag.registrate.util.entry.RegistryEntry;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFItems;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.scene.PonderStoryBoard;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.minecraft.resources.ResourceLocation;

/** Declares the Ponder scenes. Their structures are in assets/createfusion/ponder. */
public class CFPonderPlugin implements PonderPlugin {
    private static final ResourceLocation FUSION = CreateFusion.id("fusion");

    /** Exports the English texts, which are written in the scenes themselves. */
    public static void provideLang(BiConsumer<String, String> consumer) {
        // The client setup event does not run in the data generator
        PonderIndex.addPlugin(new CFPonderPlugin());
        PonderIndex.getLangAccess().provideLang(CreateFusion.ID, consumer);
    }

    @Override
    public String getModId() {
        return CreateFusion.ID;
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        PonderSceneRegistrationHelper<RegistryEntry<?, ?>> scenes = helper.withKeyFunction(RegistryEntry::getId);
        scenes.forComponents(CFBlocks.REACTOR_CONTROLLER)
                .addStoryBoard("tokamak", CFPonderScenes::parts, FUSION)
                .addStoryBoard("tokamak", CFPonderScenes::building, FUSION)
                .addStoryBoard("tokamak", CFPonderScenes::operation, FUSION)
                .addStoryBoard("steam", CFPonderScenes::steam, FUSION);
        component(scenes, CFBlocks.TUNGSTEN_CASING, CFPonderScenes::vessel);
        scenes.forComponents(CFBlocks.TUNGSTEN_CASING).addStoryBoard("steam", CFPonderScenes::steam, FUSION);
        component(scenes, CFBlocks.BREEDING_BLANKET, CFPonderScenes::blanket);
        component(scenes, CFBlocks.DIVERTOR, CFPonderScenes::divertor);
        component(scenes, CFBlocks.ALLOY_DIVERTOR, CFPonderScenes::divertor);
        component(scenes, CFBlocks.TOROIDAL_COIL, CFPonderScenes::toroidalCoils);
        component(scenes, CFBlocks.POLOIDAL_COIL, CFPonderScenes::poloidalCoils);
        component(scenes, CFBlocks.SOLENOID, CFPonderScenes::solenoid);
        scenes.forComponents(CFBlocks.MAGNETIC_COIL, CFBlocks.PLASMA_HEATER, CFBlocks.FUEL_INJECTOR, CFBlocks.VACUUM_PUMP)
                .addStoryBoard("tokamak", CFPonderScenes::operation, FUSION)
                .addStoryBoard("tokamak", CFPonderScenes::building, FUSION);
        scenes.forComponents(CFBlocks.BLANKET_PORT).addStoryBoard("tokamak", CFPonderScenes::blanket, FUSION);
        scenes.forComponents(CFBlocks.DIVERTOR_PORT).addStoryBoard("tokamak", CFPonderScenes::divertor, FUSION);
        scenes.forComponents(CFBlocks.ELECTROLYZER, CFBlocks.BLANKET_PORT, CFBlocks.FUEL_INJECTOR)
                .addStoryBoard("fuel", CFPonderScenes::fuel, FUSION);
        scenes.forComponents(CFBlocks.DIVERTOR_PORT, CFBlocks.COOLING_CASK, CFBlocks.ACTIVATED_TUNGSTEN_CASING)
                .addStoryBoard("maintenance", CFPonderScenes::maintenance, FUSION);
        scenes.forComponents(CFBlocks.HEAT_EXCHANGER, CFBlocks.FUSION_TURBINE)
                .addStoryBoard("steam", CFPonderScenes::steam, FUSION)
                .addStoryBoard("tokamak", CFPonderScenes::operation, FUSION);
        scenes.forComponents(CFBlocks.HELIUM_LIQUEFIER, CFBlocks.CRYOSTAT, CFItems.SUPERCONDUCTING_TAPE,
                        CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL, CFBlocks.SUPERCONDUCTING_POLOIDAL_COIL, CFBlocks.SUPERCONDUCTING_SOLENOID)
                .addStoryBoard("cold", CFPonderScenes::cold, FUSION);
        scenes.forComponents(CFBlocks.WIRE_DRAWER).addStoryBoard("wire", CFPonderScenes::wire, FUSION);
    }

    /** Its own scene, then the tour of the reactor and how to build it. */
    private static void component(PonderSceneRegistrationHelper<RegistryEntry<?, ?>> scenes, RegistryEntry<?, ?> block,
                                  PonderStoryBoard scene) {
        scenes.forComponents(block)
                .addStoryBoard("tokamak", scene, FUSION)
                .addStoryBoard("tokamak", CFPonderScenes::parts, FUSION)
                .addStoryBoard("tokamak", CFPonderScenes::building, FUSION);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.registerTag(FUSION)
                .addToIndex()
                .item(CFBlocks.REACTOR_CONTROLLER.get(), true, false)
                .title("Nuclear Fusion")
                .description("Components of a fusion reactor, and what keeps it running")
                .register();
        PonderTagRegistrationHelper<RegistryEntry<?, ?>> tags = helper.withKeyFunction(RegistryEntry::getId);
        tags.addToTag(FUSION)
                .add(CFBlocks.REACTOR_CONTROLLER).add(CFBlocks.TUNGSTEN_CASING).add(CFBlocks.MAGNETIC_COIL)
                .add(CFBlocks.PLASMA_HEATER).add(CFBlocks.FUEL_INJECTOR).add(CFBlocks.VACUUM_PUMP)
                .add(CFBlocks.HEAT_EXCHANGER).add(CFBlocks.FUSION_TURBINE)
                .add(CFBlocks.HELIUM_LIQUEFIER).add(CFBlocks.CRYOSTAT).add(CFItems.SUPERCONDUCTING_TAPE)
                .add(CFBlocks.TOROIDAL_COIL).add(CFBlocks.POLOIDAL_COIL).add(CFBlocks.SOLENOID)
                .add(CFBlocks.BLANKET_PORT).add(CFBlocks.DIVERTOR_PORT).add(CFBlocks.WIRE_DRAWER)
                .add(CFBlocks.ELECTROLYZER).add(CFBlocks.BREEDING_BLANKET)
                .add(CFBlocks.DIVERTOR).add(CFBlocks.ALLOY_DIVERTOR).add(CFBlocks.COOLING_CASK).add(CFBlocks.ACTIVATED_TUNGSTEN_CASING);
    }
}
