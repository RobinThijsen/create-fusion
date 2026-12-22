package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.tterrag.registrate.util.entry.ItemEntry;

import net.minecraft.world.item.Item;

public class CFItems {
    /** Stand-in for the deuterium and tritium of 0.3. */
    public static final ItemEntry<Item> FUEL_CAPSULE = REGISTRATE.item("fuel_capsule", Item::new)
            .register();

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
