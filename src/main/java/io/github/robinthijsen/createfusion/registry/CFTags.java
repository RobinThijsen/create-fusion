package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import com.tterrag.registrate.providers.ProviderType;

import io.github.robinthijsen.createfusion.CreateFusion;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;

public class CFTags {
    /** Blocks accepted as the shell of a reactor: tungsten casing and any full glass block. */
    public static final TagKey<Block> REACTOR_CASING =
            TagKey.create(Registries.BLOCK, CreateFusion.id("reactor_casing"));

    /** Shared with other mods, so that their lithium can be used too. */
    public static final TagKey<Item> LITHIUM_DUSTS =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "dusts/lithium"));

    public static final TagKey<Item> COPPER_SHEETS = common("plates/copper");
    /** Shared with Create Crafts & Additions, among others. */
    public static final TagKey<Item> COPPER_WIRES = common("wires/copper");
    public static final TagKey<Item> RAW_TUNGSTEN = common("raw_materials/tungsten");
    public static final TagKey<Item> TUNGSTEN_INGOTS = common("ingots/tungsten");
    public static final TagKey<Item> TUNGSTEN_SHEETS = common("plates/tungsten");

    public static final TagKey<Item> TUNGSTEN_BLOCKS = common("storage_blocks/tungsten");
    private static final TagKey<Block> PLACED_TUNGSTEN_BLOCKS =
            TagKey.create(Registries.BLOCK, TUNGSTEN_BLOCKS.location());

    /** Makes players sick, and has to go through a cooling cask. */
    public static final TagKey<Item> RADIOACTIVE =
            TagKey.create(Registries.ITEM, CreateFusion.id("radioactive"));

    private static TagKey<Item> common(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    public static void register() {
        REGISTRATE.addDataGenerator(ProviderType.BLOCK_TAGS,
                tags -> {
                    tags.addTag(REACTOR_CASING).addTag(Tags.Blocks.GLASS_BLOCKS);
                    tags.addTag(PLACED_TUNGSTEN_BLOCKS).add(CFBlocks.TUNGSTEN_BLOCK.get());
                    tags.addTag(Tags.Blocks.STORAGE_BLOCKS).addTag(PLACED_TUNGSTEN_BLOCKS);
                });
        REGISTRATE.addDataGenerator(ProviderType.ITEM_TAGS,
                tags -> {
                    tags.addTag(RADIOACTIVE).add(CFItems.ACTIVATED_TILE.get(), CFBlocks.ACTIVATED_TUNGSTEN_CASING.asItem());
                    tags.addTag(TUNGSTEN_BLOCKS).add(CFBlocks.TUNGSTEN_BLOCK.asItem());
                    tags.addTag(Tags.Items.STORAGE_BLOCKS).addTag(TUNGSTEN_BLOCKS);
                });
    }
}
