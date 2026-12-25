package meknuc.client.jei;

import java.util.List;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import meknuc.Meknuc;
import meknuc.ballmill.MeknucBallMillLang;
import meknuc.ballmill.MeknucBallMillRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

/**
 * JEI：球磨机的 1~4 物品输入、单物品输出配方。
 */
public class MeknucBallMillJEICategory extends AbstractRecipeCategory<MeknucBallMillRecipe> {

    public static final RecipeType<MeknucBallMillRecipe> RECIPE_TYPE = RecipeType.create(
          Meknuc.MOD_ID, "ball_mill", MeknucBallMillRecipe.class);

    public MeknucBallMillJEICategory(IGuiHelper helper, IDrawable icon) {
        super(RECIPE_TYPE, MeknucBallMillLang.JEI_TITLE.translate(), icon, 150, 78);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MeknucBallMillRecipe recipe, IFocusGroup focusGroup) {
        List<ItemStackIngredient> inputs = recipe.inputs();
        for (int i = 0; i < inputs.size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, 10 + (i % 2) * 22, 8 + (i / 2) * 22)
                  .addItemStacks(inputs.get(i).getRepresentations());
        }
        builder.addSlot(RecipeIngredientRole.OUTPUT, 96, 20)
              .addItemStack(recipe.output());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MeknucBallMillRecipe recipe, IFocusGroup focusGroup) {
        builder.addRecipeArrowWidget().setPosition(60, 20);
    }
}
