package meknuc.client.jei;

import java.util.List;
import mekanism.api.chemical.ChemicalStack;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import meknuc.Meknuc;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeLang;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;

/**
 * JEI：高速气体离心机的一进三出气体配方。
 */
public class MeknucHighSpeedGasCentrifugeJEICategory
      extends AbstractRecipeCategory<MeknucHighSpeedGasCentrifugeRecipe> {

    public static final RecipeType<MeknucHighSpeedGasCentrifugeRecipe> RECIPE_TYPE = RecipeType.create(
          Meknuc.MOD_ID, "high_speed_gas_centrifuge", MeknucHighSpeedGasCentrifugeRecipe.class);

    private static final int INPUT_X = 8;
    private static final int OUTPUT_X = 96;
    private static final int ROW_Y = 8;
    private static final int ROW_HEIGHT = 22;

    public MeknucHighSpeedGasCentrifugeJEICategory(IGuiHelper helper, IDrawable icon) {
        super(RECIPE_TYPE, MeknucHighSpeedGasCentrifugeLang.JEI_TITLE.translate(), icon, 160, 82);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MeknucHighSpeedGasCentrifugeRecipe recipe,
          IFocusGroup focusGroup) {
        List<ChemicalStack> inputs = recipe.getInput().getRepresentations();
        for (int i = 0; i < inputs.size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, ROW_Y + i * ROW_HEIGHT)
                  .addIngredient(MekanismJEI.TYPE_CHEMICAL, inputs.get(i));
        }
        List<ChemicalStack> outputs = recipe.outputs();
        for (int i = 0; i < outputs.size(); i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, ROW_Y + i * ROW_HEIGHT)
                  .addIngredient(MekanismJEI.TYPE_CHEMICAL, outputs.get(i));
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MeknucHighSpeedGasCentrifugeRecipe recipe,
          IFocusGroup focusGroup) {
        builder.addRecipeArrowWidget().setPosition(46, 20);
    }
}
