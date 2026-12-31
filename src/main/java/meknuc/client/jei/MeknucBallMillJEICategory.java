package meknuc.client.jei;

import java.util.List;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.client.gui.element.GuiUpArrow;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.RecipeViewerUtils;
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
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * JEI：球磨机配方，使用 Mekanism 的 HolderRecipeCategory / 槽位 / 箭头风格。
 */
public class MeknucBallMillJEICategory extends HolderRecipeCategory<MeknucBallMillRecipe> {

    public static final IRecipeViewerRecipeType<MeknucBallMillRecipe> VIEWER_TYPE =
          MeknucRecipeViewerTypes.BALL_MILL;
    public static final RecipeType<RecipeHolder<MeknucBallMillRecipe>> RECIPE_TYPE =
          MekanismJEI.holderRecipeType(VIEWER_TYPE);

    private final GuiSlot inputSlot;
    private final GuiSlot outputSlot1;
    private final GuiSlot outputSlot2;

    public MeknucBallMillJEICategory(IGuiHelper helper, IRecipeViewerRecipeType<MeknucBallMillRecipe> recipeType) {
        super(helper, recipeType);
        this.addElement(new GuiUpArrow(this, 68, 38));
        this.inputSlot = this.addSlot(SlotType.INPUT, 64, 17).with(SlotOverlay.MINUS);
        this.outputSlot1 = this.addSlot(SlotType.OUTPUT, 116, 35).with(SlotOverlay.PLUS);
        this.outputSlot2 = this.addSlot(SlotType.OUTPUT, 136, 35).with(SlotOverlay.PLUS);
        this.addSlot(SlotType.POWER, 64, 53).with(SlotOverlay.POWER);
        this.addElement(new GuiVerticalPowerBar(this, RecipeViewerUtils.FULL_BAR, 164, 16));
        this.addSimpleProgress(ProgressType.BAR, 86, 38);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MeknucBallMillRecipe> holder,
          IFocusGroup focusGroup) {
        MeknucBallMillRecipe recipe = holder.value();
        ItemStackIngredient input = recipe.input();
        this.initItem(builder, RecipeIngredientRole.INPUT, this.inputSlot, input.getRepresentations());
        List<ItemStack> outputs = recipe.outputs();
        this.initItem(builder, RecipeIngredientRole.OUTPUT, this.outputSlot1, List.of(outputs.get(0)));
        if (outputs.size() > 1) {
            this.initItem(builder, RecipeIngredientRole.OUTPUT, this.outputSlot2, List.of(outputs.get(1)));
        }
    }
}
