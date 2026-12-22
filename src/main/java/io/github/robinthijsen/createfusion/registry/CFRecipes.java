package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import java.util.function.UnaryOperator;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.data.recipe.MechanicalCraftingRecipeBuilder;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;

import io.github.robinthijsen.createfusion.CreateFusion;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;

/** Crafting recipes of the blocks. The recipes for Create's machines are in data/createfusion/recipe. */
public class CFRecipes {
    private static final TagKey<Item> IRON_SHEET = plate("iron");
    private static final TagKey<Item> COPPER_SHEET = plate("copper");
    private static final TagKey<Item> GOLD_SHEET = plate("gold");
    private static final TagKey<Item> BRASS_SHEET = plate("brass");
    private static final TagKey<Item> ZINC_INGOT = common("ingots/zinc");
    private static final TagKey<Item> STURDY_SHEET = plate("obsidian");

    public static void register() {
        REGISTRATE.addDataGenerator(ProviderType.RECIPE, CFRecipes::generate);
    }

    private static void generate(RegistrateRecipeProvider provider) {
        // Laid out like crushing wheels. Nine batches are enough for the smallest reactor
        MechanicalCraftingRecipeBuilder.shapedRecipe(CFBlocks.REACTOR_WALL, 64)
                .patternLine(" ISI ").patternLine("ISBSI").patternLine("SBBBS").patternLine("ISBSI").patternLine(" ISI ")
                .key('I', IRON_SHEET).key('S', STURDY_SHEET).key('B', AllBlocks.INDUSTRIAL_IRON_BLOCK)
                .build(provider, CreateFusion.id("mechanical_crafting/reactor_wall"));
        shaped(provider, CFBlocks.REACTOR_CONTROLLER, 1, r -> r
                .pattern("BPB").pattern("EWE").pattern("BCB")
                .define('B', BRASS_SHEET).define('P', AllItems.PRECISION_MECHANISM).define('E', AllItems.ELECTRON_TUBE)
                .define('W', CFBlocks.REACTOR_WALL).define('C', Items.COMPARATOR));
        shaped(provider, CFBlocks.MAGNETIC_COIL, 1, r -> r
                .pattern("CCC").pattern("CWC").pattern("CSC")
                .define('C', COPPER_SHEET).define('W', CFBlocks.REACTOR_WALL).define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.PLASMA_HEATER, 1, r -> r
                .pattern("GRG").pattern("RWR").pattern("GSG")
                .define('G', GOLD_SHEET).define('R', Tags.Items.RODS_BLAZE)
                .define('W', CFBlocks.REACTOR_WALL).define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.FUEL_INJECTOR, 1, r -> r
                .pattern("CUC").pattern("PWP").pattern("CSC")
                .define('C', COPPER_SHEET).define('U', AllBlocks.MECHANICAL_PUMP).define('P', AllBlocks.FLUID_PIPE)
                .define('W', CFBlocks.REACTOR_WALL).define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.FUSION_TURBINE, 1, r -> r
                .pattern("BPB").pattern("BWB").pattern("BSB")
                .define('B', BRASS_SHEET).define('P', AllItems.PROPELLER)
                .define('W', CFBlocks.REACTOR_WALL).define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.TOROIDAL_COIL, 16, r -> r
                .pattern("CCC").pattern("CIC").pattern("CCC")
                .define('C', COPPER_SHEET).define('I', AllBlocks.INDUSTRIAL_IRON_BLOCK));
        shaped(provider, CFBlocks.POLOIDAL_COIL, 16, r -> r
                .pattern("CZC").pattern("ZIZ").pattern("CZC")
                .define('C', COPPER_SHEET).define('Z', ZINC_INGOT).define('I', AllBlocks.INDUSTRIAL_IRON_BLOCK));
        shaped(provider, CFBlocks.SOLENOID, 8, r -> r
                .pattern("BGB").pattern("GIG").pattern("BGB")
                .define('B', BRASS_SHEET).define('G', GOLD_SHEET).define('I', AllBlocks.INDUSTRIAL_IRON_BLOCK));
        shaped(provider, CFBlocks.BLANKET_PORT, 1, r -> r
                .pattern("CHC").pattern("PBP").pattern("CHC")
                .define('C', COPPER_SHEET).define('H', AllBlocks.CHUTE).define('P', AllBlocks.FLUID_PIPE)
                .define('B', CFBlocks.BREEDING_BLANKET));
        shaped(provider, CFBlocks.DIVERTOR_PORT, 1, r -> r
                .pattern("IHI").pattern("IDI").pattern("IHI")
                .define('I', IRON_SHEET).define('H', AllBlocks.CHUTE).define('D', CFBlocks.DIVERTOR));
        shaped(provider, CFBlocks.BREEDING_BLANKET, 16, r -> r
                .pattern("LPL").pattern("LWL").pattern("LPL")
                .define('L', CFTags.LITHIUM_DUSTS).define('P', AllBlocks.FLUID_PIPE).define('W', CFBlocks.REACTOR_WALL));
        shaped(provider, CFBlocks.DIVERTOR, 16, r -> r
                .pattern("III").pattern("SWS").pattern("III")
                .define('I', IRON_SHEET).define('S', STURDY_SHEET).define('W', CFBlocks.REACTOR_WALL));
        shaped(provider, CFBlocks.COOLING_CASK, 1, r -> r
                .pattern("SIS").pattern("IVI").pattern("SIS")
                .define('S', STURDY_SHEET).define('I', IRON_SHEET).define('V', AllBlocks.ITEM_VAULT));
        shaped(provider, CFBlocks.ELECTROLYZER, 1, r -> r
                .pattern("CEC").pattern("PKP").pattern("CSC")
                .define('C', COPPER_SHEET).define('E', AllItems.ELECTRON_TUBE).define('P', AllBlocks.FLUID_PIPE)
                .define('K', AllBlocks.COPPER_CASING).define('S', AllBlocks.SHAFT));
    }

    private static void shaped(RegistrateRecipeProvider provider, ItemLike result, int count,
                               UnaryOperator<ShapedRecipeBuilder> recipe) {
        // Sturdy sheets are the gate to all of this: show the recipes once the player has one
        recipe.apply(ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result, count))
                .unlockedBy("has_sturdy_sheet", RegistrateRecipeProvider.has(STURDY_SHEET))
                .save(provider);
    }

    private static TagKey<Item> plate(String metal) {
        return common("plates/" + metal);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
