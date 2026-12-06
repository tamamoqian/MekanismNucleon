package meknuc.particle;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiPredicate;
import java.util.function.LongSupplier;
import java.util.function.Predicate;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.functions.ConstantPredicates;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.energy.BasicEnergyContainer;
import mekanism.common.capabilities.chemical.VariableCapacityChemicalTank;
import mekanism.common.inventory.container.sync.dynamic.ContainerSync;
import mekanism.common.inventory.slot.BasicInventorySlot;
import mekanism.common.lib.multiblock.MultiblockData;
import mekanism.common.registration.impl.DeferredChemical;
import mekanism.common.registries.MekanismChemicals;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.MekanismUtils;
import meknuc.chemicals.MeknucChemicals;
import meknuc.particle.MeknucParticleAcceleratorBlockTypes.Mode;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * 大型环形粒子加速器的多方块数据。
 * <p>
 * 内部包含：
 * <ul>
 *   <li>16 GFE 的能量缓存（只能从“输入能量”端口输入，缓存满后自动停止输入）；</li>
 *   <li>按化学品分开的粒子束缓存（氢气 / 热质子等离子体 / 热中子等离子体，每种 128,000 mB）；</li>
 *   <li>靶材输入槽（只接受配方指定的物品）与靶材输出槽；</li>
 *   <li>工作模式（粒子加速 / 束流收集）、自动检测到的配方、加工进度与运行状态。</li>
 * </ul>
 * 不再需要手动选择配方：每 tick 自动在当前模式里寻找可以运行的配方并直接开跑。
 */
public class MeknucParticleAcceleratorMultiblockData extends MultiblockData {

    private static final int RECHECK_INTERVAL = 200;

    /** 能量端口只允许输入，内部逻辑可以抽取；未成形时拒绝外部输入。 */
    public final BasicEnergyContainer energyContainer;

    @ContainerSync
    public final IChemicalTank hydrogenTank;
    @ContainerSync
    public final IChemicalTank hotProtonTank;
    @ContainerSync
    public final IChemicalTank hotNeutronTank;

    /** GUI 右侧按“氢气、热质子等离子体、热中子等离子体”的顺序显示。 */
    private final List<IChemicalTank> displayTanks;
    /** 结构完整性抽查点（钢质机壳 / 靶件框架），只有这些方块消失时才重新校验结构。 */
    private final List<BlockPos> monitoredPositions = new ArrayList<>();
    private final List<Block> monitoredBlocks = new ArrayList<>();
    private final Set<Item> acceptedTargets = new HashSet<>();
    private final MeknucParticleAcceleratorProcessor processor;

    private final IInventorySlot targetInputSlot;
    private final IInventorySlot targetOutputSlot;

    @ContainerSync(getter = "getStoredEnergyDisplay", setter = "setStoredEnergyDisplay")
    private double storedEnergyDisplay;

    @ContainerSync(getter = "getMode", setter = "setModeValue")
    private int mode = MeknucParticleAcceleratorRecipes.MODE_ACCELERATION;

    /** 当前运行 / 候选配方的 ID；-1 逻辑改为 null 表示没有候选配方。 */
    @Nullable
    private ResourceLocation activeRecipeId;

    @ContainerSync(getter = "hasActiveRecipe", setter = "setHasActiveRecipe")
    private boolean hasActiveRecipe;

    @ContainerSync(getter = "getActiveInputDisplay", setter = "setActiveInputDisplay")
    private ItemStack activeInputDisplay = ItemStack.EMPTY;

    @ContainerSync(getter = "getActiveOutputDisplay", setter = "setActiveOutputDisplay")
    private ItemStack activeOutputDisplay = ItemStack.EMPTY;

    @ContainerSync(getter = "getActiveChemicalInputDisplay", setter = "setActiveChemicalInputDisplay")
    private ChemicalStack activeChemicalInputDisplay = ChemicalStack.EMPTY;

    @ContainerSync(getter = "getActiveChemicalOutputDisplay", setter = "setActiveChemicalOutputDisplay")
    private ChemicalStack activeChemicalOutputDisplay = ChemicalStack.EMPTY;

    @ContainerSync(getter = "getProgressTicks", setter = "setProgressTicks")
    private int progressTicks;

