package io.github.robinthijsen.createfusion.compat.jei;

import java.util.List;

import com.simibubi.create.AllItems;

import io.github.robinthijsen.createfusion.CFConfig;
import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.material.WireDrawerBlockEntity;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFFluids;
import io.github.robinthijsen.createfusion.registry.CFItems;
import io.github.robinthijsen.createfusion.registry.CFLang;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/** Shows what the machines of this mod do. Create already shows the mixing, pressing and crushing recipes. */
@JeiPlugin
public class CFJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return CreateFusion.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        registration.addRecipeCategories(new ReactorProcessCategory(registration.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        Component lifetime = note("lining", duration(CFConfig.LINING_LIFETIME.get()));
        Component cooling = note("cooling", duration(CFConfig.COOLING_TIME.get()));
        registration.addRecipes(ReactorProcessCategory.TYPE, List.of(
                new ReactorProcess(CFBlocks.WIRE_DRAWER.asStack(), List.of(AllItems.COPPER_SHEET.asStack()), List.of(),
                        CFItems.COPPER_WIRE.asStack(WireDrawerBlockEntity.WIRES_PER_SHEET), FluidStack.EMPTY, note("wire")),
                new ReactorProcess(CFBlocks.ELECTROLYZER.asStack(), List.of(),
                        List.of(CFFluids.stack(CFFluids.HEAVY_WATER, 1000)), ItemStack.EMPTY,
                        CFFluids.stack(CFFluids.DEUTERIUM, 1000), note("electrolysis")),
                new ReactorProcess(CFBlocks.BLANKET_PORT.asStack(), List.of(CFItems.LITHIUM_DUST.asStack()), List.of(),
                        ItemStack.EMPTY, CFFluids.stack(CFFluids.TRITIUM, 100), note("breeding")),
                new ReactorProcess(CFBlocks.FUEL_INJECTOR.asStack(), List.of(),
                        List.of(CFFluids.stack(CFFluids.TRITIUM, 100), CFFluids.stack(CFFluids.DEUTERIUM, 100)),
                        ItemStack.EMPTY, CFFluids.stack(CFFluids.HELIUM, 40), note("fusion")),
                new ReactorProcess(CFBlocks.REACTOR_WALL.asStack(), List.of(), List.of(new FluidStack(Fluids.WATER, 1000)),
                        ItemStack.EMPTY, CFFluids.stack(CFFluids.HOT_WATER, 1000), note("heating")),
                new ReactorProcess(CFBlocks.STEAM_BOILER.asStack(), List.of(), List.of(CFFluids.stack(CFFluids.HOT_WATER, 1000)),
                        CFBlocks.FUSION_TURBINE.asStack(), FluidStack.EMPTY, note("boiling")),
                new ReactorProcess(CFBlocks.STEAM_COLLECTOR.asStack(), List.of(CFBlocks.FUSION_TURBINE.asStack()), List.of(),
                        ItemStack.EMPTY, new FluidStack(Fluids.WATER, 1000), note("collecting")),
                new ReactorProcess(CFBlocks.HELIUM_LIQUEFIER.asStack(), List.of(), List.of(CFFluids.stack(CFFluids.HELIUM, 1000)),
                        CFBlocks.CRYOSTAT.asStack(), CFFluids.stack(CFFluids.LIQUID_HELIUM, 1000), note("liquefying")),
                new ReactorProcess(CFBlocks.SUPERCONDUCTING_TOROIDAL_COIL.asStack(), List.of(),
                        List.of(CFFluids.stack(CFFluids.LIQUID_HELIUM, 1000)), ItemStack.EMPTY,
                        CFFluids.stack(CFFluids.HELIUM, 1000), note("magnets")),
                new ReactorProcess(CFBlocks.DIVERTOR_PORT.asStack(), List.of(CFItems.REACTOR_LINING.asStack()), List.of(),
                        CFItems.ACTIVATED_LINING.asStack(), FluidStack.EMPTY, lifetime),
                new ReactorProcess(CFBlocks.COOLING_CASK.asStack(), List.of(CFItems.ACTIVATED_LINING.asStack()), List.of(),
                        CFItems.SPENT_LINING.asStack(), FluidStack.EMPTY, cooling),
                new ReactorProcess(CFBlocks.COOLING_CASK.asStack(), List.of(CFBlocks.ACTIVATED_REACTOR_WALL.asStack()),
                        List.of(), CFItems.SPENT_LINING.asStack(2), FluidStack.EMPTY, cooling)));
        registration.addIngredientInfo(CFBlocks.REACTOR_CONTROLLER, CFLang.translate("jei.controller").component());
        registration.addIngredientInfo(CFBlocks.TUNGSTEN_ORE, CFLang.translate("jei.tungsten_ore").component());
        registration.addIngredientInfo(CFItems.SUPERCONDUCTING_TAPE, CFLang.translate("jei.superconducting_tape").component());
        registration.addIngredientInfo(CFItems.PURE_LINING, CFLang.translate("jei.pure_lining").component());
        registration.addIngredientInfo(CFBlocks.ACTIVATED_REACTOR_WALL, CFLang.translate("jei.activated_wall").component());
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(ReactorProcessCategory.TYPE, CFBlocks.WIRE_DRAWER, CFBlocks.ELECTROLYZER, CFBlocks.BLANKET_PORT,
                CFBlocks.FUEL_INJECTOR, CFBlocks.REACTOR_WALL,
                CFBlocks.STEAM_BOILER, CFBlocks.STEAM_COLLECTOR, CFBlocks.HELIUM_LIQUEFIER, CFBlocks.DIVERTOR_PORT, CFBlocks.COOLING_CASK);
    }

    private static Component note(String key, Object... args) {
        return CFLang.translate("jei." + key, args).component();
    }

    private static String duration(int seconds) {
        return String.format("%d:%02d", seconds / 60, seconds % 60);
    }
}
