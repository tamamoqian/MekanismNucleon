package meknuc.client.gui;

import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.IProgressInfoHandler;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import meknuc.newmachine.TileEntityNewMachine;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/**
 * 乏燃料处置室 GUI：1 物品输入、1 物品输出、1 对化学品仪表与容器槽、能量槽。
 */
public class MeknucNewMachineGui extends GuiConfigurableTile<TileEntityNewMachine,
      MekanismTileContainer<TileEntityNewMachine>> {

    public MeknucNewMachineGui(MekanismTileContainer<TileEntityNewMachine> container, Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
        imageHeight = 176;
        titleLabelX = 8;
        titleLabelY = 4;
        inventoryLabelY = imageHeight - 94;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getEnergyUsed));

        addRenderableWidget(new GuiProgress(new IProgressInfoHandler() {
            @Override
            public double getProgress() {
                return tile.getProgressPercent() / 100.0D;
            }

            @Override
            public boolean isActive() {
                return true;
            }
        }, ProgressType.LARGE_RIGHT, this, 60, 18))
              .warning(WarningType.NO_MATCHING_RECIPE,
                    () -> tile.getStatus() == TileEntityNewMachine.STATUS_NO_RECIPE)
              .warning(WarningType.NO_SPACE_IN_OUTPUT,
                    () -> tile.getStatus() == TileEntityNewMachine.STATUS_OUTPUT_FULL);

        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 170, 16))
              .warning(WarningType.NOT_ENOUGH_ENERGY,
                    () -> tile.getStatus() == TileEntityNewMachine.STATUS_NO_ENERGY);

        addRenderableWidget(new GuiChemicalGauge(() -> tile.chemicalInputTank,
              () -> tile.getChemicalTanks(null), GaugeType.STANDARD, this, 6, 16))
              .warning(WarningType.NO_MATCHING_RECIPE,
                    () -> tile.getStatus() == TileEntityNewMachine.STATUS_NO_RECIPE);

        addRenderableWidget(new GuiChemicalGauge(() -> tile.chemicalOutputTank,
              () -> tile.getChemicalTanks(null), GaugeType.STANDARD, this, 150, 16))
              .warning(WarningType.NO_SPACE_IN_OUTPUT,
                    () -> tile.getStatus() == TileEntityNewMachine.STATUS_OUTPUT_FULL);
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }
}
