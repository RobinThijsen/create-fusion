package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.tterrag.registrate.util.entry.FluidEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import io.github.robinthijsen.createfusion.fuel.SealedBucketItem;
import io.github.robinthijsen.createfusion.fuel.StoredFluid;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

public class CFItems {
    public static final ItemEntry<Item> LITHIUM_DUST = REGISTRATE.item("lithium_dust", Item::new)
            .tag(CFTags.LITHIUM_DUSTS)
            .register();

    /** Worn in a divertor, in place of the walls. */
    public static final ItemEntry<Item> REACTOR_LINING = REGISTRATE.item("reactor_lining", Item::new).register();
    public static final ItemEntry<Item> ACTIVATED_LINING = REGISTRATE.item("activated_lining", Item::new).register();
    /** No longer radioactive, ready to be crushed. */
    public static final ItemEntry<Item> SPENT_LINING = REGISTRATE.item("spent_lining", Item::new).register();

    public static final ItemEntry<SealedBucketItem> HEAVY_WATER_BUCKET = bucket("heavy_water", CFFluids.HEAVY_WATER);
    public static final ItemEntry<SealedBucketItem> DEUTERIUM_BUCKET = bucket("deuterium", CFFluids.DEUTERIUM);
    public static final ItemEntry<SealedBucketItem> TRITIUM_BUCKET = bucket("tritium", CFFluids.TRITIUM);

    private static ItemEntry<SealedBucketItem> bucket(String name, FluidEntry<StoredFluid> fluid) {
        return REGISTRATE.item(name + "_bucket", p -> new SealedBucketItem(fluid.getSource(), p))
                .properties(p -> p.stacksTo(1).craftRemainder(Items.BUCKET))
                .register();
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
