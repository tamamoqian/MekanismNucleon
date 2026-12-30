package meknuc.client.mekgui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import javax.imageio.ImageIO;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.client.gui.GuiMekanism;
import mekanism.client.gui.IGuiWrapper;
import mekanism.client.gui.element.GuiElement;
import mekanism.client.gui.GuiUtils;
import mekanism.client.gui.element.tab.window.GuiSideConfigurationTab;
import mekanism.client.gui.element.tab.window.GuiTransporterConfigTab;
import mekanism.client.render.MekanismRenderer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.InventoryContainerSlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.inventory.slot.FluidInventorySlot;
import mekanism.client.gui.tooltip.TooltipUtils;
import mekanism.client.recipe_viewer.interfaces.IRecipeViewerRecipeArea;
import mekanism.client.recipe_viewer.type.IRecipeViewerRecipeType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.interfaces.ISideConfiguration;
import meknuc.ballmill.TileEntityBallMill;
import meknuc.centrifuge.TileEntityHighSpeedGasCentrifuge;
import meknuc.client.gui.MeknucFuelAssemblySideConfigurationTab;
import meknuc.fuelassembly.TileEntityFuelRodAssembly;
import meknuc.client.jei.MeknucRecipeViewerTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;
import net.neoforged.neoforge.fluids.IFluidTank;

/**
 * 客户端：把 assets/&lt;ns&gt;/mekgui/layout/&lt;机器id&gt;.json 布局应用到 Mekanism 机器界面。
 * 用布局元素替换机器自己的 GUI 元素（保留页签），按布局调整画布大小、玩家背包位置和真实槽位位置。
 */
public final class MekGuiRuntime {

    private MekGuiRuntime() {
    }

    private static final int DEFAULT_W = 176;
    private static final int DEFAULT_H = 166;

    private static final ResourceLocation SLOT_TEXTURE = ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/normal.png");
    private static final ResourceLocation OVERLAY_MINUS = ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/overlay_minus.png");
    private static final ResourceLocation OVERLAY_PLUS = ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/overlay_plus.png");
    private static final ResourceLocation GAUGE_FRAME_RED = ResourceLocation.fromNamespaceAndPath("mekanism", "gui/gauge/red.png");
    private static final ResourceLocation GAUGE_FRAME_BLUE = ResourceLocation.fromNamespaceAndPath("mekanism", "gui/gauge/blue.png");
    private static final ResourceLocation GAUGE_FRAME_NORMAL = ResourceLocation.fromNamespaceAndPath("mekanism", "gui/gauge/normal.png");
    private static final ResourceLocation GAUGE_OVERLAY_STANDARD = ResourceLocation.fromNamespaceAndPath("mekanism", "gui/gauge/standard.png");
    private static final ResourceLocation BAR_BASE = ResourceLocation.fromNamespaceAndPath("mekanism", "gui/bar/base.png");

    private static final Map<ResourceLocation, int[]> TEXTURE_SIZES = new java.util.HashMap<>();

    public static void onScreenInit(ScreenEvent.Init.Post event) {
        Screen screen = event.getScreen();
        if (!(screen instanceof GuiMekanism<?> gui)) {
            return;
        }
        try {
            TileEntityMekanism tile = findTile(screen);
            if (tile == null) {
                return;
            }
            BlockState state = tile.getBlockState();
            ResourceLocation blockId = BuiltInRegistries.BLOCK.getKey(state.getBlock());
            if (blockId == null) {
                return;
            }
            Layout layout = loadLayout(blockId);
            if (layout == null) {
                // 即使没有自定义布局，支持侧面配置的机器也自动补上 Mekanism 原生
                // 侧面配置 / 传输器配置页签
                int left = getInt(screen, "leftPos", 0);
                int top = getInt(screen, "topPos", 0);
                addConfigTabs(screen, gui, event, tile, left, top);
                return;
            }
            apply(screen, gui, event, tile, layout);
        } catch (Throwable t) {
            meknuc.Meknuc.LOGGER.error("MekGui: failed to apply layout to screen {}", screen.getClass().getName(), t);
        }
    }

