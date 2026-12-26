package meknuc.ballmill;

import java.util.EnumSet;
import java.util.List;
import meknuc.MeknucMachineSettings;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.interfaces.ISideConfiguration;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * 单方块球磨机。
 *
 * <p>四个物品输入槽按任意顺序共同满足配方的 1~4 个物品需求，完成后消耗所需物品并写入唯一输出槽。
 * 使用 Mekanism 的机器能量容器、物品槽位、升级和容器同步机制。
 */
public class TileEntityBallMill extends TileEntityMekanism implements ISideConfiguration {

    public static final long DEFAULT_ENERGY_CAPACITY = 1_000_000L;
    /** 内部能量缓存量；可由编辑器“修改逻辑 → 能量缓存量”写入 jar 后覆盖。 */
    public static long ENERGY_CAPACITY = MeknucMachineSettings.energyCapacity("ball_mill", DEFAULT_ENERGY_CAPACITY);
    public static final long BASE_ENERGY_USAGE = 1_000L;
    public static final int BASE_PROCESSING_TICKS = 200;
    public static final int INPUT_SLOT_COUNT = 4;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_ENERGY = 4;

    InputInventorySlot inputSlot1;
    InputInventorySlot inputSlot2;
    InputInventorySlot inputSlot3;
    InputInventorySlot inputSlot4;
    OutputInventorySlot outputSlot;
    EnergyInventorySlot energySlot;

    private MachineEnergyContainer<TileEntityBallMill> energyContainer;
    public final TileComponentConfig configComponent;
    public TileComponentEjector ejectorComponent;
    private int progress;
    private int ticksRequired = BASE_PROCESSING_TICKS;
    private int operationsPerTick = 1;
    private int status = STATUS_IDLE;
    private long clientEnergyUsed;
    private MeknucBallMillRecipe currentRecipe;
    private RecipeManager recipeManager;
    private List<MeknucBallMillRecipe> cachedRecipes = List.of();

    public TileEntityBallMill(BlockPos pos, BlockState state) {
        super(MeknucBallMillBlocks.BALL_MILL, pos, state);
        // Mekanism 原生侧面配置：4 个物品输入槽作为 INPUT 组，成品槽 OUTPUT，能量输入
        this.configComponent = new TileComponentConfig(this,
              EnumSet.of(TransmissionType.ITEM, TransmissionType.ENERGY));
        this.configComponent.setupItemIOConfig(
              List.of(inputSlot1, inputSlot2, inputSlot3, inputSlot4),
              List.of(outputSlot), energySlot, false);
        this.configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        this.ejectorComponent = new TileComponentEjector(this);
        this.ejectorComponent.setOutputData(this.configComponent, TransmissionType.ITEM);
    }

    @Override
    public TileComponentConfig getConfig() {
        return configComponent;
    }

