package io.github.robinthijsen.createfusion;

import com.simibubi.create.foundation.data.CreateRegistrate;

import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFCreativeTabs;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(CreateFusion.ID)
public class CreateFusion {
    public static final String ID = "createfusion";

    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID);

    public CreateFusion(IEventBus modBus) {
        REGISTRATE.registerEventListeners(modBus);

        // The tab comes first: blocks are added to the current default tab.
        CFCreativeTabs.register();
        CFBlocks.register();
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(ID, path);
    }
}
