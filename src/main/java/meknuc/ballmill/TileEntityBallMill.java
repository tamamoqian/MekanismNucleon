package meknuc.ballmill;

import java.util.EnumSet;
import java.util.List;
import meknuc.Meknuc;
import meknuc.MeknucMachineSettings;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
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
 * <p>机器库存与 GUI 一一对应：1 个物品输入槽（{@code input:0}）、2 个物品输出槽
 * （{@code output:0}、{@code output:1}）。每份配方只接受 1 种物品输入，产出 1~2 种物品。
 * 支持 Mekanism 的速度/能量升级、批量操作和原生物品/能量侧面配置。
 */
public class TileEntityBallMill extends TileEntityMekanism implements ISideConfiguration {

    public static final long DEFAULT_ENERGY_CAPACITY = 1_000_000L;
    /** 内部能量缓存量；可由编辑器“修改逻辑 → 能量缓存量”或布局 energy 模块的 capacity 覆盖。 */
    public static long ENERGY_CAPACITY = MeknucMachineSettings.energyCapacity("ball_mill", DEFAULT_ENERGY_CAPACITY);
    public static final long BASE_ENERGY_USAGE = 1_000L;
    public static final int BASE_PROCESSING_TICKS = 200;
    public static final int INPUT_SLOT_COUNT = 1;
    public static final int OUTPUT_SLOT_COUNT = 2;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_ENERGY = 4;

    InputInventorySlot inputSlot;
    OutputInventorySlot outputSlot1;
    OutputInventorySlot outputSlot2;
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
        // Mekanism 原生侧面配置：与 GUI 一致，只有 1 个物品输入槽和 2 个物品输出槽。
        this.configComponent = new TileComponentConfig(this,
              EnumSet.of(TransmissionType.ITEM, TransmissionType.ENERGY));
        this.configComponent.setupItemIOConfig(
              List.of(inputSlot),
              List.of(outputSlot1, outputSlot2), energySlot, false);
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
        // 槽位坐标与 ball_mill.json 的模块坐标（x+1/y+1）一致；运行时也会按布局重新定位。
        builder.addSlot(inputSlot = InputInventorySlot.at(listener, 40, 39));
        builder.addSlot(outputSlot1 = OutputInventorySlot.at(listener, 121, 40));
        builder.addSlot(outputSlot2 = OutputInventorySlot.at(listener, 145, 40));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 64, 53));

        inputSlot.setSlotType(ContainerSlotType.INPUT);
        outputSlot1.setSlotType(ContainerSlotType.OUTPUT);
        outputSlot2.setSlotType(ContainerSlotType.OUTPUT);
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
        if (currentRecipe != null && (!recipes.contains(currentRecipe) || requiredFor(currentRecipe) <= 0)) {
            resetProgress();
        }
        int required = currentRecipe == null ? -1 : requiredFor(currentRecipe);
        if (currentRecipe == null) {
            for (MeknucBallMillRecipe recipe : recipes) {
                int needed = requiredFor(recipe);
                if (needed > 0) {
                    currentRecipe = recipe;
                    required = needed;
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
        if (required > 0) {
            maxOps = Math.min(maxOps, inputSlot.getCount() / required);
        }
        // 批量产物在槽位里仍是普通物品堆；保持每批每个产物不超过一组，避免生成超量物品堆。
        for (ItemStack product : currentRecipe.outputs()) {
            if (product.getCount() > 0) {
                maxOps = Math.min(maxOps, product.getMaxStackSize() / product.getCount());
            }
        }
        while (maxOps > 0 && !canFitOutputs(currentRecipe, maxOps)) {
            maxOps--;
        }
        if (maxOps <= 0) {
            if (energyPerTick > 0L && energyContainer.getEnergy() < energyPerTick) {
                setStatus(STATUS_NO_ENERGY);
            } else if (!canFitOutputs(currentRecipe, 1)) {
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
            inputSlot.shrinkStack(required * maxOps, Action.EXECUTE);
            insertOutputs(currentRecipe.outputs(), maxOps);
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

    /** 唯一输入槽当前可满足该配方时返回每份操作所需数量，否则返回 -1。 */
    private int requiredFor(MeknucBallMillRecipe recipe) {
        ItemStack stack = inputSlot.getStack();
        ItemStackIngredient ingredient = recipe.input();
        if (stack.isEmpty() || !ingredient.testType(stack)) {
            return -1;
        }
        long needed = ingredient.getNeededAmount(stack);
        return needed > 0L && needed <= Integer.MAX_VALUE ? (int) needed : -1;
    }

    /**
     * 模拟把 {@code operations} 份产物插入两个输出槽；不修改真实库存。
     * 第 1 个产物优先进入 output:0，放不下的余量再尝试 output:1。
     */
    private boolean canFitOutputs(MeknucBallMillRecipe recipe, int operations) {
        ItemStack[] simulated = {outputSlot1.getStack().copy(), outputSlot2.getStack().copy()};
        for (ItemStack product : recipe.outputs()) {
            int total = product.getCount() * operations;
            if (!simulateOutputInsertion(simulated, product, total)) {
                return false;
            }
        }
        return true;
    }

    private static boolean simulateOutputInsertion(ItemStack[] simulated, ItemStack product, int total) {
        long remaining = total;
        int limit = product.getMaxStackSize();
        for (int i = 0; i < simulated.length && remaining > 0L; i++) {
            ItemStack existing = simulated[i];
            if (existing.isEmpty()) {
                int moved = (int) Math.min(remaining, limit);
                simulated[i] = product.copyWithCount(moved);
                remaining -= moved;
            } else if (ItemStack.isSameItemSameComponents(existing, product)) {
                int room = Math.max(0, Math.min(existing.getMaxStackSize(), limit) - existing.getCount());
                int moved = (int) Math.min(remaining, room);
                if (moved > 0) {
                    existing.grow(moved);
                    remaining -= moved;
                }
            }
        }
        return remaining == 0L;
    }

    private void insertOutputs(List<ItemStack> products, int operations) {
        OutputInventorySlot[] outputs = {outputSlot1, outputSlot2};
        for (ItemStack product : products) {
            ItemStack remaining = product.copyWithCount(product.getCount() * operations);
            for (OutputInventorySlot output : outputs) {
                if (remaining.isEmpty()) {
                    break;
                }
                remaining = output.insertItem(remaining, Action.EXECUTE, AutomationType.INTERNAL);
            }
            if (!remaining.isEmpty()) {
                Meknuc.LOGGER.warn("Ball mill could not fully insert output {} ({} remaining) at {}",
                      product.getItem(), remaining.getCount(), getBlockPos());
            }
        }
    }

    private boolean hasAnyInput() {
        return !inputSlot.isEmpty();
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