    @ContainerSync(getter = "getRecipeDuration", setter = "setRecipeDuration")
    private int recipeDuration;

    @ContainerSync(getter = "getActiveEnergyPerTick", setter = "setActiveEnergyPerTick")
    private double activeEnergyPerTick;

    /** 能量升级后的内部缓存上限（服务端计算，经容器同步给 GUI）。 */
    @ContainerSync(getter = "getEnergyCapacity", setter = "setEnergyCapacity")
    private long energyCapacity = MeknucParticleAcceleratorConstants.ENERGY_CAPACITY;

    /** 成形结构的主方块（控制器）；速度 / 能量升级数据都挂在它身上，未成形时为 null。 */
    private TileEntityMekanism upgradeTile;

    @ContainerSync(getter = "getStatus", setter = "setStatus")
    private int status = MeknucParticleAcceleratorConstants.STATUS_IDLE;

    @ContainerSync(getter = "getTargetInputStack", setter = "setTargetInputStack")
    private ItemStack targetInputStack = ItemStack.EMPTY;

    @ContainerSync(getter = "getTargetOutputStack", setter = "setTargetOutputStack")
    private ItemStack targetOutputStack = ItemStack.EMPTY;

    public MeknucParticleAcceleratorMultiblockData(BlockEntity tile) {
        super(tile);
        processor = new MeknucParticleAcceleratorProcessor(this);
        energyContainer = new ScaledEnergyContainer(this::computeCapacity,
              type -> type == AutomationType.INTERNAL,
              type -> type == AutomationType.INTERNAL || isFormed(),
              this);
        energyContainers.add(energyContainer);

        hydrogenTank = createTank(MekanismChemicals.HYDROGEN, MeknucParticleAcceleratorConstants.CHEMICAL_CAPACITY);
        hotProtonTank = createTank(MeknucChemicals.HOT_PROTON_PLASMA, MeknucParticleAcceleratorConstants.PRODUCT_CAPACITY);
        hotNeutronTank = createTank(MeknucChemicals.HOT_NEUTRON_PLASMA, MeknucParticleAcceleratorConstants.PRODUCT_CAPACITY);
        chemicalTanks.add(hydrogenTank);
        chemicalTanks.add(hotProtonTank);
        chemicalTanks.add(hotNeutronTank);
        // 右侧从顶部往下依次显示 氢气、热质子等离子体、热中子等离子体
        displayTanks = List.of(hydrogenTank, hotProtonTank, hotNeutronTank);

        targetInputSlot = new TargetSlot(MeknucParticleAcceleratorConstants.SLOT_LIMIT, ConstantPredicates.alwaysTrueBi(),
              ConstantPredicates.alwaysTrueBi(), stack -> acceptedTargets.contains(stack.getItem()), this, 146, 112);
        targetOutputSlot = new TargetSlot(MeknucParticleAcceleratorConstants.SLOT_LIMIT, ConstantPredicates.alwaysTrueBi(),
              ConstantPredicates.internalOnly(), ConstantPredicates.alwaysTrue(), this, 168, 112);
        inventorySlots.add(targetInputSlot);
        inventorySlots.add(targetOutputSlot);
    }

    private IChemicalTank createTank(DeferredChemical<Chemical> chemical, long capacity) {
        return VariableCapacityChemicalTank.create(this, () -> capacity,
              stack -> stack.is(chemical.get()), this);
    }

    IChemicalTank tankFor(Chemical chemical) {
        if (chemical == MekanismChemicals.HYDROGEN.get()) {
            return hydrogenTank;
        } else if (chemical == MeknucChemicals.HOT_PROTON_PLASMA.get()) {
            return hotProtonTank;
        } else if (chemical == MeknucChemicals.HOT_NEUTRON_PLASMA.get()) {
            return hotNeutronTank;
        }
        return null;
    }

    void markChanged() {
        markDirty();
    }

    @Override
    public boolean tick(Level world) {
        boolean needsPacket = super.tick(world);
        if (!isRemote()) {
            refreshAcceptedTargets(world);
            if (isFormed()) {
                processor.tick(world);
                syncDisplay();
                if (world.getGameTime() % RECHECK_INTERVAL == 0 && !integrityIntact(world)) {
                    // 只在抽查点真的被破坏时才整环复检，避免正常运行时重置多方块数据、关闭 GUI
                    recheckStructure = true;
                }
            }
        }
        return needsPacket;
    }