    @Override
    public TileComponentEjector getEjector() {
        return ejectorComponent;
    }

    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = MachineEnergyContainer.input(this, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputSlot1 = InputInventorySlot.at(listener, 46, 17));
        builder.addSlot(inputSlot2 = InputInventorySlot.at(listener, 64, 17));
        builder.addSlot(inputSlot3 = InputInventorySlot.at(listener, 46, 35));
        builder.addSlot(inputSlot4 = InputInventorySlot.at(listener, 64, 35));
        builder.addSlot(outputSlot = OutputInventorySlot.at(listener, 116, 35));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 64, 53));

        inputSlot1.setSlotType(ContainerSlotType.INPUT);
        inputSlot2.setSlotType(ContainerSlotType.INPUT);
        inputSlot3.setSlotType(ContainerSlotType.INPUT);
        inputSlot4.setSlotType(ContainerSlotType.INPUT);
        outputSlot.setSlotType(ContainerSlotType.OUTPUT);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        if (ejectorComponent != null) {
            ejectorComponent.tickServer();
        }
        energySlot.fillContainerOrConvert();

        long usedEnergy = 0L;
        if (level == null) {
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }

        List<MeknucBallMillRecipe> recipes = getCachedRecipes();
        int[][] plan = null;
        if (currentRecipe != null) {
            plan = recipes.contains(currentRecipe) ? matchPlan(currentRecipe) : null;
            if (plan == null) {
                resetProgress();
            }
        }
        if (currentRecipe == null) {
            for (MeknucBallMillRecipe recipe : recipes) {
                plan = matchPlan(recipe);
                if (plan != null) {
                    currentRecipe = recipe;
                    break;
                }
            }
            if (currentRecipe != null) {
                ticksRequired = Math.max(1, MekanismUtils.getTicks(this, currentRecipe.duration()));
                operationsPerTick = MekanismUtils.getOperationsPerTick(this, currentRecipe.duration(), 1);
            }
        }
        if (currentRecipe == null) {
            setStatus(hasAnyInput() ? STATUS_NO_RECIPE : STATUS_IDLE);
            setActive(false);
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }
        if (!canFunction()) {
            setStatus(STATUS_IDLE);
            setActive(false);
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }
        // 与 Mekanism CachedRecipe 相同的批量操作规则：速度升级使单次处理低于 1 tick 时，
        // 每 tick 执行 operationsPerTick 次操作，能量/输入/输出按执行次数放大。
        int maxOps = ticksRequired <= 1 ? Math.max(1, operationsPerTick) : 1;
        long energyPerTick = MekanismUtils.getEnergyPerTick(this, currentRecipe.energy());
        if (energyPerTick > 0L) {
            long energyOps = energyContainer.getEnergy() / energyPerTick;
            maxOps = (int) Math.min(maxOps, Math.min(Integer.MAX_VALUE, energyOps));
        }
        for (int slot = 0; slot < INPUT_SLOT_COUNT; slot++) {
            int perOp = 0;
            for (int[] ingredientPlan : plan) {
                perOp += ingredientPlan[slot];
            }
            if (perOp > 0) {
                maxOps = Math.min(maxOps, inputSlot(slot).getCount() / perOp);
            }
        }
        ItemStack oneOutput = currentRecipe.output();
        int outputPerOp = oneOutput.getCount();
        if (outputPerOp > 0) {
            maxOps = Math.min(maxOps, oneOutput.getMaxStackSize() / outputPerOp);
        }
        while (maxOps > 0) {
            ItemStack candidate = oneOutput.copyWithCount(outputPerOp * maxOps);
            if (outputSlot.insertItem(candidate, Action.SIMULATE, AutomationType.INTERNAL).isEmpty()) {
                break;
            }
            maxOps--;
        }
        if (maxOps <= 0) {
            if (energyPerTick > 0L && energyContainer.getEnergy() < energyPerTick) {
                setStatus(STATUS_NO_ENERGY);
            } else if (!canFitOutput(currentRecipe)) {
                setStatus(STATUS_OUTPUT_FULL);
            } else {
                setStatus(STATUS_NO_RECIPE);
            }
            setActive(false);
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }

        long energyToUse = energyPerTick * (long) maxOps;
        if (energyToUse > 0L) {
            usedEnergy = energyContainer.extract(energyToUse, Action.EXECUTE, AutomationType.INTERNAL);
            if (usedEnergy < energyToUse) {
                setStatus(STATUS_NO_ENERGY);
                setActive(false);
                clientEnergyUsed = usedEnergy;
                return sendUpdatePacket;
            }
        }

        setStatus(STATUS_RUNNING);
        setActive(true);
        int nextProgress = progress + 1;
        boolean finish = ticksRequired <= 1 || nextProgress >= ticksRequired;
        if (finish) {
            consumeInputs(plan, maxOps);
            outputSlot.insertItem(oneOutput.copyWithCount(outputPerOp * maxOps), Action.EXECUTE, AutomationType.INTERNAL);
            setProgress(0);
            currentRecipe = null;
        } else {
            setProgress(nextProgress);
        }
        markForSave();
        clientEnergyUsed = usedEnergy;
        return sendUpdatePacket;
    }

    private List<MeknucBallMillRecipe> getCachedRecipes() {
        if (level == null) {
            return List.of();
        }
        RecipeManager manager = level.getRecipeManager();
        if (manager != recipeManager) {
            recipeManager = manager;
            cachedRecipes = manager.getAllRecipesFor(MeknucBallMillRecipes.RECIPE_TYPE.get())
                  .stream().map(RecipeHolder::value).toList();
        }
        return cachedRecipes;
    }

    /**
     * 返回每个输入槽的消耗计划；无法满足该配方时返回 null。
     */
    private int[][] matchPlan(MeknucBallMillRecipe recipe) {
        List<ItemStackIngredient> ingredients = recipe.inputs();
        int[][] plan = new int[ingredients.size()][INPUT_SLOT_COUNT];
        int[] remaining = new int[INPUT_SLOT_COUNT];
        for (int slot = 0; slot < INPUT_SLOT_COUNT; slot++) {
            remaining[slot] = inputSlot(slot).getCount();
        }
        List<Integer> boundSlots = recipe.inputSlots();
        if (!boundSlots.isEmpty()) {
            if (boundSlots.size() != ingredients.size()) {
                return null;
            }
            for (int i = 0; i < ingredients.size(); i++) {
                int slot = boundSlots.get(i);
                if (slot < 0 || slot >= INPUT_SLOT_COUNT) {
                    return null;
                }
                ItemStack stack = inputSlot(slot).getStack();
                if (stack.isEmpty() || !ingredients.get(i).testType(stack)) {
                    return null;
                }
                int needed = requiredCountForStack(ingredients.get(i), stack);
                if (needed <= 0 || needed > remaining[slot]) {
                    return null;
                }
                plan[i][slot] = needed;
                remaining[slot] -= needed;
            }
            return plan;
        }
        return matchIngredient(ingredients, 0, plan, remaining) ? plan : null;
    }

    private int requiredCountForStack(ItemStackIngredient ingredient, ItemStack stack) {
        long needed = ingredient.getNeededAmount(stack);
        return needed > 0L && needed <= Integer.MAX_VALUE ? (int) needed : -1;
    }

    private boolean matchIngredient(List<ItemStackIngredient> ingredients, int ingredientIndex,
          int[][] plan, int[] remaining) {
        if (ingredientIndex >= ingredients.size()) {
            return true;
        }
        ItemStackIngredient ingredient = ingredients.get(ingredientIndex);
        int needed = requiredCount(ingredient);
        if (needed <= 0) {
            return false;
        }
        int available = 0;
        for (int slot = 0; slot < INPUT_SLOT_COUNT; slot++) {
            if (ingredient.testType(inputSlot(slot).getStack())) {
                available += remaining[slot];
            }
        }
        if (available < needed) {
            return false;
        }
        return allocateIngredient(ingredients, ingredientIndex, needed, 0, plan, remaining);
    }

    private boolean allocateIngredient(List<ItemStackIngredient> ingredients, int ingredientIndex, int needed,
          int slotIndex, int[][] plan, int[] remaining) {
        if (needed == 0) {
            return matchIngredient(ingredients, ingredientIndex + 1, plan, remaining);
        }
        if (slotIndex >= INPUT_SLOT_COUNT) {
            return false;
        }
        ItemStackIngredient ingredient = ingredients.get(ingredientIndex);
        ItemStack stack = inputSlot(slotIndex).getStack();
        if (stack.isEmpty() || !ingredient.testType(stack)) {
            plan[ingredientIndex][slotIndex] = 0;
            return allocateIngredient(ingredients, ingredientIndex, needed, slotIndex + 1, plan, remaining);
        }
        int maxTake = Math.min(needed, remaining[slotIndex]);
        for (int take = maxTake; take >= 0; take--) {
            plan[ingredientIndex][slotIndex] = take;
            remaining[slotIndex] -= take;
            if (allocateIngredient(ingredients, ingredientIndex, needed - take, slotIndex + 1, plan, remaining)) {
                return true;
            }
            remaining[slotIndex] += take;
        }
        return false;
    }

    private int requiredCount(ItemStackIngredient ingredient) {
        for (int slot = 0; slot < INPUT_SLOT_COUNT; slot++) {
            ItemStack stack = inputSlot(slot).getStack();
            if (!stack.isEmpty() && ingredient.testType(stack)) {
                long needed = ingredient.getNeededAmount(stack);
                if (needed > 0L && needed <= Integer.MAX_VALUE) {
                    return (int) needed;
                }
            }
        }
        return -1;
    }

    private void consumeInputs(int[][] plan, int operations) {
        if (plan == null || operations <= 0) {
            return;
        }
        for (int slot = 0; slot < INPUT_SLOT_COUNT; slot++) {
            int amount = 0;
            for (int[] ingredientPlan : plan) {
                amount += ingredientPlan[slot];
            }
            if (amount > 0) {
                inputSlot(slot).shrinkStack(amount * operations, Action.EXECUTE);
            }
        }
    }

    private boolean canFitOutput(MeknucBallMillRecipe recipe) {
        if (recipe.outputSlot() != 0) {
            // 本机器只有一个输出槽（输出槽 0）
            return false;
        }
        ItemStack remainder = outputSlot.insertItem(recipe.output(), Action.SIMULATE, AutomationType.INTERNAL);
        return remainder.isEmpty();
    }

    private boolean hasAnyInput() {
        for (int slot = 0; slot < INPUT_SLOT_COUNT; slot++) {
            if (!inputSlot(slot).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    private IInventorySlot inputSlot(int index) {
        return switch (index) {
            case 0 -> inputSlot1;
            case 1 -> inputSlot2;
            case 2 -> inputSlot3;
            case 3 -> inputSlot4;
            default -> throw new IllegalArgumentException("Invalid ball mill input slot: " + index);
        };
    }

    private void resetProgress() {
        if (progress != 0 || currentRecipe != null) {
            setProgress(0);
            currentRecipe = null;
            markForSave();
        }
    }

    @Override
    public @NotNull List<Component> getInfo(@NotNull Upgrade upgrade) {
        return UpgradeUtils.getMultScaledInfo(this, upgrade);
    }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == Upgrade.SPEED) {
            int baseTicks = currentRecipe != null ? currentRecipe.duration() : BASE_PROCESSING_TICKS;
            ticksRequired = Math.max(1, MekanismUtils.getTicks(this, baseTicks));
            operationsPerTick = MekanismUtils.getOperationsPerTick(this, baseTicks, 1);
        }
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putInt("ball_mill_progress", progress);
        tag.putInt("ball_mill_ticks_required", ticksRequired);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        progress = Math.max(0, tag.getInt("ball_mill_progress"));
        int savedTicks = tag.getInt("ball_mill_ticks_required");
        if (savedTicks > 0) {
            ticksRequired = savedTicks;
        }
    }

    public MachineEnergyContainer<TileEntityBallMill> getEnergyContainer() {
        return energyContainer;
    }

    public int getProgress() {
        return progress;
    }

    public int getTicksRequired() {
        return ticksRequired;
    }

    public int getProgressPercent() {
        return ticksRequired <= 0 ? 0 : Math.min(100, progress * 100 / ticksRequired);
    }

    public int getStatus() {
        return status;
    }

    private void setProgress(int progress) {
        this.progress = Math.max(0, progress);
    }

    private void setTicksRequired(int ticksRequired) {
        this.ticksRequired = Math.max(1, ticksRequired);
    }

    private void setStatus(int status) {
        this.status = status;
    }

    public long getEnergyUsed() {
        return clientEnergyUsed;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(this::getProgress, this::setProgress));
        container.track(SyncableInt.create(this::getTicksRequired, this::setTicksRequired));
        container.track(SyncableInt.create(this::getStatus, this::setStatus));
        container.track(SyncableLong.create(this::getEnergyUsed, value -> clientEnergyUsed = value));
    }
}
