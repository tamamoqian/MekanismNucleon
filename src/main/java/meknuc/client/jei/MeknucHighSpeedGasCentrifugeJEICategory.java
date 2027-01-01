package meknuc.client.jei;

import java.util.List;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.text.EnumColor;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.gauge.GuiGauge;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.RecipeViewerUtils;
import mekanism.client.recipe_viewer.jei.HolderRecipeCategory;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.client.render.IFancyFontRenderer;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.tile.component.config.DataType;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeLang;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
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
        this.input = (GuiGauge<?>) this.addElement(
              GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.INPUT), this, 6, 2));
        this.outputs[0] = (GuiGauge<?>) this.addElement(
              GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT_1), this, 100, 2));
        this.outputs[1] = (GuiGauge<?>) this.addElement(
              GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT_2), this, 122, 2));
        this.outputs[2] = (GuiGauge<?>) this.addElement(
              GuiChemicalGauge.getDummy(GaugeType.STANDARD.with(DataType.OUTPUT), this, 144, 2));
        this.addSimpleProgress(ProgressType.LARGE_RIGHT, 26, 22);
        this.addSlot(SlotType.INPUT, 7, 60).with(SlotOverlay.MINUS);
        this.addSlot(SlotType.OUTPUT, 101, 60).with(SlotOverlay.PLUS);
        this.addSlot(SlotType.OUTPUT, 123, 60).with(SlotOverlay.PLUS);
        this.addSlot(SlotType.OUTPUT, 145, 60).with(SlotOverlay.PLUS);
        this.addSlot(SlotType.POWER, 52, 60).with(SlotOverlay.POWER);
        this.addElement(new GuiVerticalPowerBar(this, RecipeViewerUtils.FULL_BAR, 166, 4, 52));
        this.addElement(new GuiInnerScreen(this, 26, 2, 44, 16) {
            @Override
            public void renderForeground(GuiGraphics guiGraphics, int mouseX, int mouseY) {
                super.renderForeground(guiGraphics, mouseX, mouseY);
                Component text = MeknucHighSpeedGasCentrifugeLang.GUI_STATUS_RUNNING.translate(EnumColor.BRIGHT_GREEN);
                int y = this.relativeY + 4;
                this.drawScaledScrollingString(guiGraphics, text, this.relativeX, y, this.relativeX + this.getWidth(),
                      y + 9, IFancyFontRenderer.TextAlignment.CENTER, this.screenTextColor(), false, 0.65F,
                      this.getTimeOpened());
            }
        });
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
