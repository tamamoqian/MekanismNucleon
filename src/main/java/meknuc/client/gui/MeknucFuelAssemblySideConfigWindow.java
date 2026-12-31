package meknuc.client.gui;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import mekanism.api.RelativeSide;
import mekanism.api.text.EnumColor;
import mekanism.api.text.TextComponentUtil;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.element.button.SideDataButton;
import mekanism.client.gui.element.window.GuiSideConfiguration;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.common.inventory.container.SelectedWindowData;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.network.to_server.configuration_update.PacketSideData;
import mekanism.common.tile.component.config.DataType;
import meknuc.fuelassembly.TileEntityFuelRodAssembly;
import net.minecraft.network.chat.Component;

/**
 * 燃料棒组装机专用侧面配置窗口：完全沿用 Mekanism 原生 GuiSideConfiguration 的
 * 画风、侧面按钮点击/右键/Shift+左键、自动弹出、批量配置、物品/能量页签，
 * 只把 4 个物品输入槽对应的 DataType（INPUT / INPUT_1 / INPUT_2 / EXTRA）
 * 显示成“输入 1 / 输入 2 / 输入 3 / 输入 4”。
 */
public class MeknucFuelAssemblySideConfigWindow extends GuiSideConfiguration<TileEntityFuelRodAssembly> {

    private final TileEntityFuelRodAssembly fuelTile;
    private TransmissionType trackedType;

    public MeknucFuelAssemblySideConfigWindow(IGuiWrapper gui, int x, int y, TileEntityFuelRodAssembly tile,
          SelectedWindowData windowData) {
        super(gui, x, y, tile, windowData);
        this.fuelTile = tile;
        this.trackedType = tile.getConfig().getTransmissions().getFirst();
        relabelSideButtons();
    }

    @Override
    public void setCurrentType(TransmissionType type) {
        super.setCurrentType(type);
        this.trackedType = type;
    }

    private TransmissionType currentType() {
        return trackedType == null ? TransmissionType.ITEM : trackedType;
    }

    private DataType dataTypeFor(RelativeSide side) {
        return fuelTile.getConfig().getDataType(currentType(), side);
    }

    private EnumColor colorFor(RelativeSide side) {
        DataType type = dataTypeFor(side);
        return type == null ? EnumColor.GRAY : type.getColor();
    }

    @SuppressWarnings("unchecked")
    private void relabelSideButtons() {
        try {
            Field mapField = GuiSideConfiguration.class.getDeclaredField("sideConfigButtons");
            mapField.setAccessible(true);
            Map<RelativeSide, SideDataButton> map = (Map<RelativeSide, SideDataButton>) mapField.get(this);
            List<GuiElement> kids = this.children();
            for (Map.Entry<RelativeSide, SideDataButton> entry : new ArrayList<>(map.entrySet())) {
                RelativeSide side = entry.getKey();
                SideDataButton old = entry.getValue();
                LabeledSideDataButton replacement = new LabeledSideDataButton(
                      this.gui(), old.getRelativeX(), old.getRelativeY(), side,
                      () -> this.dataTypeFor(side), () -> this.colorFor(side), this.fuelTile,
                      (pos, clickType, inputSide) -> new PacketSideData(pos, clickType, inputSide, this.currentType()),
                      this);
                int idx = kids.indexOf(old);
                if (idx >= 0) {
                    kids.set(idx, replacement);
                } else {
                    kids.add(replacement);
                }
                map.put(side, replacement);
            }
        } catch (Throwable t) {
            // 上游未提供 sideConfigButtons 的公开访问器，失败时保留原生 SideDataButton，不影响功能
            meknuc.Meknuc.LOGGER.warn("Meknuc: failed to relabel fuel assembly side config buttons", t);
        }
    }

    static String labelFor(DataType type, TransmissionType transmission) {
        if (type == null || type == DataType.NONE) return "无";
        if (transmission == TransmissionType.ENERGY) {
            return switch (type) {
                case INPUT, INPUT_1, INPUT_2 -> "输入";
                case OUTPUT, OUTPUT_1, OUTPUT_2 -> "输出";
                case INPUT_OUTPUT -> "输入输出";
                default -> type.getSerializedName();
            };
        }
        return switch (type) {
            // 燃料棒组装机物品输入槽 0~3
            case INPUT -> "输入 1";
            case INPUT_1 -> "输入 2";
            case INPUT_2 -> "输入 3";
            case EXTRA -> "输入 4";
            case OUTPUT, OUTPUT_1, OUTPUT_2 -> "输出";
            case INPUT_OUTPUT -> "输入输出";
            case ENERGY -> "能量";
            default -> type.getSerializedName();
        };
    }

    private static final class LabeledSideDataButton extends SideDataButton {
        private final RelativeSide side;
        private final MeknucFuelAssemblySideConfigWindow window;

        LabeledSideDataButton(IGuiWrapper gui, int x, int y, RelativeSide side,
              Supplier<DataType> dataTypeSupplier, Supplier<EnumColor> colorSupplier,
              TileEntityFuelRodAssembly tile, SideDataPacketCreator packetCreator,
              MeknucFuelAssemblySideConfigWindow window) {
            super(gui, x, y, side, dataTypeSupplier, colorSupplier, tile, packetCreator, true);
            this.side = side;
            this.window = window;
        }

        @Override
        public void updateTooltip(int mouseX, int mouseY) {
            List<Component> lines = new ArrayList<>(2);
            lines.add(TextComponentUtil.build(new Object[]{this.side}));
            lines.add(Component.literal(labelFor(this.getDataType(), this.window.currentType())));
            this.setTooltip(TooltipUtils.create(lines));
        }
    }
}