    private void refreshAcceptedTargets(Level world) {
        acceptedTargets.clear();
        for (var holder : MeknucParticleAcceleratorRecipes.getRecipes(world)) {
            MeknucParticleAcceleratorRecipe recipe = holder.value();
            if (recipe.hasItemInput()) {
                acceptedTargets.add(recipe.input().getItem());
            }
        }
    }

    private void syncDisplay() {
        long capacity = computeCapacity();
        if (energyCapacity != capacity) {
            energyCapacity = capacity;
        }
        if (energyContainer.getEnergy() > capacity) {
            // 拆掉能量升级后上限变小，超出的部分直接截断
            energyContainer.setEnergy(capacity);
        }
        double energy = energyContainer.getEnergy();
        if (storedEnergyDisplay != energy) {
            storedEnergyDisplay = energy;
        }
        ItemStack input = targetInputSlot.getStack();
        if (!ItemStack.matches(targetInputStack, input)) {
            targetInputStack = input.copy();
        }
        ItemStack output = targetOutputSlot.getStack();
        if (!ItemStack.matches(targetOutputStack, output)) {
            targetOutputStack = output.copy();
        }
    }

    /**
     * 切换工作模式：粒子加速 / 束流收集。切换会放弃当前这一份已投入的材料。
     */
    public boolean changeMode(int newMode) {
        if (newMode != MeknucParticleAcceleratorRecipes.MODE_ACCELERATION
              && newMode != MeknucParticleAcceleratorRecipes.MODE_COLLECTION) {
            return false;
        }
        if (mode == newMode) {
            return true;
        }
        processor.resetProgress();
        clearActiveRecipe();
        status = MeknucParticleAcceleratorConstants.STATUS_IDLE;
        markDirty();
        // 等服务端 tick 下一 tick 再按新模式的配方重新自动检测
        mode = newMode;
        return true;
    }

    /**
     * 抽查几个特征方块是否还在；正常运行时返回 true，不会触发重新校验。
     */
    private boolean integrityIntact(Level world) {
        for (int i = 0; i < monitoredPositions.size(); i++) {
            if (world.getBlockState(monitoredPositions.get(i)).getBlock() != monitoredBlocks.get(i)) {
                return false;
            }
        }
        return true;
    }

    public void setMonitoredBlocks(List<BlockPos> positions, List<Block> blocks) {
        monitoredPositions.clear();
        monitoredPositions.addAll(positions);
        monitoredBlocks.clear();
        monitoredBlocks.addAll(blocks);
    }

    // ---- 升级：速度 / 能量 ----

    /**
     * 由成形后的主方块（控制器）登记自己：多方块里的升级都装在控制器上，
     * 数据类通过它读取已安装的升级数量。
     */
    public void setUpgradeTile(TileEntityMekanism tile) {
        this.upgradeTile = tile;
    }

    /** 能量升级后的内部缓存上限。 */
    public long getEnergyCapacity() {
        return energyCapacity;
    }

    public void setEnergyCapacity(long energyCapacity) {
        this.energyCapacity = energyCapacity;
    }

    private long computeCapacity() {
        if (upgradeTile != null && upgradeTile.supportsUpgrade(Upgrade.ENERGY)) {
            return MekanismUtils.getMaxEnergy(upgradeTile, MeknucParticleAcceleratorConstants.ENERGY_CAPACITY);
        }
        return MeknucParticleAcceleratorConstants.ENERGY_CAPACITY;
    }

    /** 速度升级：缩短配方所需 tick（与其他 Mekanism 机器一致）。 */
    int scaledDuration(MeknucParticleAcceleratorRecipe recipe) {
        if (upgradeTile == null) {
            return recipe.durationTicks();
        }
        return MekanismUtils.getTicks(upgradeTile, recipe.durationTicks());
    }

    /** 速度 / 能量升级：每 tick 能耗；速度提升会按平方关系抬高维持功率。 */
    long scaledEnergyPerTick(MeknucParticleAcceleratorRecipe recipe) {
        if (upgradeTile == null) {
            return recipe.energyPerTick();
        }
        return MekanismUtils.getEnergyPerTick(upgradeTile, recipe.energyPerTick());
    }

