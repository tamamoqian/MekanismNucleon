package meknuc.client.jei;

import java.util.List;
import mekanism.api.chemical.ChemicalStack;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.tile.component.config.DataType;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * JEI：高速气体离心机配方，使用 Mekanism 的 HolderRecipeCategory / 化工量表 / 槽位 / 箭头风格。
 */
public class MeknucHighSpeedGasCentrifugeJEICategory
      extends HolderRecipeCategory<MeknucHighSpeedGasCentrifugeRecipe> {

    public static final IRecipeViewerRecipeType<MeknucHighSpeedGasCentrifugeRecipe> VIEWER_TYPE =
          MeknucRecipeViewerTypes.HIGH_SPEED_GAS_CENTRIFUGE;
    public static final RecipeType<RecipeHolder<MeknucHighSpeedGasCentrifugeRecipe>> RECIPE_TYPE =
          MekanismJEI.holderRecipeType(VIEWER_TYPE);

    private final GuiGauge<?> input;
    private final GuiGauge<?>[] outputs = new GuiGauge<?>[3];

    public MeknucHighSpeedGasCentrifugeJEICategory(IGuiHelper helper,
          IRecipeViewerRecipeType<MeknucHighSpeedGasCentrifugeRecipe> recipeType) {
        super(helper, recipeType);
        this.addSlot(SlotType.INPUT, 5, 56).with(SlotOverlay.MINUS);
        this.addSlot(SlotType.OUTPUT, 155, 56).with(SlotOverlay.PLUS);
        this.input = (GuiGauge<?>) this.addElement(
              GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, 21, 13));
        this.outputs[0] = (GuiGauge<?>) this.addElement(
              GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT_1), this, 96, 13));
        this.outputs[1] = (GuiGauge<?>) this.addElement(
              GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT_2), this, 116, 13));
        this.outputs[2] = (GuiGauge<?>) this.addElement(
              GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT), this, 136, 13));
        this.addConstantProgress(ProgressType.LARGE_RIGHT, 53, 40);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<MeknucHighSpeedGasCentrifugeRecipe> holder,
          IFocusGroup focusGroup) {
        MeknucHighSpeedGasCentrifugeRecipe recipe = holder.value();
        this.initChemical(builder, RecipeIngredientRole.INPUT, this.input, recipe.getInput().getRepresentations());
        List<ChemicalStack> outputs = recipe.outputs();
        List<Integer> slots = recipe.outputSlots();
        for (int i = 0; i < outputs.size(); i++) {
            int slot = i < slots.size() ? slots.get(i) : i;
            if (slot >= 0 && slot < this.outputs.length) {
                this.initChemical(builder, RecipeIngredientRole.OUTPUT, this.outputs[slot], List.of(outputs.get(i)));
            }
        }
    }
}
