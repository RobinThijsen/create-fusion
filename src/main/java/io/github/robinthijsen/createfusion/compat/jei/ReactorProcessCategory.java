package io.github.robinthijsen.createfusion.compat.jei;

import io.github.robinthijsen.createfusion.CreateFusion;
import io.github.robinthijsen.createfusion.registry.CFBlocks;
import io.github.robinthijsen.createfusion.registry.CFLang;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

class ReactorProcessCategory implements IRecipeCategory<ReactorProcess> {
    static final RecipeType<ReactorProcess> TYPE = RecipeType.create(CreateFusion.ID, "process", ReactorProcess.class);
    private static final int WIDTH = 160;
    private static final int ROW = 21;

    private final IDrawable icon;
    private final IDrawable arrow;

    ReactorProcessCategory(IGuiHelper gui) {
        icon = gui.createDrawableItemStack(CFBlocks.REACTOR_CONTROLLER.asStack());
        arrow = gui.getRecipeArrow();
    }

    @Override
    public RecipeType<ReactorProcess> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return CFLang.translate("jei.title").component();
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return 64;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, ReactorProcess process, IFocusGroup focuses) {
        int x = 41;
        for (ItemStack stack : process.items()) {
            builder.addInputSlot(x, ROW).setStandardSlotBackground().addItemStack(stack);
            x -= 20;
        }
        for (FluidStack stack : process.fluids()) {
            fluid(builder.addInputSlot(x, ROW), stack);
            x -= 20;
        }
        builder.addSlot(RecipeIngredientRole.CATALYST, 72, 1).addItemStack(process.machine());
        if (!process.result().isEmpty())
            builder.addOutputSlot(103, ROW).setStandardSlotBackground().addItemStack(process.result());
        if (!process.fluidResult().isEmpty())
            fluid(builder.addOutputSlot(process.result().isEmpty() ? 103 : 123, ROW), process.fluidResult());
    }

    private static void fluid(IRecipeSlotBuilder slot, FluidStack stack) {
        slot.setStandardSlotBackground()
                .setFluidRenderer(stack.getAmount(), false, 16, 16)
                .addFluidStack(stack.getFluid(), stack.getAmount());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, ReactorProcess process, IFocusGroup focuses) {
        builder.addDrawable(arrow).setPosition(69, ROW);
        builder.addText(process.note(), WIDTH, 22).setPosition(0, 43).setColor(0xFF404040);
    }
}
