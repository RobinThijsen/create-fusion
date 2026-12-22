package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.tterrag.registrate.util.entry.RegistryEntry;

import net.minecraft.world.item.CreativeModeTab;

public class CFCreativeTabs {
    public static final RegistryEntry<CreativeModeTab, CreativeModeTab> MAIN = REGISTRATE
            .defaultCreativeTab("create_fusion", tab -> tab.icon(() -> CFBlocks.REACTOR_CONTROLLER.asStack()))
            .register();

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
