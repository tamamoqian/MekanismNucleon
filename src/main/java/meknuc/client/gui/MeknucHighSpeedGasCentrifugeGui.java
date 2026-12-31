package meknuc.client.gui;

import java.util.List;
import mekanism.api.text.EnumColor;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.IProgressInfoHandler;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.render.IFancyFontRenderer;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeLang;
import meknuc.client.jei.MeknucRecipeViewerTypes;
import meknuc.centrifuge.TileEntityHighSpeedGasCentrifuge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * 高速气体离心机 GUI，全部使用 Mekanism 标准机器元素。
 */
public class MeknucHighSpeedGasCentrifugeGui extends GuiConfigurableTile<TileEntityHighSpeedGasCentrifuge,
      MekanismTileContainer<TileEntityHighSpeedGasCentrifuge>> {

    public MeknucHighSpeedGasCentrifugeGui(MekanismTileContainer<TileEntityHighSpeedGasCentrifuge> container,
          Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
        imageWidth = 200;
        imageHeight = 194;
        titleLabelX = 64;
        titleLabelY = 4;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getEnergyUsed));

        addRenderableWidget(new GuiChemicalGauge(() -> tile.inputTank, () -> tile.getChemicalTanks(null),
              GaugeType.STANDARD, this, 14, 17))
              .setLabel(MeknucHighSpeedGasCentrifugeLang.GUI_INPUT.translate())
              .warning(WarningType.NO_MATCHING_RECIPE,
                    () -> tile.getStatus() == TileEntityHighSpeedGasCentrifuge.STATUS_NO_RECIPE);
        addOutputGauge(112, 16, 0, MeknucHighSpeedGasCentrifugeLang.GUI_OUTPUT_1);
        addOutputGauge(134, 16, 1, MeknucHighSpeedGasCentrifugeLang.GUI_OUTPUT_2);
        addOutputGauge(156, 16, 2, MeknucHighSpeedGasCentrifugeLang.GUI_OUTPUT_3);

        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 180, 18, 55))
              .warning(WarningType.NOT_ENOUGH_ENERGY,
                    () -> tile.getStatus() == TileEntityHighSpeedGasCentrifuge.STATUS_NO_ENERGY);

        addRenderableWidget(new GuiProgress(new IProgressInfoHandler() {
            @Override
            public double getProgress() {
                return tile.getProgressPercent() / 100.0D;
            }

            @Override
            public boolean isActive() {
                return true;
            }
        }, ProgressType.LARGE_RIGHT, this, 46, 46).recipeViewerCategories(
              MeknucRecipeViewerTypes.HIGH_SPEED_GAS_CENTRIFUGE));

        addRenderableWidget(new GuiInnerScreen(this, 46, 24, 48, 20));
    }

    private void addOutputGauge(int x, int y, int outputIndex, MeknucHighSpeedGasCentrifugeLang label) {
        addRenderableWidget(new GuiChemicalGauge(
              () -> outputTank(outputIndex),
              () -> tile.getChemicalTanks(null),
              GaugeType.STANDARD, this, x, y))
              .setLabel(label.translate())
              .warning(WarningType.NO_SPACE_IN_OUTPUT,
                    () -> tile.getStatus() == TileEntityHighSpeedGasCentrifuge.STATUS_OUTPUT_FULL);
    }

    private mekanism.api.chemical.IChemicalTank outputTank(int index) {
        return switch (index) {
            case 0 -> tile.outputTank1;
            case 1 -> tile.outputTank2;
            default -> tile.outputTank3;
        };
    }

    private List<Component> statusLines() {
        Component status = switch (tile.getStatus()) {
            case TileEntityHighSpeedGasCentrifuge.STATUS_RUNNING ->
                  MeknucHighSpeedGasCentrifugeLang.GUI_STATUS_RUNNING.translate(EnumColor.BRIGHT_GREEN);
            case TileEntityHighSpeedGasCentrifuge.STATUS_NO_RECIPE ->
                  MeknucHighSpeedGasCentrifugeLang.GUI_STATUS_NO_RECIPE.translate(EnumColor.GRAY);
            case TileEntityHighSpeedGasCentrifuge.STATUS_OUTPUT_FULL ->
                  MeknucHighSpeedGasCentrifugeLang.GUI_STATUS_OUTPUT_FULL.translate(EnumColor.RED);
            case TileEntityHighSpeedGasCentrifuge.STATUS_NO_ENERGY ->
                  MeknucHighSpeedGasCentrifugeLang.GUI_STATUS_NO_ENERGY.translate(EnumColor.RED);
            default -> MeknucHighSpeedGasCentrifugeLang.GUI_STATUS_IDLE.translate(EnumColor.GRAY);
        };
        return List.of(status, Component.literal(tile.getProgressPercent() + "%"));
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        int y = 27;
        for (Component line : statusLines()) {
            drawScaledScrollingString(guiGraphics, line, 46, y, 94, y + 9, IFancyFontRenderer.TextAlignment.CENTER,
                  screenTextColor(), false, 0.65F, getTimeOpened());
            y += 10;
        }
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }
}
