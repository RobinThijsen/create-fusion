package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import com.tterrag.registrate.util.entry.FluidEntry;
import com.tterrag.registrate.util.entry.ItemEntry;

import io.github.robinthijsen.createfusion.cold.SuperconductingTapeItem;
import io.github.robinthijsen.createfusion.fuel.SealedBucketItem;
import io.github.robinthijsen.createfusion.fuel.StoredFluid;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.client.model.generators.loaders.DynamicFluidContainerModelBuilder;

public class CFItems {
    public static final ItemEntry<Item> LITHIUM_DUST = REGISTRATE.item("lithium_dust", Item::new)
            .tag(CFTags.LITHIUM_DUSTS)
            .register();

    public static final ItemEntry<Item> RAW_TUNGSTEN = tagged("raw_tungsten", CFTags.RAW_TUNGSTEN);
    public static final ItemEntry<Item> TUNGSTEN_INGOT = tagged("tungsten_ingot", CFTags.TUNGSTEN_INGOTS);
    public static final ItemEntry<Item> TUNGSTEN_SHEET = tagged("tungsten_sheet", CFTags.TUNGSTEN_SHEETS);
    /** Made without any ore. Good enough for the divertor, but it wears out. */
    public static final ItemEntry<Item> TUNGSTEN_ALLOY_INGOT = REGISTRATE.item("tungsten_alloy_ingot", Item::new).register();
    public static final ItemEntry<Item> TUNGSTEN_ALLOY_SHEET = REGISTRATE.item("tungsten_alloy_sheet", Item::new).register();
    public static final ItemEntry<Item> COPPER_WIRE = tagged("copper_wire", CFTags.COPPER_WIRES);
    public static final ItemEntry<Item> COPPER_WINDING = REGISTRATE.item("copper_winding", Item::new).register();
    /** Turns the coils that are already in place into superconducting ones. */
    public static final ItemEntry<SuperconductingTapeItem> SUPERCONDUCTING_TAPE =
            REGISTRATE.item("superconducting_tape", SuperconductingTapeItem::new).register();
    public static final ItemEntry<Item> LITHIUM_CERAMIC = REGISTRATE.item("lithium_ceramic", Item::new).register();
    /** Never wears out. */
    public static final ItemEntry<Item> DIVERTOR_TILE = REGISTRATE.item("divertor_tile", Item::new).register();
    /** Also repairs the divertors made of it, through a divertor port. */
    public static final ItemEntry<Item> ALLOY_DIVERTOR_TILE = REGISTRATE.item("alloy_divertor_tile", Item::new).register();
    public static final ItemEntry<Item> PORT_FLANGE = REGISTRATE.item("port_flange", Item::new).register();
    public static final ItemEntry<Item> CONTROL_MODULE = REGISTRATE.item("control_module", Item::new).register();
    public static final ItemEntry<SequencedAssemblyItem> INCOMPLETE_CONTROL_MODULE =
            REGISTRATE.item("incomplete_control_module", SequencedAssemblyItem::new).register();

    /** Taken out of a divertor that was repaired. */
    public static final ItemEntry<Item> ACTIVATED_TILE = REGISTRATE.item("activated_tile", Item::new).register();
    /** No longer radioactive, ready to be crushed. */
    public static final ItemEntry<Item> SPENT_TILE = REGISTRATE.item("spent_tile", Item::new).register();

    public static final ItemEntry<SealedBucketItem> HEAVY_WATER_BUCKET = bucket("heavy_water", CFFluids.HEAVY_WATER);
    public static final ItemEntry<SealedBucketItem> DEUTERIUM_BUCKET = bucket("deuterium", CFFluids.DEUTERIUM);
    public static final ItemEntry<SealedBucketItem> TRITIUM_BUCKET = bucket("tritium", CFFluids.TRITIUM);

    private static ItemEntry<Item> tagged(String name, TagKey<Item> tag) {
        return REGISTRATE.item(name, Item::new).tag(tag).register();
    }

    /** Looks like the bucket of the game, filled with the texture of the fluid. */
    private static ItemEntry<SealedBucketItem> bucket(String name, FluidEntry<StoredFluid> fluid) {
        return REGISTRATE.item(name + "_bucket", p -> new SealedBucketItem(fluid.getSource(), p))
                .properties(p -> p.stacksTo(1).craftRemainder(Items.BUCKET))
                .model((c, p) -> p.withExistingParent(c.getName(), ResourceLocation.fromNamespaceAndPath("neoforge", "item/bucket"))
                        .customLoader(DynamicFluidContainerModelBuilder::begin)
                        .fluid(fluid.getSource()))
                .register();
    }

    /** Loads the class, which declares the entries above. */
    public static void register() {}
}