    private static TileEntityMekanism findTile(Screen screen) {
        for (Class<?> c = screen.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField("tile");
                f.setAccessible(true);
                Object v = f.get(screen);
                if (v instanceof TileEntityMekanism tile) {
                    return tile;
                }
            } catch (NoSuchFieldException ignored) {
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Layout loadLayout(ResourceLocation blockId) {
        ResourceLocation rl = ResourceLocation.fromNamespaceAndPath(blockId.getNamespace(),
              "mekgui/layout/" + blockId.getPath() + ".json");
        Minecraft mc = Minecraft.getInstance();
        if (mc == null) {
            return null;
        }
        try {
            Optional<Resource> res = mc.getResourceManager().getResource(rl);
            if (res.isEmpty()) {
                return null;
            }
            try (Reader reader = res.get().openAsReader()) {
                return Layout.parse(JsonParser.parseReader(reader).getAsJsonObject());
            }
        } catch (Throwable t) {
            meknuc.Meknuc.LOGGER.warn("MekGui: failed to read layout {}", rl, t);
            return null;
        }
    }

    private static void apply(Screen screen, GuiMekanism<?> gui, ScreenEvent.Init.Post event,
          TileEntityMekanism tile, Layout layout) {
        AbstractContainerScreen<?> acs = (AbstractContainerScreen<?>) screen;
        int oldW = getInt(screen, "imageWidth", DEFAULT_W);
        int oldH = getInt(screen, "imageHeight", DEFAULT_H);
        int oldLeft = getInt(screen, "leftPos", 0);
        int oldTop = getInt(screen, "topPos", 0);
        int dx = (layout.width - oldW) / 2;
        int dy = layout.height - oldH;

        // 1) 移除原机器元素，保留页签（类名含 Tab）
        for (GuiEventListener listener : new ArrayList<>(childrenOf(screen))) {
            if (listener instanceof GuiElement element && !isTab(element)) {
                removeElement(screen, element);
            }
        }

        // 2) 应用布局画布大小并重新居中
        setInt(screen, "imageWidth", layout.width);
        setInt(screen, "imageHeight", layout.height);
        int left = (screen.width - layout.width) / 2;
        int top = (screen.height - layout.height) / 2;
        setInt(screen, "leftPos", left);
        setInt(screen, "topPos", top);

        // 3) 玩家背包槽位随画布尺寸平移（机器槽位由布局模块位置决定）
        if (dx != 0 || dy != 0) {
            for (Slot slot : acs.getMenu().slots) {
                if (!(slot instanceof InventoryContainerSlot)) {
                    setInt(slot, "x", slot.x + dx);
                    setInt(slot, "y", slot.y + dy);
                }
            }
            setInt(screen, "inventoryLabelX", getInt(screen, "inventoryLabelX", 8) + dx);
            setInt(screen, "inventoryLabelY", getInt(screen, "inventoryLabelY", oldH - 94) + dy);
        }

        // 4) 保留的页签跟随新画布位置
        for (GuiEventListener listener : new ArrayList<>(childrenOf(screen))) {
            if (listener instanceof GuiElement element && isTab(element)) {
                int rx = getIntOn(GuiElement.class, element, "relativeX", 0);
                int ry = getIntOn(GuiElement.class, element, "relativeY", 0);
                int nrx = rx;
                int nry = ry;
                if (rx == oldW) {
                    nrx = layout.width;
                }
                if (ry == oldH - 29) {
                    nry = layout.height - 29;
                }
                if (nrx != rx) {
                    setIntOn(GuiElement.class, element, "relativeX", nrx);
                }
                if (nry != ry) {
                    setIntOn(GuiElement.class, element, "relativeY", nry);
                }
                element.setX(left + nrx);
                element.setY(top + nry);
            }
        }

        // 5) 布局包含文本框时，隐藏机器原标题，避免与原标题叠字
        boolean hasText = false;
        for (Module m : layout.modules) {
            if ("text".equals(m.type)) {
                hasText = true;
                break;
            }
        }
        if (hasText) {
            try {
                Field f = Screen.class.getDeclaredField("title");
                f.setAccessible(true);
                f.set(screen, Component.empty());
            } catch (Throwable ignored) {
            }
        }

        // 6) 按布局槽位绑定重排真实容器槽位
        List<Slot> inputs = new ArrayList<>();
        List<Slot> outputs = new ArrayList<>();
        List<Slot> others = new ArrayList<>();
        for (Slot slot : acs.getMenu().slots) {
            if (slot instanceof InventoryContainerSlot ics) {
                ContainerSlotType type = ics.getSlotType();
                if (type == ContainerSlotType.INPUT) {
                    inputs.add(slot);
                } else if (type == ContainerSlotType.OUTPUT) {
                    outputs.add(slot);
                } else {
                    others.add(slot);
                }
            }
        }
        Set<Slot> mapped = new HashSet<>();
        for (Module m : layout.modules) {
            if (!isSlotModule(m.type)) {
                continue;
            }
            Slot slot = pickSlot(m, inputs, outputs, others, mapped);
            if (slot != null) {
                // Slot.x/y 在 1.21.1 中是 final，需通过反射修改
                setInt(slot, "x", m.x + 1);
                setInt(slot, "y", m.y + 1);
                mapped.add(slot);
            }
        }

        // 7) 布局未包含的机器槽位移出屏幕（避免与原布局重叠）；玩家背包槽位保留并绘制底图
        List<Slot> drawSlots = new ArrayList<>();
        for (Slot slot : acs.getMenu().slots) {
            if (mapped.contains(slot)) {
                continue;
            }
            if (slot instanceof InventoryContainerSlot) {
                setInt(slot, "x", -10000);
                setInt(slot, "y", -10000);
            } else {
                drawSlots.add(slot);
            }
        }
        LayoutElement element = new LayoutElement(gui, tile, layout, drawSlots);
        event.addListener(element);
        if (!childrenOf(screen).contains(element)) {
            childrenOf(screen).add(element);
        }
        if (!screen.renderables.contains(element)) {
            screen.renderables.add(element);
        }

        // 8) 布局应用后自动生成侧面配置页签（直接读取机器自己的输入输出类型）
        addConfigTabs(screen, gui, event, tile, left, top);
    }

    /**
     * 与 Mekanism 的 GuiConfigurableTile 一致：机器支持侧面配置时自动补上“侧面配置”和“传输器配置”页签。
     * 页签/窗口读取 tile.getConfig()（真实容器与 DataType 输入输出配置，类似电解器）。
     */
    private static void addConfigTabs(Screen screen, GuiMekanism<?> gui, ScreenEvent.Init.Post event,
          TileEntityMekanism tile, int left, int top) {
        if (!(tile instanceof ISideConfiguration)) {
            return;
        }
        boolean hasSideTab = false;
        boolean hasTransporterTab = false;
        for (GuiEventListener listener : new ArrayList<>(childrenOf(screen))) {
            if (listener instanceof GuiElement ge) {
                String name = ge.getClass().getSimpleName();
                if (name.contains("SideConfigurationTab")) {
                    hasSideTab = true;
                }
                if (name.contains("TransporterConfigTab")) {
                    hasTransporterTab = true;
                }
            }
        }
        if (!hasSideTab) {
            GuiElement tab = newSideConfigTab(gui, tile);
            if (tab != null) {
                placeAndAddTab(screen, event, tab, -26, 6, left, top);
            }
        }
        if (!hasTransporterTab) {
            GuiElement tab = newTransporterConfigTab(gui, tile);
            if (tab != null) {
                placeAndAddTab(screen, event, tab, -26, 34, left, top);
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static GuiElement newSideConfigTab(GuiMekanism<?> gui, TileEntityMekanism tile) {
        if (tile instanceof TileEntityFuelRodAssembly fuelAssembly) {
            // 燃料棒组装机使用 Mekanism 同款窗口，但 4 个输入槽显示为 输入1~输入4
            GuiSideConfigurationTab[] holder = new GuiSideConfigurationTab[1];
            holder[0] = new MeknucFuelAssemblySideConfigurationTab(gui, fuelAssembly, () -> holder[0]);
            return holder[0];
        }
        GuiSideConfigurationTab[] holder = new GuiSideConfigurationTab[1];
        holder[0] = new GuiSideConfigurationTab(gui, tile, () -> holder[0]);
        return holder[0];
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static GuiElement newTransporterConfigTab(GuiMekanism<?> gui, TileEntityMekanism tile) {
        GuiTransporterConfigTab[] holder = new GuiTransporterConfigTab[1];
        holder[0] = new GuiTransporterConfigTab(gui, tile, () -> holder[0]);
        return holder[0];
    }

    private static void placeAndAddTab(Screen screen, ScreenEvent.Init.Post event, GuiElement tab,
          int relativeX, int relativeY, int left, int top) {
        setIntOn(GuiElement.class, tab, "relativeX", relativeX);
        setIntOn(GuiElement.class, tab, "relativeY", relativeY);
        tab.setX(left + relativeX);
        tab.setY(top + relativeY);
        event.addListener(tab);
        if (!childrenOf(screen).contains(tab)) {
            childrenOf(screen).add(tab);
        }
        if (!screen.renderables.contains(tab)) {
            screen.renderables.add(tab);
        }
    }

    private static boolean isSlotModule(String type) {
        if (type == null) {
            return false;
        }
        return type.equals("item_input") || type.equals("item_output") || type.equals("item_slot")
              || type.equals("buffer") || type.startsWith("container_");
    }

    /** 同一 input/output 列表中同时存在物品槽和化学品容器槽时，按布局模块类型选择对应类别。 */
    private static List<Slot> selectSlotPool(Module m, List<Slot> base) {
        String type = m.type == null ? "" : m.type;
        boolean wantChemical = type.contains("chemical") || type.contains("gas");
        boolean wantFluid = type.contains("fluid");
        boolean wantItem = type.equals("item_input") || type.equals("item_output") || type.equals("item_slot");
        if (!wantChemical && !wantFluid && !wantItem) {
            return base;
        }
        List<Slot> filtered = new ArrayList<>();
        for (Slot slot : base) {
            boolean isChemical = slot instanceof InventoryContainerSlot ics
                  && ics.getInventorySlot() instanceof ChemicalInventorySlot;
            boolean isFluid = slot instanceof InventoryContainerSlot ics
                  && ics.getInventorySlot() instanceof FluidInventorySlot;
            boolean match = wantChemical ? isChemical : wantFluid ? isFluid : (!isChemical && !isFluid);
            if (match) {
                filtered.add(slot);
            }
        }
        return filtered.isEmpty() ? base : filtered;
    }

    private static Slot pickSlot(Module m, List<Slot> inputs, List<Slot> outputs, List<Slot> others, Set<Slot> mapped) {
        String binding = m.binding == null ? "" : m.binding.trim();
        String prefix = binding;
        int index = 0;
        boolean explicitIndex = false;
        int colon = binding.indexOf(':');
        if (colon >= 0) {
            prefix = binding.substring(0, colon);
            explicitIndex = true;
            try {
                index = Math.max(0, Integer.parseInt(binding.substring(colon + 1).trim()));
            } catch (NumberFormatException ignored) {
                index = 0;
            }
        }
        List<Slot> pool = null;
        if (prefix.equals("input")) {
            pool = selectSlotPool(m, inputs);
        } else if (prefix.equals("output")) {
            pool = selectSlotPool(m, outputs);
        } else if (prefix.equals("energy")) {
            // 能量物品槽不是普通 INPUT/OUTPUT 槽，单独按 energy:N 绑定。
            // 这使布局可以显示 Mekanism 标准的带闪电图标充能槽。
            List<Slot> energySlots = acsSlotsForEnergy(others);
            pool = energySlots;
        } else if (prefix.startsWith("buffer")) {
            // 兼容编辑器旧默认绑定：容器填装/倒空槽属于输入/输出槽，而不是内部缓存槽
            if (m.type != null && m.type.startsWith("container_")) {
                pool = m.type.endsWith("_fill") ? inputs : outputs;
            } else {
                pool = others;
            }
        }
        if (pool != null) {
            if (explicitIndex) {
                // 显式 input:N / output:N 必须严格对应机器内部第 N 个输入/输出槽；
                // 索引越界或重复时不再回退到其他槽位，避免输入槽错位。
                if (index < pool.size()) {
                    Slot slot = pool.get(index);
                    return mapped.contains(slot) ? null : slot;
                }
                return null;
            }
            // 兼容旧布局中未写索引的通用 "input"/"output" 绑定：按顺序占用未映射槽位
            for (Slot slot : pool) {
                if (!mapped.contains(slot)) {
                    return slot;
                }
            }
            return null;
        }
        if (m.type.startsWith("container_")) {
            boolean fill = m.type.endsWith("_fill");
            List<Slot> fallback = fill ? inputs : outputs;
            for (Slot slot : fallback) {
                if (!mapped.contains(slot)) {
                    return slot;
                }
            }
        }
        return null;
    }

    private static List<Slot> acsSlotsForEnergy(List<Slot> others) {
        List<Slot> energySlots = new ArrayList<>();
        for (Slot slot : others) {
            if (slot instanceof InventoryContainerSlot ics && ics.getSlotType() == ContainerSlotType.POWER) {
                energySlots.add(slot);
            }
        }
        return energySlots;
    }

    private static boolean isTab(GuiElement element) {
        return element.getClass().getSimpleName().contains("Tab");
    }

    private static List<GuiEventListener> childrenOf(Screen screen) {
        try {
            Field f = Screen.class.getDeclaredField("children");
            f.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<GuiEventListener> list = (List<GuiEventListener>) f.get(screen);
            return list;
        } catch (Throwable t) {
            return new ArrayList<>();
        }
    }

    private static void removeElement(Screen screen, GuiElement element) {
        childrenOf(screen).remove(element);
        try {
            screen.renderables.remove(element);
        } catch (Throwable ignored) {
        }
        try {
            Field f = Screen.class.getDeclaredField("narratables");
            f.setAccessible(true);
            @SuppressWarnings("unchecked")
            List<Object> list = (List<Object>) f.get(screen);
            list.remove(element);
        } catch (Throwable ignored) {
        }
    }

    private static Field findField(Class<?> start, String name) {
        for (Class<?> c = start; c != null && c != Object.class; c = c.getSuperclass()) {
            try {
                Field f = c.getDeclaredField(name);
                f.setAccessible(true);
                return f;
            } catch (NoSuchFieldException ignored) {
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static int getInt(Object target, String name, int def) {
        try {
            Field f = findField(target.getClass(), name);
            if (f != null) {
                return f.getInt(target);
            }
        } catch (Throwable ignored) {
        }
        return def;
    }

    private static void setInt(Object target, String name, int value) {
        try {
            Field f = findField(target.getClass(), name);
            if (f != null) {
                f.setInt(target, value);
            }
        } catch (Throwable ignored) {
        }
    }

    private static int getIntOn(Class<?> owner, Object target, String name, int def) {
        try {
            Field f = findField(owner, name);
            if (f != null) {
                return f.getInt(target);
            }
        } catch (Throwable ignored) {
        }
        return def;
    }

    private static void setIntOn(Class<?> owner, Object target, String name, int value) {
        try {
            Field f = findField(owner, name);
            if (f != null) {
                f.setInt(target, value);
            }
        } catch (Throwable ignored) {
        }
    }

    private static ResourceLocation parseRl(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return ResourceLocation.tryParse(value.trim());
    }

    private static int[] textureSize(ResourceLocation rl) {
        int[] cached = TEXTURE_SIZES.get(rl);
        if (cached != null) {
            return cached;
        }
        int[] result = {16, 16};
        try {
            Minecraft mc = Minecraft.getInstance();
            Optional<Resource> res = mc.getResourceManager().getResource(rl);
            if (res.isPresent()) {
                try (InputStream in = res.get().open()) {
                    BufferedImage img = ImageIO.read(in);
                    if (img != null) {
                        result = new int[]{img.getWidth(), img.getHeight()};
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        TEXTURE_SIZES.put(rl, result);
        return result;
    }

    private static void blit(GuiGraphics g, ResourceLocation rl, int x, int y, int w, int h) {
        if (rl == null || w <= 0 || h <= 0) {
            return;
        }
        int[] size = textureSize(rl);
        g.blit(rl, x, y, w, h, 0.0F, 0.0F, size[0], size[1], size[0], size[1]);
    }

    private static int parseColor(String value, int def) {
        if (value == null) {
            return def;
        }
        String t = value.trim();
        if (t.startsWith("#")) {
            t = t.substring(1);
        }
        try {
            if (t.length() == 6) {
                return 0xFF000000 | Integer.parseInt(t, 16);
            }
            if (t.length() == 8) {
                int argb = (int) Long.parseLong(t, 16);
                return (argb & 0xFF000000) == 0 ? (argb | 0xFF000000) : argb;
            }
        } catch (NumberFormatException ignored) {
        }
        return def;
    }

    // ------------------------------------------------------------------ layout model

    static final class Layout {
        int width = DEFAULT_W;
        int height = DEFAULT_H;
        final List<Module> modules = new ArrayList<>();

        static Layout parse(JsonObject o) {
            Layout l = new Layout();
            l.width = clampSize(o.has("width") ? o.get("width").getAsInt() : DEFAULT_W);
            l.height = clampSize(o.has("height") ? o.get("height").getAsInt() : DEFAULT_H);
            JsonArray arr = o.has("modules") && o.get("modules").isJsonArray() ? o.getAsJsonArray("modules") : new JsonArray();
            for (JsonElement e : arr) {
                if (e.isJsonObject()) {
                    l.modules.add(Module.parse(e.getAsJsonObject()));
                }
            }
            return l;
        }

        private static int clampSize(int v) {
            return Math.max(64, Math.min(1024, v));
        }
    }

    static final class Module {
        String type = "";
        String label = "";
        String binding = "";
        String texture = "";
        String progressType = "RIGHT";
        String text = "";
        String color = "#000000";
        int x;
        int y;
        int w = 16;
        int h = 16;
        boolean autoProgress = true;

        static Module parse(JsonObject o) {
            Module m = new Module();
            m.type = str(o, "type", "");
            m.label = str(o, "label", "");
            m.binding = str(o, "binding", "");
            m.texture = str(o, "texture", "");
            m.progressType = str(o, "progressType", "RIGHT");
            m.text = str(o, "text", "");
            m.color = str(o, "color", "#000000");
            m.x = o.has("x") ? o.get("x").getAsInt() : 0;
            m.y = o.has("y") ? o.get("y").getAsInt() : 0;
            m.w = Math.max(1, o.has("w") ? o.get("w").getAsInt() : 16);
            m.h = Math.max(1, o.has("h") ? o.get("h").getAsInt() : 16);
            m.autoProgress = !o.has("autoProgress") || o.get("autoProgress").getAsBoolean();
            return m;
        }

        private static String str(JsonObject o, String key, String def) {
            return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsString() : def;
        }
    }

    // ------------------------------------------------------------------ drawing element

    static final class LayoutElement extends GuiElement implements IRecipeViewerRecipeArea<LayoutElement> {
        private final TileEntityMekanism tile;
        private final Layout layout;
        private final List<Slot> unmappedSlots = new ArrayList<>();
        private final List<TankField> chemicalFields;
        private final List<TankField> fluidFields;
        private final IRecipeViewerRecipeType<?>[] recipeCategories;
        private final boolean hasProgressModule;
        private final Minecraft mc = Minecraft.getInstance();

        LayoutElement(IGuiWrapper gui, TileEntityMekanism tile, Layout layout, List<Slot> drawSlots) {
            super(gui, 0, 0, layout.width, layout.height);
            this.tile = tile;
            this.layout = layout;
            this.unmappedSlots.addAll(drawSlots);
            this.chemicalFields = collectTankFields(tile, false);
            this.fluidFields = collectTankFields(tile, true);
            this.recipeCategories = findRecipeCategories(tile);
            boolean progress = false;
            for (Module m : layout.modules) {
                if ("progress".equals(m.type)) {
                    progress = true;
                    break;
                }
            }
            this.hasProgressModule = progress;
            // 不拦截槽位点击，槽位点击仍由原版/Mekanism 处理；JEI 配方区域与提示通过重写方法单独提供
            this.active = false;
        }

        private static IRecipeViewerRecipeType<?>[] findRecipeCategories(TileEntityMekanism tile) {
            if (tile instanceof TileEntityHighSpeedGasCentrifuge) {
                return new IRecipeViewerRecipeType<?>[]{MeknucRecipeViewerTypes.HIGH_SPEED_GAS_CENTRIFUGE};
            }
            if (tile instanceof TileEntityBallMill) {
                return new IRecipeViewerRecipeType<?>[]{MeknucRecipeViewerTypes.BALL_MILL};
            }
            Object viewer = callNoArg(tile, "recipeViewerType");
            if (viewer instanceof IRecipeViewerRecipeType<?> type) {
                return new IRecipeViewerRecipeType<?>[]{type};
            }
            return null;
        }

        private static Object callNoArg(Object target, String name) {
            for (Class<?> c = target.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                try {
                    Method m = c.getDeclaredMethod(name);
                    if (m.getParameterCount() != 0) {
                        continue;
                    }
                    m.setAccessible(true);
                    return m.invoke(target);
                } catch (NoSuchMethodException ignored) {
                } catch (Throwable ignored) {
                }
            }
            return null;
        }

        // ------------------------------------------------------------------ JEI 配方区域（进度条左键查看配方）
        @Override
        public IRecipeViewerRecipeType<?>[] getRecipeCategories() {
            return recipeCategories;
        }

        @Override
        public boolean isRecipeViewerAreaActive() {
            return recipeCategories != null && hasProgressModule;
        }

        @Override
        public LayoutElement recipeViewerCategories(IRecipeViewerRecipeType<?>... categories) {
            return this;
        }

        @Override
        public boolean isMouseOverRecipeViewerArea(double mouseX, double mouseY) {
            int gx = getGuiLeft();
            int gy = getGuiTop();
            for (Module m : layout.modules) {
                if ("progress".equals(m.type)
                      && mouseX >= gx + m.x && mouseY >= gy + m.y
                      && mouseX < gx + m.x + m.w && mouseY < gy + m.y + m.h) {
                    return true;
                }
            }
            return false;
        }

        // ------------------------------------------------------------------ 鼠标悬停查看内部存储
        @Override
        public void updateTooltip(int mouseX, int mouseY) {
            List<Component> lines = buildTooltip(mouseX, mouseY);
            Tooltip tip = lines.isEmpty() ? null : TooltipUtils.create(lines);
            this.setTooltip(tip);
        }

        @Override
        protected ScreenRectangle getTooltipRectangle(int mouseX, int mouseY) {
            return new ScreenRectangle(mouseX + 10, mouseY - 10, 1, 1);
        }

        private List<Component> buildTooltip(int mouseX, int mouseY) {
            int gx = getGuiLeft();
            int gy = getGuiTop();
            for (int i = layout.modules.size() - 1; i >= 0; i--) {
                Module m = layout.modules.get(i);
                if (mouseX < gx + m.x || mouseY < gy + m.y || mouseX >= gx + m.x + m.w || mouseY >= gy + m.y + m.h) {
                    continue;
                }
                List<Component> lines = moduleTooltip(m);
                if (!lines.isEmpty()) {
                    return lines;
                }
            }
            return List.of();
        }

        private List<Component> moduleTooltip(Module m) {
            List<Component> lines = new ArrayList<>();
            switch (m.type) {
                case "energy" -> {
                    IEnergyContainer e = energyContainer();
                    if (e == null) {
                        lines.add(Component.literal("能量: 空"));
                    } else {
                        lines.add(Component.literal("能量: " + e.getEnergy() + " / " + e.getMaxEnergy() + " FE"));
                    }
                }
                case "buffer_chemical", "chemical", "buffer_gas", "gas" -> {
                    Object tank = selectTank(m, false);
                    if (tank instanceof IChemicalTank ct) {
                        ChemicalStack stack = ct.getStack();
                        String name = stack.isEmpty() ? "空" : stack.getTextComponent().getString();
                        lines.add(Component.literal("化学品: " + name));
                        lines.add(Component.literal("存储: " + ct.getStored() + " / " + ct.getCapacity() + " mB"));
                    }
                }
                case "buffer_fluid", "fluid" -> {
                    Object tank = selectTank(m, true);
                    if (tank instanceof IFluidTank ft) {
                        String name = ft.getFluid().isEmpty() ? "空" : ft.getFluid().getHoverName().getString();
                        lines.add(Component.literal("流体: " + name));
                        lines.add(Component.literal("存储: " + ft.getFluidAmount() + " / " + ft.getCapacity() + " mB"));
                    }
                }
                case "progress" -> {
                    int pct = (int) Math.round(progressFraction() * 100.0);
                    lines.add(Component.literal("进度: " + pct + "%"));
                    if (recipeCategories != null) {
                        lines.add(Component.literal("左键查看配方"));
                    }
                }
                default -> {
                    if (isSlotModule(m.type)) {
                        Slot slot = findSlotForModule(m);
                        if (slot != null && !slot.getItem().isEmpty()) {
                            lines.add(Component.literal("物品: " + slot.getItem().getHoverName().getString()));
                            lines.add(Component.literal("数量: " + slot.getItem().getCount()));
                        } else if (m.type.startsWith("container_")) {
                            String kind = m.type.contains("fluid") ? "fluid" : "chemical";
                            Object tank = selectTank(m, kind.equals("fluid"));
                            if (tank instanceof IChemicalTank ct) {
                                ChemicalStack stack = ct.getStack();
                                String name = stack.isEmpty() ? "空" : stack.getTextComponent().getString();
                                lines.add(Component.literal("化学品: " + name));
                                lines.add(Component.literal("存储: " + ct.getStored() + " / " + ct.getCapacity() + " mB"));
                            } else if (tank instanceof IFluidTank ft) {
                                String name = ft.getFluid().isEmpty() ? "空" : ft.getFluid().getHoverName().getString();
                                lines.add(Component.literal("流体: " + name));
                                lines.add(Component.literal("存储: " + ft.getFluidAmount() + " / " + ft.getCapacity() + " mB"));
                            }
                        }
                    }
                }
            }
            return lines;
        }

        private Slot findSlotForModule(Module m) {
            Screen screen = Minecraft.getInstance().screen;
            if (!(screen instanceof AbstractContainerScreen<?> acs)) {
                return null;
            }
            for (Slot slot : acs.getMenu().slots) {
                if (slot.x == m.x + 1 && slot.y == m.y + 1) {
                    return slot;
                }
            }
            return null;
        }

        private IEnergyContainer energyContainer() {
            try {
                for (Object o : tile.getEnergyContainers(null)) {
                    if (o instanceof IEnergyContainer e) {
                        return e;
                    }
                }
            } catch (Throwable ignored) {
            }
            return null;
        }

        @Override
        public boolean isMouseOver(double mouseX, double mouseY) {
            // LayoutElement 保持 active=false 以免拦截槽位点击，但悬停提示需要它参与 tooltip 查找。
            // 注意：Mekanism 的 GuiMekanism.isHovering(Slot...) 会检查 overNoButtons()（任何子元素
            // isMouseOver 为 true 就认为鼠标在按钮上并阻止槽位悬停/点击），所以这里必须对
            // 所有机器槽位和玩家背包槽位区域返回 false，否则整个机器 GUI 的槽位都会失效。
            if (!this.visible) {
                return false;
            }
            if (mouseX < this.getX() || mouseY < this.getY()
                  || mouseX >= this.getX() + this.width || mouseY >= this.getY() + this.height) {
                return false;
            }
            Screen current = Minecraft.getInstance().screen;
            if (current instanceof AbstractContainerScreen<?> acs) {
                int relX = (int) Math.floor(mouseX - this.getX());
                int relY = (int) Math.floor(mouseY - this.getY());
                for (Slot slot : acs.getMenu().slots) {
                    if (relX >= slot.x && relX < slot.x + 16 && relY >= slot.y && relY < slot.y + 16) {
                        return false;
                    }
                }
            }
            for (Module m : this.layout.modules) {
                if (isSlotModule(m.type)
                      && mouseX >= this.getX() + m.x && mouseX < this.getX() + m.x + m.w
                      && mouseY >= this.getY() + m.y && mouseY < this.getY() + m.y + m.h) {
                    return false;
                }
            }
            return true;
        }

        @Override
        public void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
            // 槽位底图在物品栈之前绘制（renderables 阶段），否则会盖住物品
            for (Slot slot : unmappedSlots) {
                blit(g, SLOT_TEXTURE, slot.x - 1, slot.y - 1, 18, 18);
            }
            for (Module m : layout.modules) {
                if (isSlotModule(m.type)) {
                    drawSlotModule(g, m);
                }
            }
        }

        @Override
        public void drawBackground(GuiGraphics g, int mouseX, int mouseY, float partialTicks) {
            for (Module m : layout.modules) {
                if (!isSlotModule(m.type)) {
                    drawModule(g, m);
                }
            }
        }

        private void drawSlotModule(GuiGraphics g, Module m) {
            ResourceLocation tex = parseRl(m.texture);
            blit(g, tex, m.x, m.y, m.w, m.h);
            if (m.binding != null && m.binding.startsWith("energy")) {
                // 能量物品槽使用 Mekanism 标准闪电覆盖图标。
                blit(g, ResourceLocation.fromNamespaceAndPath("mekanism", "gui/slot/overlay_power.png"),
                      m.x, m.y, m.w, m.h);
            } else if (m.type.startsWith("container_")) {
                boolean drain = m.type.endsWith("_drain")
                      || (m.binding != null && m.binding.startsWith("output"));
                blit(g, drain ? OVERLAY_PLUS : OVERLAY_MINUS, m.x, m.y, m.w, m.h);
            }
        }

        private void drawModule(GuiGraphics g, Module m) {
            ResourceLocation tex = parseRl(m.texture);
            switch (m.type) {
                case "text" -> drawText(g, m);
                case "progress" -> drawProgress(g, m, tex);
                case "energy" -> drawEnergy(g, m, tex);
                case "buffer_chemical", "chemical", "buffer_fluid", "fluid", "buffer_gas", "gas" -> drawGauge(g, m, tex);
                case "item_input", "item_output", "item_slot", "buffer" -> blit(g, tex, m.x, m.y, m.w, m.h);
                default -> {
                    if (m.type.startsWith("container_")) {
                        blit(g, tex, m.x, m.y, m.w, m.h);
                        boolean drain = m.type.endsWith("_drain")
                              || (m.binding != null && m.binding.startsWith("output"));
                        blit(g, drain ? OVERLAY_PLUS : OVERLAY_MINUS, m.x + 1, m.y + 1,
                              Math.max(1, m.w - 2), Math.max(1, m.h - 2));
                    } else {
                        blit(g, tex, m.x, m.y, m.w, m.h);
                    }
                }
            }
        }

        private void drawText(GuiGraphics g, Module m) {
            if (m.text == null || m.text.isEmpty()) {
                return;
            }
            int color = parseColor(m.color, 0xFF000000);
            Font font = mc.font;
            int y = m.y;
            for (String line : m.text.split("\\n", -1)) {
                int tw = font.width(line);
                if (tw > 0 && m.w > 0 && tw > m.w) {
                    float scale = m.w / (float) tw;
                    PoseStack pose = g.pose();
                    pose.pushPose();
                    pose.translate(m.x, y, 0.0F);
                    pose.scale(scale, 1.0F, 1.0F);
                    g.drawString(font, line, 0, 0, color, false);
                    pose.popPose();
                } else {
                    g.drawString(font, line, m.x, y, color, false);
                }
                y += 9;
            }
        }

        /** 按 Mekanism GuiGauge 的绘制顺序：彩色外框（5x5 九宫格，2px 边）→ 仓内液面 → 刻度条贴图。 */
        private void drawGauge(GuiGraphics g, Module m, ResourceLocation overlayTex) {
            boolean fluidKind = m.type.equals("buffer_fluid") || m.type.equals("fluid");
            ResourceLocation frame;
            String binding = m.binding == null ? "" : m.binding;
            if (binding.startsWith("input")) {
                frame = GAUGE_FRAME_RED;
            } else if (binding.startsWith("output")) {
                frame = GAUGE_FRAME_BLUE;
            } else {
                frame = GAUGE_FRAME_NORMAL;
            }
            drawExtended(g, frame, m.x - 1, m.y - 1, m.w + 2, m.h + 2, 2, 2);
            Object tank = selectTank(m, fluidKind);
            double fraction = 0.0;
            int fill = 0xB0A0A0A0;
            boolean skipFlatFill = false;
            if (tank instanceof IChemicalTank ct) {
                // 化学品/气体罐与 Mekanism GuiChemicalGauge 一致：使用化学品贴图平铺并按化学品颜色着色，
                // 而不是整块纯色填充。
                skipFlatFill = true;
                long cap = ct.getCapacity();
                fraction = cap > 0 ? clamp01(ct.getStored() / (double) cap) : 0.0;
                ChemicalStack stack = ct.getStack();
                if (!stack.isEmpty()) {
                    fill = withAlpha(stack.getChemicalTint(), 0xB0);
                    TextureAtlasSprite icon = MekanismRenderer.getChemicalTexture(stack);
                    int scale = (int) Math.round(fraction * (m.h - 2));
                    if (icon != null && scale > 0 && m.w > 2 && m.h > 2) {
                        MekanismRenderer.color(g, stack);
                        GuiUtils.drawTiledSprite(g, m.x + 1, m.y + 1, m.h - 2, m.w - 2, scale, icon,
                              16, 16, 0, GuiUtils.TilingDirection.UP_RIGHT);
                        MekanismRenderer.resetColor(g);
                    } else if (fraction > 0) {
                        int fh = (int) Math.round(m.h * fraction);
                        if (fh > 0) {
                            g.fill(m.x, m.y + m.h - fh, m.x + m.w, m.y + m.h, fill);
                        }
                    }
                }
            } else if (tank instanceof IFluidTank ft) {
                int cap = ft.getCapacity();
                fraction = cap > 0 ? clamp01(ft.getFluidAmount() / (double) cap) : 0.0;
                if (!ft.getFluid().isEmpty()) {
                    int tint = IClientFluidTypeExtensions.of(ft.getFluid().getFluid()).getTintColor(ft.getFluid());
                    fill = withAlpha(tint, 0xB0);
                } else {
                    fill = 0xB0468CF0;
                }
            }
            int fh = (int) Math.round(m.h * fraction);
            if (!skipFlatFill && fh > 0) {
                g.fill(m.x, m.y + m.h - fh, m.x + m.w, m.y + m.h, fill);
            }
            blit(g, overlayTex != null ? overlayTex : GAUGE_OVERLAY_STANDARD, m.x, m.y, m.w, m.h);
        }

        /** 按 Mekanism GuiProgress 的贴图分帧（底图帧 + 进度帧 + 警告帧）绘制，支持横向/纵向与反向。 */
        private void drawProgress(GuiGraphics g, Module m, ResourceLocation tex) {
            if (tex == null) {
                return;
            }
            int[] spec = progressSpec(m.progressType);
            int natW = spec[0];
            int natH = spec[1];
            boolean vertical = spec[2] != 0;
            boolean reverse = spec[3] != 0;
            int[] size = textureSize(tex);
            int texW = size[0];
            int texH = size[1];
            blitPart(g, tex, m.x, m.y, m.w, m.h, 0, 0, natW, natH, texW, texH);
            int display = spec[4];
            double f = progressFraction();
            if (vertical) {
                int srcH = (int) Math.round(natH * f);
                int dstH = (int) Math.round(m.h * f);
                if (srcH > 0 && dstH > 0) {
                    int srcV = reverse ? natH - srcH : 0;
                    int dstY = m.y + (reverse ? m.h - dstH : 0);
                    blitPart(g, tex, m.x, dstY, m.w, dstH, natW, srcV, natW, srcH, texW, texH);
                }
            } else {
                int offset = display;
                int usableNat = Math.max(1, natW - 2 * offset);
                int usableDst = Math.max(1, m.w - 2 * offset);
                int srcW = (int) Math.round(usableNat * f);
                int dstW = (int) Math.round(usableDst * f);
                if (srcW > 0 && dstW > 0) {
                    int srcU = offset + (reverse ? usableNat - srcW : 0);
                    int dstX = m.x + offset + (reverse ? usableDst - dstW : 0);
                    blitPart(g, tex, dstX, m.y, dstW, m.h, srcU, natH, srcW, natH, texW, texH);
                }
            }
        }

        /** 能量条：bar/base.png 九宫格边框 + 按能量比例裁剪的 power 贴图（横/竖自动判断）。 */
        private void drawEnergy(GuiGraphics g, Module m, ResourceLocation tex) {
            drawExtended(g, BAR_BASE, m.x - 1, m.y - 1, m.w + 2, m.h + 2, 2, 2);
            if (tex == null) {
                return;
            }
            int[] size = textureSize(tex);
            int texW = size[0];
            int texH = size[1];
            double f = energyFraction();
            if (m.w >= m.h) {
                int srcW = (int) Math.round(texW * f);
                int dstW = (int) Math.round(m.w * f);
                if (srcW > 0 && dstW > 0) {
                    blitPart(g, tex, m.x, m.y, dstW, m.h, 0, 0, srcW, texH, texW, texH);
                }
            } else {
                int srcH = (int) Math.round(texH * f);
                int dstH = (int) Math.round(m.h * f);
                if (srcH > 0 && dstH > 0) {
                    blitPart(g, tex, m.x, m.y + m.h - dstH, m.w, dstH, 0, 0, texW, srcH, texW, texH);
                }
            }
        }

        private static int withAlpha(int rgb, int alpha) {
            return (alpha << 24) | (rgb & 0xFFFFFF);
        }

        /** Mekanism 的 renderExtendedTexture：side 像素边角不缩放，边与中心拉伸（5x5 贴图 side=2）。 */
        private static void drawExtended(GuiGraphics g, ResourceLocation rl, int x, int y, int w, int h, int sideW, int sideH) {
            if (rl == null || w <= 0 || h <= 0) {
                return;
            }
            int[] size = textureSize(rl);
            int tw = size[0];
            int th = size[1];
            int sw = Math.min(sideW, tw / 2);
            int sh = Math.min(sideH, th / 2);
            if (w <= sw * 2 || h <= sh * 2 || sw == 0 || sh == 0) {
                blit(g, rl, x, y, w, h);
                return;
            }
            blitPart(g, rl, x, y, sw, sh, 0, 0, sw, sh, tw, th);
            blitPart(g, rl, x + w - sw, y, sw, sh, tw - sw, 0, sw, sh, tw, th);
            blitPart(g, rl, x, y + h - sh, sw, sh, 0, th - sh, sw, sh, tw, th);
            blitPart(g, rl, x + w - sw, y + h - sh, sw, sh, tw - sw, th - sh, sw, sh, tw, th);
            blitPart(g, rl, x + sw, y, w - sw * 2, sh, sw, 0, Math.max(1, tw - sw * 2), sh, tw, th);
            blitPart(g, rl, x + sw, y + h - sh, w - sw * 2, sh, sw, th - sh, Math.max(1, tw - sw * 2), sh, tw, th);
            blitPart(g, rl, x, y + sh, sw, h - sh * 2, 0, sh, sw, Math.max(1, th - sh * 2), tw, th);
            blitPart(g, rl, x + w - sw, y + sh, sw, h - sh * 2, tw - sw, sh, sw, Math.max(1, th - sh * 2), tw, th);
            blitPart(g, rl, x + sw, y + sh, w - sw * 2, h - sh * 2, sw, sh, Math.max(1, tw - sw * 2), Math.max(1, th - sh * 2), tw, th);
        }

        private static void blitPart(GuiGraphics g, ResourceLocation rl, int x, int y, int w, int h, int su, int sv, int uw, int vh, int tw, int th) {
            if (w <= 0 || h <= 0 || uw <= 0 || vh <= 0) {
                return;
            }
            g.blit(rl, x, y, w, h, (float) su, (float) sv, uw, vh, tw, th);
        }

        /** 进度条类型规格：{自然宽, 自然高, 是否竖向(1/0), 是否反向(1/0), BAR 横向内缩} */
        private static int[] progressSpec(String type) {
            return switch (type == null ? "RIGHT" : type) {
                case "BAR" -> new int[]{25, 9, 0, 0, 1};
                case "LARGE_RIGHT" -> new int[]{48, 8, 0, 0, 0};
                case "LARGE_LEFT" -> new int[]{48, 8, 0, 1, 0};
                case "TALL_RIGHT" -> new int[]{20, 15, 0, 0, 0};
                case "SMALL_RIGHT" -> new int[]{28, 8, 0, 0, 0};
                case "SMALL_LEFT" -> new int[]{28, 8, 0, 1, 0};
                case "BI" -> new int[]{16, 6, 0, 0, 0};
                case "FLAME" -> new int[]{13, 13, 1, 0, 0};
                case "INSTALLING" -> new int[]{10, 14, 1, 0, 0};
                case "UNINSTALLING" -> new int[]{12, 12, 1, 0, 0};
                case "DOWN" -> new int[]{8, 20, 1, 0, 0};
                default -> new int[]{32, 8, 0, 0, 0};
            };
        }

        private Object selectTank(Module m, boolean fluidKind) {
            List<TankField> fields = fluidKind ? fluidFields : chemicalFields;
            String binding = m.binding == null ? "" : m.binding.trim();
            String prefix = binding;
            int index = 0;
            int colon = binding.indexOf(':');
            if (colon >= 0) {
                prefix = binding.substring(0, colon);
                try {
                    index = Math.max(0, Integer.parseInt(binding.substring(colon + 1).trim()));
                } catch (NumberFormatException ignored) {
                    index = 0;
                }
            }
            List<TankField> pool = new ArrayList<>();
            if (prefix.equals("input") || prefix.equals("output")) {
                for (TankField f : fields) {
                    String name = f.name.toLowerCase();
                    if (prefix.equals("input") ? name.contains("input") : name.contains("output")) {
                        pool.add(f);
                    }
                }
            }
            if (pool.isEmpty()) {
                pool = fields;
            }
            if (index < pool.size()) {
                Object v = pool.get(index).get(tile);
                if (v != null) {
                    return v;
                }
            }
            List<Object> live = new ArrayList<>();
            if (fluidKind) {
                for (Object o : tile.getFluidTanks(null)) {
                    live.add(o);
                }
            } else {
                for (Object o : tile.getChemicalTanks(null)) {
                    live.add(o);
                }
            }
            int liveIndex = prefix.equals("output") ? countFields(fields, "output") + index : index;
            if (liveIndex >= 0 && liveIndex < live.size()) {
                return live.get(liveIndex);
            }
            if (index >= 0 && index < live.size()) {
                return live.get(index);
            }
            return null;
        }

        private int countFields(List<TankField> fields, String part) {
            int n = 0;
            for (TankField f : fields) {
                if (f.name.toLowerCase().contains(part)) {
                    n++;
                }
            }
            return n;
        }

        private double energyFraction() {
            try {
                for (Object o : tile.getEnergyContainers(null)) {
                    if (o instanceof IEnergyContainer e) {
                        long max = e.getMaxEnergy();
                        return max > 0 ? clamp01(e.getEnergy() / (double) max) : 0.0;
                    }
                }
            } catch (Throwable ignored) {
            }
            return 0.0;
        }

        private double progressFraction() {
            Double scaled = callNumber(tile, "getScaledProgress");
            if (scaled != null) {
                return clamp01(scaled);
            }
            Double percent = callNumber(tile, "getProgressPercent");
            if (percent != null) {
                return clamp01(percent / 100.0);
            }
            Double progress = callNumber(tile, "getProgress");
            if (progress != null) {
                return clamp01(progress > 1.0 ? progress / 100.0 : progress);
            }
            return (System.currentTimeMillis() % 2000L) / 2000.0;
        }

        private static Double callNumber(Object target, String name) {
            for (Class<?> c = target.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
                try {
                    Method m = c.getDeclaredMethod(name);
                    if (m.getParameterCount() != 0) {
                        continue;
                    }
                    m.setAccessible(true);
                    Object r = m.invoke(target);
                    if (r instanceof Number n) {
                        return n.doubleValue();
                    }
                } catch (NoSuchMethodException ignored) {
                } catch (Throwable ignored) {
                }
            }
            return null;
        }

        private static double clamp01(double v) {
            if (Double.isNaN(v)) {
                return 0.0;
            }
            return Math.max(0.0, Math.min(1.0, v));
        }
    }

    private static final class TankField {
        final String name;
        final Field field;

        TankField(String name, Field field) {
            this.name = name;
            this.field = field;
        }

        Object get(TileEntityMekanism tile) {
            try {
                return field.get(tile);
            } catch (Throwable t) {
                return null;
            }
        }
    }

    private static List<TankField> collectTankFields(TileEntityMekanism tile, boolean fluid) {
        List<TankField> out = new ArrayList<>();
        for (Class<?> c = tile.getClass(); c != null && c != TileEntityMekanism.class && c != Object.class; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                try {
                    f.setAccessible(true);
                    Object v = f.get(tile);
                    if ((!fluid && v instanceof IChemicalTank) || (fluid && v instanceof IFluidTank)) {
                        out.add(new TankField(f.getName(), f));
                    }
                } catch (Throwable ignored) {
                }
            }
        }
        out.sort(Comparator.comparing(tf -> tf.name));
        return out;
    }
}
