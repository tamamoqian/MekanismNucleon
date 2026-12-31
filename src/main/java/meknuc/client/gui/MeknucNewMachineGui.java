package meknuc.client.gui;

import mekanism.api.chemical.IChemicalTank;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.client.gui.GuiConfigurableTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.gauge.GaugeType;
import mekanism.client.gui.element.gauge.GuiChemicalGauge;
import mekanism.client.gui.element.gauge.GuiFluidGauge;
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
 * 乏燃料处置室 GUI：物品 4 入 4 出，化学品与流体各 4 组仪表与容器槽。
 */
public class MeknucNewMachineGui extends GuiConfigurableTile<TileEntityNewMachine,
      MekanismTileContainer<TileEntityNewMachine>> {

    public MeknucNewMachineGui(MekanismTileContainer<TileEntityNewMachine> container, Inventory inv, Component title) {
        super(container, inv, title);
        dynamicSlots = true;
        imageHeight = 306;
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
        }, ProgressType.LARGE_RIGHT, this, 64, 18))
              .warning(WarningType.NO_MATCHING_RECIPE,
                    () -> tile.getStatus() == TileEntityNewMachine.STATUS_NO_RECIPE)
              .warning(WarningType.NO_SPACE_IN_OUTPUT,
                    () -> tile.getStatus() == TileEntityNewMachine.STATUS_OUTPUT_FULL);

        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 156, 56))
              .warning(WarningType.NOT_ENOUGH_ENERGY,
                    () -> tile.getStatus() == TileEntityNewMachine.STATUS_NO_ENERGY);

        int[] left = {8, 26, 44, 62};
        int[] right = {80, 98, 116, 134};
        for (int i = 0; i < 4; i++) {
            final int index = i;
            addRenderableWidget(new GuiChemicalGauge(() -> chemicalInputTank(index),
                  () -> tile.getChemicalTanks(null), GaugeType.STANDARD, this, left[index], 56))
                  .warning(WarningType.NO_MATCHING_RECIPE,
                        () -> tile.getStatus() == TileEntityNewMachine.STATUS_NO_RECIPE);
            addRenderableWidget(new GuiChemicalGauge(() -> chemicalOutputTank(index),
                  () -> tile.getChemicalTanks(null), GaugeType.STANDARD, this, right[index], 56))
                  .warning(WarningType.NO_SPACE_IN_OUTPUT,
                        () -> tile.getStatus() == TileEntityNewMachine.STATUS_OUTPUT_FULL);
            addRenderableWidget(new GuiFluidGauge(() -> fluidInputTank(index),
                  () -> tile.getFluidTanks(null), GaugeType.STANDARD, this, left[index], 132));
            addRenderableWidget(new GuiFluidGauge(() -> fluidOutputTank(index),
                  () -> tile.getFluidTanks(null), GaugeType.STANDARD, this, right[index], 132));
        }
    }

    private IChemicalTank chemicalInputTank(int index) {
        return switch (index) {
            case 1 -> tile.chemicalInputTank2;
            case 2 -> tile.chemicalInputTank3;
            case 3 -> tile.chemicalInputTank4;
            default -> tile.chemicalInputTank1;
        };
    }

    private IChemicalTank chemicalOutputTank(int index) {
        return switch (index) {
            case 1 -> tile.chemicalOutputTank2;
            case 2 -> tile.chemicalOutputTank3;
            case 3 -> tile.chemicalOutputTank4;
            default -> tile.chemicalOutputTank1;
        };
    }

    private IExtendedFluidTank fluidInputTank(int index) {
        return switch (index) {
            case 1 -> tile.fluidInputTank2;
            case 2 -> tile.fluidInputTank3;
            case 3 -> tile.fluidInputTank4;
            default -> tile.fluidInputTank1;
        };
    }

    private IExtendedFluidTank fluidOutputTank(int index) {
        return switch (index) {
            case 1 -> tile.fluidOutputTank2;
            case 2 -> tile.fluidOutputTank3;
            case 3 -> tile.fluidOutputTank4;
            default -> tile.fluidOutputTank1;
        };
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }
}
