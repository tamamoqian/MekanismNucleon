package meknuc.client.jei;

import mekanism.client.recipe_viewer.jei.MekanismJEI;
import meknuc.Meknuc;
import meknuc.fuelassembly.MeknucFuelRodAssemblyLang;
import meknuc.fuelassembly.MeknucFuelRodAssemblyRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

public class MeknucFuelRodAssemblyJEICategory extends AbstractRecipeCategory<MeknucFuelRodAssemblyRecipe> {
    public static final RecipeType<MeknucFuelRodAssemblyRecipe> RECIPE_TYPE = RecipeType.create(
          Meknuc.MOD_ID, "fuel_rod_assembly", MeknucFuelRodAssemblyRecipe.class);

    public MeknucFuelRodAssemblyJEICategory(IGuiHelper helper, IDrawable icon) {
        super(RECIPE_TYPE, MeknucFuelRodAssemblyLang.JEI_TITLE.translate(), icon, 170, 70);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MeknucFuelRodAssemblyRecipe recipe, IFocusGroup focusGroup) {
        builder.addSlot(RecipeIngredientRole.INPUT, 8, 18)
              .addItemStacks(recipe.emptyFuel().getRepresentations());
        builder.addSlot(RecipeIngredientRole.INPUT, 30, 18)
              .addItemStacks(recipe.material().getRepresentations());
        recipe.material2().ifPresent(material -> builder.addSlot(RecipeIngredientRole.INPUT, 52, 18)
              .addItemStacks(material.getRepresentations()));
        recipe.material3().ifPresent(material -> builder.addSlot(RecipeIngredientRole.INPUT, 74, 18)
              .addItemStacks(material.getRepresentations()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 126, 18).addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MeknucFuelRodAssemblyRecipe recipe,
          IFocusGroup focusGroup) {
        builder.addRecipeArrowWidget().setPosition(96, 18);
    }
}
