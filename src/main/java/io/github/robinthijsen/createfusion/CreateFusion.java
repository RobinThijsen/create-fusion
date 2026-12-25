package io.github.robinthijsen.createfusion;

import com.simibubi.create.foundation.data.CreateRegistrate;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.KineticStats;
import com.simibubi.create.foundation.item.TooltipModifier;

import io.github.robinthijsen.createfusion.data.TemplateProvider;
import io.github.robinthijsen.createfusion.registry.CFBlockEntities;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFCapabilities;
import io.github.robinthijsen.createfusion.registry.CFCreativeTabs;
import io.github.robinthijsen.createfusion.registry.CFDisplaySources;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
import io.github.robinthijsen.createfusion.registry.CFLang;
import io.github.robinthijsen.createfusion.registry.CFRecipes;
import io.github.robinthijsen.createfusion.registry.CFSounds;
import io.github.robinthijsen.createfusion.registry.CFTags;
import io.github.robinthijsen.createfusion.waste.Radiation;
import net.createmod.catnip.lang.FontHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.data.event.GatherDataEvent;

@Mod(CreateFusion.ID)
public class CreateFusion {
    public static final String ID = "createfusion";

    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID)
            .setTooltipModifierFactory(item ->
                    new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)
                            .andThen(TooltipModifier.mapNull(KineticStats.create(item))));

    public CreateFusion(IEventBus modBus, ModContainer container) {
        REGISTRATE.registerEventListeners(modBus);

        // The tab comes first: blocks and items are added to the current default tab.
        CFCreativeTabs.register();
        CFDisplaySources.register();
        CFBlocks.register();
        CFFluids.register();
        CFItems.register();
        CFBlockEntities.register();
        CFSounds.register();
        CFTags.register();
        CFRecipes.register();
        CFLang.register();

        container.registerConfig(ModConfig.Type.SERVER, CFConfig.SPEC);
        modBus.addListener(CFCapabilities::register);
        modBus.addListener((GatherDataEvent event) -> event.getGenerator()
                .addProvider(true, new TemplateProvider(event.getGenerator().getPackOutput())));
        NeoForge.EVENT_BUS.addListener(Radiation::onPlayerTick);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
