package io.github.robinthijsen.createfusion.client;

import java.util.function.BiConsumer;

import com.tterrag.registrate.util.entry.RegistryEntry;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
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
        scenes.forComponents(CFBlocks.REACTOR_CONTROLLER, CFBlocks.REACTOR_WALL, CFBlocks.MAGNETIC_COIL,
                        CFBlocks.PLASMA_HEATER, CFBlocks.FUEL_INJECTOR, CFBlocks.FUSION_TURBINE)
                .addStoryBoard("tokamak", CFPonderScenes::structure, FUSION)
                .addStoryBoard("tokamak", CFPonderScenes::operation, FUSION);
        scenes.forComponents(CFBlocks.ELECTROLYZER, CFBlocks.BREEDING_BLANKET, CFBlocks.FUEL_INJECTOR)
                .addStoryBoard("fuel", CFPonderScenes::fuel, FUSION);
        scenes.forComponents(CFBlocks.DIVERTOR, CFBlocks.COOLING_CASK, CFBlocks.ACTIVATED_REACTOR_WALL,
                        CFBlocks.REACTOR_WALL)
                .addStoryBoard("maintenance", CFPonderScenes::maintenance, FUSION);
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
                .add(CFBlocks.REACTOR_CONTROLLER).add(CFBlocks.REACTOR_WALL).add(CFBlocks.MAGNETIC_COIL)
                .add(CFBlocks.PLASMA_HEATER).add(CFBlocks.FUEL_INJECTOR).add(CFBlocks.FUSION_TURBINE)
                .add(CFBlocks.ELECTROLYZER).add(CFBlocks.BREEDING_BLANKET)
                .add(CFBlocks.DIVERTOR).add(CFBlocks.COOLING_CASK).add(CFBlocks.ACTIVATED_REACTOR_WALL);
    }
}
