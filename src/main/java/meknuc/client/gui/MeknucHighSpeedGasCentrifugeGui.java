package meknuc.client.gui;

import java.util.List;
import mekanism.api.text.EnumColor;
import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.GuiInnerScreen;
import mekanism.client.gui.element.bar.GuiHorizontalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.IProgressInfoHandler;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeLang;
import meknuc.centrifuge.TileEntityHighSpeedGasCentrifuge;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * 高速气体离心机 GUI，全部使用 Mekanism 标准机器元素。
 */
public class MeknucHighSpeedGasCentrifugeGui extends GuiMekanismTile<TileEntityHighSpeedGasCentrifuge,
      MekanismTileContainer<TileEntityHighSpeedGasCentrifuge>> {

    public MeknucHighSpeedGasCentrifugeGui(MekanismTileContainer<TileEntityHighSpeedGasCentrifuge> container,
          Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getEnergyUsed));

        addRenderableWidget(new GuiChemicalGauge(() -> tile.inputTank, () -> tile.getChemicalTanks(null),
              GaugeType.SMALL, this, 25, 13))
              .setLabel(MeknucHighSpeedGasCentrifugeLang.GUI_INPUT.translate())
              .warning(WarningType.NO_MATCHING_RECIPE,
                    () -> tile.getStatus() == TileEntityHighSpeedGasCentrifuge.STATUS_NO_RECIPE);
        addOutputGauge(76, 0, MeknucHighSpeedGasCentrifugeLang.GUI_OUTPUT_1);
        addOutputGauge(98, 1, MeknucHighSpeedGasCentrifugeLang.GUI_OUTPUT_2);
        addOutputGauge(120, 2, MeknucHighSpeedGasCentrifugeLang.GUI_OUTPUT_3);

        addRenderableWidget(new GuiHorizontalPowerBar(this, tile.getEnergyContainer(), 115, 75))
              .warning(WarningType.NOT_ENOUGH_ENERGY,
                    () -> tile.getStatus() == TileEntityHighSpeedGasCentrifuge.STATUS_NO_ENERGY);

        addRenderableWidget(new GuiProgress(new IProgressInfoHandler() {
            @Override
            public double getProgress() {
                return tile.getProgressPercent() / 100.0D;
            }

            @Override
            public boolean isActive() {
                return tile.getActive();
            }
        }, ProgressType.LARGE_RIGHT, this, 48, 40));

        addRenderableWidget(new GuiInnerScreen(this, 46, 18, 26, 20, this::statusLines)
              .spacing(1)
              .textScale(0.65F));
    }

    private void addOutputGauge(int x, int outputIndex, MeknucHighSpeedGasCentrifugeLang label) {
        addRenderableWidget(new GuiChemicalGauge(
              () -> outputTank(outputIndex),
              () -> tile.getChemicalTanks(null),
              GaugeType.SMALL, this, x, 13))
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
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }
}