    public boolean isRunning() {
        return progressTicks > 0;
    }

    public List<IInventorySlot> getInventorySlots(Mode portMode) {
        return switch (portMode) {
            case TARGET_INPUT -> List.of(targetInputSlot);
            case TARGET_OUTPUT -> List.of(targetOutputSlot);
            default -> Collections.emptyList();
        };
    }

    public List<IChemicalTank> getChemicalTanks(Mode portMode) {
        return switch (portMode) {
            // 输入端口：氢气（束流收集原料）与两种等离子体（粒子加速原料）都可以打进来
            case BEAM_INPUT -> chemicalTanks;
            // 输出端口：只导出已经加工好的热质子 / 热中子等离子体，不会把氢气抽走
            case BEAM_OUTPUT -> List.of(hotProtonTank, hotNeutronTank);
            default -> Collections.emptyList();
        };
    }

    public List<IEnergyContainer> getEnergyContainers(Mode portMode) {
        return portMode == Mode.ENERGY ? List.of(energyContainer) : Collections.emptyList();
    }

    public List<IChemicalTank> getDisplayTanks() {
        return displayTanks;
    }

    /** 控制器和端口共用的一对靶材槽（输入 + 输出）。 */
    public List<IInventorySlot> getTargetSlots() {
        return List.of(targetInputSlot, targetOutputSlot);
    }

    public IInventorySlot getTargetInputSlot() {
        return targetInputSlot;
    }

    public IInventorySlot getTargetOutputSlot() {
        return targetOutputSlot;
    }

    public double getStoredEnergyDisplay() {
        return storedEnergyDisplay;
    }

    public void setStoredEnergyDisplay(double storedEnergyDisplay) {
        this.storedEnergyDisplay = storedEnergyDisplay;
    }

    public int getMode() {
        return mode;
    }

    public void setModeValue(int mode) {
        this.mode = mode;
    }

    public void setActiveRecipe(ResourceLocation id, MeknucParticleAcceleratorRecipe recipe) {
        activeRecipeId = id;
        hasActiveRecipe = true;
        activeInputDisplay = recipe.input().copy();
        activeOutputDisplay = recipe.output().copy();
        activeChemicalInputDisplay = recipe.chemicalInputs().isEmpty()
              ? ChemicalStack.EMPTY : recipe.chemicalInputs().get(0).copy();
        activeChemicalOutputDisplay = recipe.chemicalOutput().copy();
    }

    public void clearActiveRecipe() {
        activeRecipeId = null;
        hasActiveRecipe = false;
        activeInputDisplay = ItemStack.EMPTY;
        activeOutputDisplay = ItemStack.EMPTY;
        activeChemicalInputDisplay = ChemicalStack.EMPTY;
        activeChemicalOutputDisplay = ChemicalStack.EMPTY;
    }

    @Nullable
    public ResourceLocation getActiveRecipeId() {
        return activeRecipeId;
    }

    public void setActiveRecipeId(@Nullable ResourceLocation activeRecipeId) {
        this.activeRecipeId = activeRecipeId;
    }

    public boolean hasActiveRecipe() {
        return hasActiveRecipe;
    }

    public void setHasActiveRecipe(boolean hasActiveRecipe) {
        this.hasActiveRecipe = hasActiveRecipe;
    }

    public ItemStack getActiveInputDisplay() {
        return activeInputDisplay;
    }

    public void setActiveInputDisplay(ItemStack activeInputDisplay) {
        this.activeInputDisplay = activeInputDisplay;
    }

    public ItemStack getActiveOutputDisplay() {
        return activeOutputDisplay;
    }

    public void setActiveOutputDisplay(ItemStack activeOutputDisplay) {
        this.activeOutputDisplay = activeOutputDisplay;
    }

    public ChemicalStack getActiveChemicalInputDisplay() {
        return activeChemicalInputDisplay;
    }

    public void setActiveChemicalInputDisplay(ChemicalStack activeChemicalInputDisplay) {
        this.activeChemicalInputDisplay = activeChemicalInputDisplay;
    }

    public ChemicalStack getActiveChemicalOutputDisplay() {
        return activeChemicalOutputDisplay;
    }

