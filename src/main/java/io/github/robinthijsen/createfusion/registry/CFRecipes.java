package io.github.robinthijsen.createfusion.registry;

import static io.github.robinthijsen.createfusion.CreateFusion.REGISTRATE;

import java.util.function.UnaryOperator;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.tterrag.registrate.providers.ProviderType;
import com.tterrag.registrate.providers.RegistrateRecipeProvider;

import io.github.robinthijsen.createfusion.CreateFusion;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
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
        shaped(provider, CFBlocks.REACTOR_CONTROLLER, 1, r -> r
                .pattern("GGG").pattern("RCR").pattern("BBB")
                .define('G', Tags.Items.GLASS_BLOCKS_CHEAP).define('R', Tags.Items.DUSTS_REDSTONE)
                .define('C', CFItems.CONTROL_MODULE).define('B', AllBlocks.BRASS_CASING));

        shaped(provider, CFBlocks.CONTROL_DESK, 1, r -> r
                .pattern("GTG").pattern("RBR").pattern("SSS")
                .define('G', Tags.Items.GLASS_BLOCKS_CHEAP).define('T', AllItems.ELECTRON_TUBE)
                .define('R', Tags.Items.DUSTS_REDSTONE).define('B', AllBlocks.BRASS_CASING).define('S', BRASS_SHEET));

        shaped(provider, CFBlocks.TUNGSTEN_BLOCK, 1, r -> r
                .pattern("TTT").pattern("TTT").pattern("TTT")
                .define('T', CFTags.TUNGSTEN_INGOTS));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, CFItems.TUNGSTEN_INGOT, 9)
                .requires(CFTags.TUNGSTEN_BLOCKS)
                .unlockedBy("has_block", RegistrateRecipeProvider.has(CFTags.TUNGSTEN_BLOCKS))
                .save(provider, CreateFusion.id("tungsten_ingot_from_block"));

        // Placed by the hundred
        shaped(provider, CFBlocks.TOROIDAL_COIL, 16, r -> r
                .pattern("ICI").pattern("CSC").pattern("ICI")
                .define('I', IRON_SHEET).define('C', CFItems.COPPER_WINDING).define('S', IRON_SHEET));
        shaped(provider, CFBlocks.POLOIDAL_COIL, 16, r -> r
                .pattern("ZCZ").pattern("CSC").pattern("ZCZ")
                .define('Z', ZINC_INGOT).define('C', CFItems.COPPER_WINDING).define('S', IRON_SHEET));
        shaped(provider, CFBlocks.SOLENOID, 8, r -> r
                .pattern("GCG").pattern("CSC").pattern("GCG")
                .define('G', GOLD_SHEET).define('C', CFItems.COPPER_WINDING).define('S', IRON_SHEET));
        shaped(provider, CFBlocks.BREEDING_BLANKET, 16, r -> r
                .pattern("SLS").pattern("LPL").pattern("SLS")
                .define('S', IRON_SHEET).define('L', CFItems.LITHIUM_CERAMIC).define('P', AllBlocks.FLUID_PIPE));
        divertor(provider, CFBlocks.DIVERTOR, CFItems.DIVERTOR_TILE);
        divertor(provider, CFBlocks.ALLOY_DIVERTOR, CFItems.ALLOY_DIVERTOR_TILE);

        // Machines of the belt: a flange, and what makes each of them different
        shaped(provider, CFItems.PORT_FLANGE, 1, r -> r
                .pattern("SGS").pattern("PWP").pattern("SGS")
                .define('S', IRON_SHEET).define('G', Tags.Items.SLIMEBALLS).define('P', AllBlocks.FLUID_PIPE)
                .define('W', CFBlocks.TUNGSTEN_CASING));
        shaped(provider, CFBlocks.MAGNETIC_COIL, 1, r -> r
                .pattern("CCC").pattern("CFC").pattern("CSC")
                .define('C', CFItems.COPPER_WINDING).define('F', CFItems.PORT_FLANGE).define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.PLASMA_HEATER, 1, r -> r
                .pattern("GRG").pattern("RFR").pattern("GSG")
                .define('G', GOLD_SHEET).define('R', Tags.Items.RODS_BLAZE)
                .define('F', CFItems.PORT_FLANGE).define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.FUEL_INJECTOR, 1, r -> r
                .pattern("CUC").pattern("PFP").pattern("CSC")
                .define('C', COPPER_SHEET).define('U', AllBlocks.MECHANICAL_PUMP).define('P', AllBlocks.FLUID_PIPE)
                .define('F', CFItems.PORT_FLANGE).define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.FUSION_TURBINE, 1, r -> r
                .pattern("BSB").pattern("SGS").pattern("TPT")
                .define('B', BRASS_SHEET).define('S', AllBlocks.SHAFT).define('G', AllBlocks.LARGE_COGWHEEL)
                .define('T', IRON_SHEET).define('P', AllItems.PROPELLER));
        shaped(provider, CFBlocks.HEAT_EXCHANGER, 2, r -> r
                .pattern("ICI").pattern("PTP").pattern("ICI")
                .define('I', IRON_SHEET).define('C', COPPER_SHEET).define('P', AllBlocks.FLUID_PIPE)
                .define('T', AllBlocks.FLUID_TANK));
        shaped(provider, CFBlocks.HELIUM_LIQUEFIER, 1, r -> r
                .pattern("CPC").pattern("SRS").pattern("TUT")
                .define('C', COPPER_SHEET).define('P', AllBlocks.FLUID_PIPE).define('S', AllBlocks.SHAFT)
                .define('R', AllItems.PRECISION_MECHANISM).define('T', IRON_SHEET).define('U', AllBlocks.MECHANICAL_PISTON));
        // Two shells, with nothing but wool in between
        shaped(provider, CFBlocks.CRYOSTAT, 2, r -> r
                .pattern("SWS").pattern("WTW").pattern("SWS")
                .define('S', IRON_SHEET).define('W', ItemTags.WOOL).define('T', AllBlocks.FLUID_TANK));
        superconducting(provider, CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL, CFBlocks.TOROIDAL_COIL);
        superconducting(provider, CFBlocks.SUPERCONDUCTING_POLOIDAL_COIL, CFBlocks.POLOIDAL_COIL);
        superconducting(provider, CFBlocks.SUPERCONDUCTING_SOLENOID, CFBlocks.SOLENOID);
        shaped(provider, CFBlocks.VACUUM_PUMP, 1, r -> r
                .pattern("CPC").pattern("UFU").pattern("CSC")
                .define('C', COPPER_SHEET).define('P', AllItems.PROPELLER).define('U', AllBlocks.MECHANICAL_PUMP)
                .define('F', CFItems.PORT_FLANGE).define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.BLANKET_PORT, 1, r -> r
                .pattern("CHC").pattern("PFP").pattern("CBC")
                .define('C', COPPER_SHEET).define('H', AllBlocks.CHUTE).define('P', AllBlocks.FLUID_PIPE)
                .define('F', CFItems.PORT_FLANGE).define('B', CFBlocks.BREEDING_BLANKET));
        shaped(provider, CFBlocks.DIVERTOR_PORT, 1, r -> r
                .pattern("SBS").pattern("SFS").pattern("STS")
                .define('S', COPPER_SHEET).define('B', Items.COMPASS)
                .define('F', CFItems.PORT_FLANGE).define('T', CFBlocks.TUNGSTEN_CASING));

        // Workshop
        shaped(provider, CFItems.COPPER_WINDING, 1, r -> r
                .pattern("WWW").pattern("WWW").pattern("WWW")
                .define('W', CFTags.COPPER_WIRES));
        shaped(provider, CFBlocks.WIRE_DRAWER, 1, r -> r
                .pattern("IDI").pattern("ICI").pattern("ISI")
                .define('I', IRON_SHEET).define('D', Tags.Items.GEMS_DIAMOND).define('C', AllBlocks.ANDESITE_CASING)
                .define('S', AllBlocks.SHAFT));
        shaped(provider, CFBlocks.COOLING_CASK, 1, r -> r
                .pattern("SIS").pattern("IVI").pattern("SIS")
                .define('S', STURDY_SHEET).define('I', IRON_SHEET).define('V', AllBlocks.ITEM_VAULT));
        shaped(provider, CFBlocks.ELECTROLYZER, 1, r -> r
                .pattern("CEC").pattern("PKP").pattern("CSC")
                .define('C', COPPER_SHEET).define('E', AllItems.ELECTRON_TUBE).define('P', AllBlocks.FLUID_PIPE)
                .define('K', AllBlocks.COPPER_CASING).define('S', AllBlocks.SHAFT));
    }

    /** All of its tiles have to be the same. */
    private static void divertor(RegistrateRecipeProvider provider, ItemLike result, ItemLike tile) {
        shaped(provider, result, 4, r -> r
                .pattern("TTT").pattern("TPT").pattern("TCT")
                .define('T', tile).define('P', AllBlocks.FLUID_PIPE).define('C', CFBlocks.TUNGSTEN_CASING));
    }

    /** The same as using the tape on a coil. */
    private static void superconducting(RegistrateRecipeProvider provider, ItemLike result, ItemLike coil) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, result)
                .requires(coil).requires(CFItems.SUPERCONDUCTING_TAPE)
                .unlockedBy("has_tape", RegistrateRecipeProvider.has(CFItems.SUPERCONDUCTING_TAPE))
                .save(provider);
    }

    private static void shaped(RegistrateRecipeProvider provider, ItemLike result, int count,
                               UnaryOperator<ShapedRecipeBuilder> recipe) {
        recipe.apply(ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result, count))
                .unlockedBy("has_iron_sheet", RegistrateRecipeProvider.has(IRON_SHEET))
                .save(provider);
    }

    private static TagKey<Item> plate(String metal) {
        return common("plates/" + metal);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
