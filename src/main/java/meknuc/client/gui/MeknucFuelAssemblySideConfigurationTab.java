package meknuc.client.gui;

import java.util.function.Supplier;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.tab.window.GuiSideConfigurationTab;
import mekanism.client.gui.element.window.GuiWindow;
import mekanism.common.inventory.container.SelectedWindowData;
import meknuc.fuelassembly.TileEntityFuelRodAssembly;

/** 燃料棒组装机侧面配置页签：打开带 4 路输入标签（输入1~输入4）的 Mekanism 格式侧面配置窗口。 */
public class MeknucFuelAssemblySideConfigurationTab extends GuiSideConfigurationTab<TileEntityFuelRodAssembly> {

    public MeknucFuelAssemblySideConfigurationTab(IGuiWrapper gui, TileEntityFuelRodAssembly tile,
          Supplier<GuiSideConfigurationTab<TileEntityFuelRodAssembly>> elementSupplier) {
        super(gui, tile, elementSupplier);
    }

    @Override
    protected GuiWindow createWindow(SelectedWindowData windowData) {
        return new MeknucFuelAssemblySideConfigWindow(this.gui(), (this.getGuiWidth() - 156) / 2, 15,
              this.dataSource, windowData);
    }
}