    public void setActiveChemicalOutputDisplay(ChemicalStack activeChemicalOutputDisplay) {
        this.activeChemicalOutputDisplay = activeChemicalOutputDisplay;
    }

    public String getActiveInputShort() {
        if (!activeInputDisplay.isEmpty()) {
            return activeInputDisplay.getHoverName().getString();
        }
        if (!activeChemicalInputDisplay.isEmpty()) {
            return activeChemicalInputDisplay.getChemical().getTextComponent().getString();
        }
        return "-";
    }

    public String getActiveOutputShort() {
        if (!activeChemicalOutputDisplay.isEmpty()) {
            return activeChemicalOutputDisplay.getChemical().getTextComponent().getString();
        }
        if (!activeOutputDisplay.isEmpty()) {
            return activeOutputDisplay.getHoverName().getString();
        }
        return "-";
    }

    public String getActiveInputName() {
        return activeInputDisplay.isEmpty() ? "-" : activeInputDisplay.getHoverName().getString();
    }

    public int getActiveInputCount() {
        return activeInputDisplay.getCount();
    }

    public String getActiveChemicalInputName() {
        return activeChemicalInputDisplay.isEmpty()
              ? "-" : activeChemicalInputDisplay.getChemical().getTextComponent().getString();
    }

    public long getActiveChemicalInputAmount() {
        return activeChemicalInputDisplay.getAmount();
    }

    public int getProgressTicks() {
        return progressTicks;
    }

    public void setProgressTicks(int progressTicks) {
        this.progressTicks = progressTicks;
    }

    public int getRecipeDuration() {
        return recipeDuration;
    }

    public void setRecipeDuration(int recipeDuration) {
        this.recipeDuration = recipeDuration;
    }

    public double getActiveEnergyPerTick() {
        return activeEnergyPerTick;
    }

    public void setActiveEnergyPerTick(double activeEnergyPerTick) {
        this.activeEnergyPerTick = activeEnergyPerTick;
    }

    public int getStatus() {
        return status;
    }

    public void setStatus(int status) {
        this.status = status;
    }

    public ItemStack getTargetInputStack() {
        return targetInputStack;
    }

    public void setTargetInputStack(ItemStack targetInputStack) {
        this.targetInputStack = targetInputStack;
    }

    public ItemStack getTargetOutputStack() {
        return targetOutputStack;
    }

    public void setTargetOutputStack(ItemStack targetOutputStack) {
        this.targetOutputStack = targetOutputStack;
    }

    public void restoreState(@Nullable ResourceLocation activeRecipeId, int progressTicks, int recipeDuration,
          double activeEnergyPerTick, int status, int mode) {
        this.activeRecipeId = activeRecipeId;
        this.progressTicks = progressTicks;
        this.recipeDuration = recipeDuration;
        this.activeEnergyPerTick = activeEnergyPerTick;
        this.status = status;
        this.mode = mode;
    }

    @Override
    public void onCreated(Level world) {
        super.onCreated(world);
        storedEnergyDisplay = energyContainer.getEnergy();
    }

    /**
     * 容量随能量升级变化的能量容器：16 GFE 起，8 级能量升级后到 160 GFE。
     */
    private static class ScaledEnergyContainer extends BasicEnergyContainer {

        private final LongSupplier capacity;

        private ScaledEnergyContainer(LongSupplier capacity, Predicate<AutomationType> canExtract,
              Predicate<AutomationType> canInsert, IContentsListener listener) {
            super(capacity.getAsLong(), canExtract, canInsert, listener);
            this.capacity = capacity;
        }

        @Override
        public long getMaxEnergy() {
            return capacity.getAsLong();
        }
    }

    /** 靶材槽：可设置内部上限，不受原版 64 堆叠限制。 */
    private static class TargetSlot extends BasicInventorySlot {

        private TargetSlot(int limit, BiPredicate<ItemStack, AutomationType> canExtract,
              BiPredicate<ItemStack, AutomationType> canInsert, Predicate<ItemStack> validator, IContentsListener listener,
              int guiX, int guiY) {
            super(limit, canExtract, canInsert, validator, listener, guiX, guiY);
            obeyStackLimit = false;
        }
    }
}
