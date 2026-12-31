package meknuc.client.gui;

import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.IProgressInfoHandler;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.client.gui.element.tab.window.GuiSideConfigurationTab;
import mekanism.client.gui.element.tab.window.GuiTransporterConfigTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import meknuc.fuelassembly.TileEntityFuelRodAssembly;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class MeknucFuelRodAssemblyGui extends GuiMekanismTile<TileEntityFuelRodAssembly,
      MekanismTileContainer<TileEntityFuelRodAssembly>> {

    private GuiSideConfigurationTab<TileEntityFuelRodAssembly> sideConfigTab;
    private GuiTransporterConfigTab<TileEntityFuelRodAssembly> transporterConfigTab;

    public MeknucFuelRodAssemblyGui(MekanismTileContainer<TileEntityFuelRodAssembly> container, Inventory inv,
          Component title) {
        super(container, inv, title);
        dynamicSlots = true;
        titleLabelX = 64;
        titleLabelY = 8;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        sideConfigTab = addRenderableWidget(new MeknucFuelAssemblySideConfigurationTab(this, tile, () -> sideConfigTab));
        transporterConfigTab = addRenderableWidget(new GuiTransporterConfigTab<>(this, tile, () -> transporterConfigTab));
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getEnergyUsed));
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 164, 9, 58))
              .warning(WarningType.NOT_ENOUGH_ENERGY,
                    () -> tile.getStatus() == TileEntityFuelRodAssembly.STATUS_NO_ENERGY);
        addRenderableWidget(new GuiProgress(new IProgressInfoHandler() {
            @Override
            public double getProgress() {
                return tile.getProgressPercent() / 100.0D;
            }

            @Override
            public boolean isActive() {
                return true;
            }
        }, ProgressType.LARGE_RIGHT, this, 58, 34))
              .warning(WarningType.NO_MATCHING_RECIPE,
                    () -> tile.getStatus() == TileEntityFuelRodAssembly.STATUS_NO_RECIPE)
              .warning(WarningType.NO_SPACE_IN_OUTPUT,
                    () -> tile.getStatus() == TileEntityFuelRodAssembly.STATUS_OUTPUT_FULL);
    }

    @Override
    protected void drawForegroundText(@NotNull GuiGraphics guiGraphics, int mouseX, int mouseY) {
        renderTitleText(guiGraphics);
        renderInventoryText(guiGraphics);
        super.drawForegroundText(guiGraphics, mouseX, mouseY);
    }
}
