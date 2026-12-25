package meknuc.client.gui;

import mekanism.client.gui.GuiMekanismTile;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.GuiProgress;
import mekanism.client.gui.element.progress.IProgressInfoHandler;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.tab.GuiEnergyTab;
import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.inventory.warning.WarningTracker.WarningType;
import meknuc.fuelassembly.TileEntityFuelRodAssembly;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

public class MeknucFuelRodAssemblyGui extends GuiMekanismTile<TileEntityFuelRodAssembly,
      MekanismTileContainer<TileEntityFuelRodAssembly>> {

    public MeknucFuelRodAssemblyGui(MekanismTileContainer<TileEntityFuelRodAssembly> container, Inventory inv,
          Component title) {
        super(container, inv, title);
        dynamicSlots = true;
    }

    @Override
    protected void addGuiElements() {
        super.addGuiElements();
        addRenderableWidget(new GuiEnergyTab(this, tile.getEnergyContainer(), tile::getEnergyUsed));
        addRenderableWidget(new GuiVerticalPowerBar(this, tile.getEnergyContainer(), 164, 16))
              .warning(WarningType.NOT_ENOUGH_ENERGY,
                    () -> tile.getStatus() == TileEntityFuelRodAssembly.STATUS_NO_ENERGY);
        addRenderableWidget(new GuiProgress(new IProgressInfoHandler() {
            @Override
            public double getProgress() {
                return tile.getProgressPercent() / 100.0D;
            }

            @Override
            public boolean isActive() {
                return tile.getActive();
            }
        }, ProgressType.LARGE_RIGHT, this, 86, 36))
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
