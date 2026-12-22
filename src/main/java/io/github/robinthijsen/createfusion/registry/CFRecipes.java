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
        // Laid out like crushing wheels. Nine batches are enough for the smallest reactor
        MechanicalCraftingRecipeBuilder.shapedRecipe(CFBlocks.REACTOR_WALL, 64)
                .patternLine(" SSS ").patternLine("SSBSS").patternLine("SBBBS").patternLine("SSBSS").patternLine(" SSS ")
                .key('S', CFTags.STEEL_SHEETS).key('B', AllBlocks.INDUSTRIAL_IRON_BLOCK)
                .build(provider, CreateFusion.id("mechanical_crafting/reactor_wall"));
        MechanicalCraftingRecipeBuilder.shapedRecipe(CFBlocks.REACTOR_CONTROLLER)
                .patternLine(" SSS ").patternLine("SETES").patternLine("BTMTB").patternLine("SEFES").patternLine(" SCS ")
                .key('S', CFTags.STEEL_SHEETS).key('B', BRASS_SHEET).key('E', AllItems.ELECTRON_TUBE)
                .key('T', AllItems.TRANSMITTER).key('M', CFItems.CONTROL_MODULE).key('F', CFItems.PORT_FLANGE)
                .key('C', Items.COMPARATOR)
                .build(provider, CreateFusion.id("mechanical_crafting/reactor_controller"));

        // Placed by the hundred
        shaped(provider, CFBlocks.TOROIDAL_COIL, 16, r -> r
                .pattern("ICI").pattern("CSC").pattern("ICI")
                .define('I', IRON_SHEET).define('C', CFItems.COPPER_WINDING).define('S', CFTags.STEEL_SHEETS));
        shaped(provider, CFBlocks.POLOIDAL_COIL, 16, r -> r
                .pattern("ZCZ").pattern("CSC").pattern("ZCZ")
                .define('Z', ZINC_INGOT).define('C', CFItems.COPPER_WINDING).define('S', CFTags.STEEL_SHEETS));
        shaped(provider, CFBlocks.SOLENOID, 8, r -> r
                .pattern("GCG").pattern("CSC").pattern("GCG")
                .define('G', GOLD_SHEET).define('C', CFItems.COPPER_WINDING).define('S', CFTags.STEEL_SHEETS));
        shaped(provider, CFBlocks.BREEDING_BLANKET, 16, r -> r
                .pattern("SLS").pattern("LPL").pattern("SLS")
                .define('S', CFTags.STEEL_SHEETS).define('L', CFItems.LITHIUM_CERAMIC).define('P', AllBlocks.FLUID_PIPE));
        shaped(provider, CFBlocks.DIVERTOR, 8, r -> r
                .pattern("STS").pattern("TPT").pattern("STS")
                .define('S', CFTags.STEEL_SHEETS).define('T', CFItems.DIVERTOR_TILE).define('P', AllBlocks.FLUID_PIPE));

        // Machines of the belt: a flange, and what makes each of them different
        shaped(provider, CFItems.PORT_FLANGE, 1, r -> r
                .pattern("SGS").pattern("PWP").pattern("SGS")
                .define('S', CFTags.STEEL_SHEETS).define('G', Tags.Items.SLIMEBALLS).define('P', AllBlocks.FLUID_PIPE)
                .define('W', CFBlocks.REACTOR_WALL));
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
                .define('T', CFTags.STEEL_SHEETS).define('P', AllItems.PROPELLER));
        shaped(provider, CFBlocks.STEAM_BOILER, 2, r -> r
                .pattern("SCS").pattern("CTC").pattern("SCS")
                .define('S', CFTags.STEEL_SHEETS).define('C', COPPER_SHEET).define('T', AllBlocks.FLUID_TANK));
        shaped(provider, CFBlocks.STEAM_COLLECTOR, 2, r -> r
                .pattern("SPS").pattern("CTC").pattern("SPS")
                .define('S', CFTags.STEEL_SHEETS).define('P', AllBlocks.FLUID_PIPE).define('C', COPPER_SHEET)
                .define('T', AllBlocks.FLUID_TANK));
        shaped(provider, CFBlocks.HELIUM_LIQUEFIER, 1, r -> r
                .pattern("CPC").pattern("SRS").pattern("TUT")
                .define('C', COPPER_SHEET).define('P', AllBlocks.FLUID_PIPE).define('S', AllBlocks.SHAFT)
                .define('R', AllItems.PRECISION_MECHANISM).define('T', CFTags.STEEL_SHEETS).define('U', AllBlocks.MECHANICAL_PISTON));
        // Two shells, with nothing but wool in between
        shaped(provider, CFBlocks.CRYOSTAT, 2, r -> r
                .pattern("SWS").pattern("WTW").pattern("SWS")
                .define('S', CFTags.STEEL_SHEETS).define('W', ItemTags.WOOL).define('T', AllBlocks.FLUID_TANK));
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
                .pattern("CHC").pattern("CFC").pattern("CDC")
                .define('C', COPPER_SHEET).define('H', AllBlocks.CHUTE)
                .define('F', CFItems.PORT_FLANGE).define('D', CFBlocks.DIVERTOR));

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
                .define('S', STURDY_SHEET).define('I', CFTags.STEEL_SHEETS).define('V', AllBlocks.ITEM_VAULT));
        shaped(provider, CFBlocks.ELECTROLYZER, 1, r -> r
                .pattern("CEC").pattern("PKP").pattern("CSC")
                .define('C', COPPER_SHEET).define('E', AllItems.ELECTRON_TUBE).define('P', AllBlocks.FLUID_PIPE)
                .define('K', AllBlocks.COPPER_CASING).define('S', AllBlocks.SHAFT));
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
        // Steel is the gate to all of this: show the recipes once the player has some
        recipe.apply(ShapedRecipeBuilder.shaped(RecipeCategory.MISC, result, count))
                .unlockedBy("has_steel", RegistrateRecipeProvider.has(CFTags.STEEL_INGOTS))
                .save(provider);
    }

    private static TagKey<Item> plate(String metal) {
        return common("plates/" + metal);
    }

    private static TagKey<Item> common(String path) {
        return ItemTags.create(ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
