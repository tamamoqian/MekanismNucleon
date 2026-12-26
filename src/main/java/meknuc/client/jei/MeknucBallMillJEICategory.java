package meknuc.client.jei;

import java.util.List;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import meknuc.ballmill.MeknucBallMillRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * JEI：球磨机配方，使用 Mekanism 的 HolderRecipeCategory / 槽位 / 箭头风格。
 */
public class MeknucBallMillJEICategory extends HolderRecipeCategory<MeknucBallMillRecipe> {

    public static final IRecipeViewerRecipeType<MeknucBallMillRecipe> VIEWER_TYPE =
          MeknucRecipeViewerTypes.BALL_MILL;
    public static final RecipeType<RecipeHolder<MeknucBallMillRecipe>> RECIPE_TYPE =
          MekanismJEI.holderRecipeType(VIEWER_TYPE);

    private final GuiSlot[] inputSlots = new GuiSlot[4];
    private final GuiSlot outputSlot;

    public MeknucBallMillJEICategory(IGuiHelper helper, IRecipeViewerRecipeType<MeknucBallMillRecipe> recipeType) {
        super(helper, recipeType);
        this.inputSlots[0] = this.addSlot(SlotType.INPUT, 46, 17).with(SlotOverlay.MINUS);
        this.inputSlots[1] = this.addSlot(SlotType.INPUT, 64, 17).with(SlotOverlay.MINUS);
        this.inputSlots[2] = this.addSlot(SlotType.INPUT, 46, 35).with(SlotOverlay.MINUS);
        this.inputSlots[3] = this.addSlot(SlotType.INPUT, 64, 35).with(SlotOverlay.MINUS);
        this.outputSlot = this.addSlot(SlotType.OUTPUT, 116, 35).with(SlotOverlay.PLUS);
        this.addConstantProgress(ProgressType.RIGHT, 86, 38);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MeknucBallMillRecipe> holder,
          IFocusGroup focusGroup) {
        MeknucBallMillRecipe recipe = holder.value();
        List<ItemStackIngredient> ingredients = recipe.inputs();
        List<Integer> bound = recipe.inputSlots();
        for (int i = 0; i < ingredients.size(); i++) {
            int slot = i;
            if (bound.size() == ingredients.size() && bound.get(i) >= 0 && bound.get(i) < inputSlots.length) {
                slot = bound.get(i);
            }
            this.initItem(builder, RecipeIngredientRole.INPUT, this.inputSlots[slot], ingredients.get(i).getRepresentations());
        }
        this.initItem(builder, RecipeIngredientRole.OUTPUT, this.outputSlot, List.of(recipe.output()));
    }
}
