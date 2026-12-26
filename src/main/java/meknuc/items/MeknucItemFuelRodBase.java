package meknuc.items;

import java.util.List;

import meknuc.Config;
import meknuc.client.color.MeknucColorLerp;
import meknuc.client.color.MeknucColorRainbowName;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public class MeknucItemFuelRodBase extends MeknucItemRadioactive {

    public static final int MAX_RADIATION = 100;

    /** 燃料棒状态；每个状态现在是独立的物品，不再靠耐久度/进度条显示。 */
    public enum State {
        FRESH,
        DEPLETED,
        HOT
    }

    private final MeknucRodType fixedType;
    private final State fixedState;

    public MeknucItemFuelRodBase(Properties properties) {
        this(properties, null, null);
    }

    public MeknucItemFuelRodBase(Properties properties, MeknucRodType fixedType, State fixedState) {
        super(properties);
        this.fixedType = fixedType;
        this.fixedState = fixedState;
    }

    private static MeknucItemFuelRodBase rodOf(ItemStack stack) {
        return stack.getItem() instanceof MeknucItemFuelRodBase rod ? rod : null;
    }

    public static MeknucRodType getRodType(ItemStack stack) {
        MeknucItemFuelRodBase rod = rodOf(stack);
        if (rod != null && rod.fixedType != null) {
            return rod.fixedType;
        }
        String id = stack.get(MeknucItems.ROD_TYPE.get());
        MeknucRodType type = id == null ? null : MeknucRodType.byId(id);
        return type == null ? MeknucRodType.VALUES[0] : type;
    }

    /** 兼容旧共享物品组件；新独立物品直接读取自身固定状态。 */
    public static void setRodType(ItemStack stack, MeknucRodType type) {
        stack.set(MeknucItems.ROD_TYPE.get(), type.id());
    }

    public static State getState(ItemStack stack) {
        MeknucItemFuelRodBase rod = rodOf(stack);
        if (rod != null && rod.fixedState != null) {
            return rod.fixedState;
        }
        if (Boolean.TRUE.equals(stack.get(MeknucItems.ROD_HOT.get()))) {
            return State.HOT;
        }
        return legacyRadiation(stack) <= 0 ? State.DEPLETED : State.FRESH;
    }

    private static int legacyRadiation(ItemStack stack) {
        return stack.getOrDefault(MeknucItems.RADIATION.get(), MAX_RADIATION);
    }

    public static int getRadiation(ItemStack stack) {
        if (getState(stack) != State.FRESH) {
            return 0;
        }
        MeknucItemFuelRodBase rod = rodOf(stack);
        if (rod != null && rod.fixedState == State.FRESH) {
            return stack.getOrDefault(MeknucItems.RADIATION.get(), MAX_RADIATION);
        }
        return legacyRadiation(stack);
    }

    /** 仅用于新燃料棒在 RTG 中的逐点消耗进度，不再显示耐久条。 */
    public static void setRadiation(ItemStack stack, int value) {
        if (value >= MAX_RADIATION) {
            stack.remove(MeknucItems.RADIATION.get());
        } else {
            stack.set(MeknucItems.RADIATION.get(), Math.max(0, value));
        }
    }

    public static boolean isDepleted(ItemStack stack) {
        State state = getState(stack);
        return state == State.DEPLETED || state == State.HOT;
    }

    public static boolean isFull(ItemStack stack) {
        return getState(stack) == State.FRESH && getRadiation(stack) >= MAX_RADIATION;
    }

    public static boolean isHot(ItemStack stack) {
        return getState(stack) == State.HOT;
    }

    public static boolean isInfinite(ItemStack stack) {
        return getRodType(stack).isInfinite();
    }

    public static void setHot(ItemStack stack, boolean hot) {
        if (hot) {
            stack.set(MeknucItems.ROD_HOT.get(), true);
        } else {
            stack.remove(MeknucItems.ROD_HOT.get());
        }
    }

    public static ItemStack freshStack(MeknucRodType type, int count) {
        return new ItemStack(MeknucItems.FRESH_FUEL_RODS.get(type).get(), count);
    }

    public static ItemStack depletedStack(MeknucRodType type, int count) {
        return new ItemStack(MeknucItems.DEPLETED_FUEL_RODS.get(type).get(), count);
    }

    public static ItemStack hotStack(MeknucRodType type, int count) {
        return new ItemStack(MeknucItems.HOT_FUEL_RODS.get(type).get(), count);
    }

    public static ItemStack unsinteredStack(MeknucRodType type, int count) {
        return new ItemStack(MeknucItems.UNSINTERED_FUEL_RODS.get(type).get(), count);
    }

    public static float variantValue(ItemStack stack) {
        State state = getState(stack);
        int value = state == State.HOT ? 2 : state == State.DEPLETED ? 1 : 0;
        return getRodType(stack).ordinal() * 3 + value;
    }

    public static void appendTabVariants(CreativeModeTab.Output output) {
        for (MeknucRodType type : MeknucRodType.VALUES) {
            output.accept(freshStack(type, 1));
            output.accept(depletedStack(type, 1));
            output.accept(hotStack(type, 1));
            output.accept(unsinteredStack(type, 1));
        }
    }

    private static final int GRADIENT_FROM = 0x5555FF;
    private static final int GRADIENT_TO = 0xFFFF00;

    @Override
    public Component getName(ItemStack stack) {
        if (rodOf(stack) != null && rodOf(stack).fixedState != null) {
            // 新独立物品使用自身注册名对应的语言键
            return super.getName(stack);
        }
        MeknucRodType type = getRodType(stack);
        if (type.isInfinite()) {
            return gradientName(Component.translatable("item.meknuc." + type.id()));
        }
        if (isHot(stack)) {
            return Component.translatable("item.meknuc.depleted_hot_" + type.id());
        }
        if (isDepleted(stack)) {
            return Component.translatable("item.meknuc." + type.id() + ".depleted");
        }
        return Component.translatable("item.meknuc." + type.id());
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        if (getRodType(stack).isInfinite()) {
            Level level = context.level();
            long tick = level == null ? System.currentTimeMillis() / 50L : level.getGameTime();
            tooltip.add(MeknucColorRainbowName.rainbowName(Component.translatable("item.meknuc." + getRodType(stack).id() + ".infinite"), tick));
        }
    }

    public static Component gradientName(Component source) {
        String text = source.getString();
        if (text.isBlank() || text.startsWith("item.meknuc.")) {
            return source;
        }
        MutableComponent result = Component.empty();
        int chars = text.length();
        for (int i = 0; i < chars; i++) {
            float t = chars <= 1 ? 0F : i / (float) (chars - 1);
            result.append(Component.literal(String.valueOf(text.charAt(i)))
                  .withStyle(style -> style.withColor(TextColor.fromRgb(MeknucColorLerp.lerpColor(GRADIENT_FROM, GRADIENT_TO, t)))
                        .withBold(true)));
        }
        return result;
    }

    /** 普通物品形式：不再显示燃料棒耐久/辐射进度条。 */
    @Override
    public boolean isBarVisible(ItemStack stack) {
        return false;
    }

    public static double getPowerPerTick(ItemStack stack) {
        return isDepleted(stack) ? 60.0D : 9600.0D;
    }

    /**
     * 枯竭燃料棒放在玩家物品栏内时每 tick 施加的辐射剂量（Sv）：热的枯竭燃料棒更高；未枯竭的新燃料棒为 0，
     * 既不会在背包里辐射，被销毁时也不会爆炸。
     */
    @Override
    public double getRadiationPerTick(ItemStack stack) {
        if (!isDepleted(stack)) {
            return 0.0D;
        }
        return isHot(stack) ? Config.HOT_DEPLETED_FUEL_ROD_RADIATION.get() : Config.DEPLETED_FUEL_ROD_RADIATION.get();
    }
}
