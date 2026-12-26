package meknuc.centrifuge;

import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import meknuc.MeknucClient;
import meknuc.MeknucMachineSettings;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.energy.IEnergyContainer;
import mekanism.api.inventory.IInventorySlot;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.integration.energy.EnergyCompatUtils;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.ISideConfiguration;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 单方块高速气体离心机。
 *
 * <p>一个输入气体罐、三个输出气体罐。每 tick 从输入罐中找到第一条满足输入量、输出空间和能量条件的
 * JSON 配方，消耗能量推进处理进度，完成时一次性消耗输入气体并写入 1~3 个输出气体罐。
 * 处理逻辑使用 Mekanism 的机器基类、能量容器、化学品罐、物品槽位和升级机制。
 */
public class TileEntityHighSpeedGasCentrifuge extends TileEntityMekanism implements ISideConfiguration {

    public static final long DEFAULT_ENERGY_CAPACITY = 1_000_000L;
    /** 内部能量缓存量；可由编辑器“修改逻辑 → 能量缓存量”写入 jar 后覆盖。 */
    public static long ENERGY_CAPACITY = MeknucMachineSettings.energyCapacity("high_speed_gas_centrifuge", DEFAULT_ENERGY_CAPACITY);
    public static final long BASE_ENERGY_USAGE = 2_000L;
    public static final int BASE_PROCESSING_TICKS = 100;
    public static final long INPUT_CAPACITY = 64_000L;
    public static final long OUTPUT_CAPACITY = 64_000L;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_ENERGY = 4;

    public static final int OUTPUT_COUNT = 3;

    public IChemicalTank inputTank;
    public IChemicalTank outputTank1;
    public IChemicalTank outputTank2;
    public IChemicalTank outputTank3;

    private MachineEnergyContainer<TileEntityHighSpeedGasCentrifuge> energyContainer;
    public final TileComponentConfig configComponent;
    public TileComponentEjector ejectorComponent;
    ChemicalInventorySlot inputSlot;
    ChemicalInventorySlot outputSlot1;
    ChemicalInventorySlot outputSlot2;
    ChemicalInventorySlot outputSlot3;
    EnergyInventorySlot energySlot;

    private int progress;
    private int ticksRequired = BASE_PROCESSING_TICKS;
    private int operationsPerTick = 1;
    private int status = STATUS_IDLE;
    private long clientEnergyUsed;
    private MeknucHighSpeedGasCentrifugeRecipe currentRecipe;
    private RecipeManager recipeManager;
    private List<RecipeHolder<MeknucHighSpeedGasCentrifugeRecipe>> cachedRecipeHolders = List.of();
    private List<MeknucHighSpeedGasCentrifugeRecipe> cachedRecipes = List.of();

    public TileEntityHighSpeedGasCentrifuge(BlockPos pos, BlockState state) {
        super(MeknucHighSpeedGasCentrifugeBlocks.HIGH_SPEED_GAS_CENTRIFUGE, pos, state);
        // 使用 Mekanism 原生侧面配置组件，界面与交互完全沿用 Mekanism 的侧面配置窗口
        this.configComponent = new TileComponentConfig(this,
              EnumSet.of(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.ENERGY));
        this.configComponent.setupItemIOConfig(List.of(inputSlot),
              List.of(outputSlot1, outputSlot2, outputSlot3), energySlot, false);
        ConfigInfo itemConfig = this.configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            itemConfig.addSlotInfo(DataType.OUTPUT_1, new InventorySlotInfo(false, true, new IInventorySlot[]{outputSlot1}));
            itemConfig.addSlotInfo(DataType.OUTPUT_2, new InventorySlotInfo(false, true, new IInventorySlot[]{outputSlot2}));
        }
        ConfigInfo chemicalConfig = this.configComponent.getConfig(TransmissionType.CHEMICAL);
        if (chemicalConfig != null) {
            chemicalConfig.addSlotInfo(DataType.INPUT, new ChemicalSlotInfo(true, false, inputTank));
            chemicalConfig.addSlotInfo(DataType.OUTPUT,
                  new ChemicalSlotInfo(false, true, outputTank1, outputTank2, outputTank3));
            chemicalConfig.addSlotInfo(DataType.OUTPUT_1, new ChemicalSlotInfo(false, true, outputTank1));
            chemicalConfig.addSlotInfo(DataType.OUTPUT_2, new ChemicalSlotInfo(false, true, outputTank2));
            // 用 Mekanism 原生黄色 EXTRA 类型作为“输出（3）”，绑定第三个内部化学品缓存罐。
            chemicalConfig.addSlotInfo(DataType.EXTRA, new ChemicalSlotInfo(false, true, outputTank3));
            chemicalConfig.addSlotInfo(DataType.INPUT_OUTPUT,
                  new ChemicalSlotInfo(true, true, inputTank, outputTank1, outputTank2, outputTank3));
        }
        this.configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        this.ejectorComponent = new TileComponentEjector(this);
        this.ejectorComponent.setOutputData(this.configComponent, TransmissionType.ITEM, TransmissionType.CHEMICAL);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        // 与 Mekanism 机器音效逻辑一致：机器被破坏/移除时立即停止循环音效
        if (level != null && level.isClientSide) {
            MeknucClient.stopTileSound(getBlockPos());
        }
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
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        long inputCapacity = MeknucMachineSettings.bufferCapacity(
              "high_speed_gas_centrifuge", "chemical", "input:0", INPUT_CAPACITY);
        long outputCapacity1 = MeknucMachineSettings.bufferCapacity(
              "high_speed_gas_centrifuge", "chemical", "output:0", OUTPUT_CAPACITY);
        long outputCapacity2 = MeknucMachineSettings.bufferCapacity(
              "high_speed_gas_centrifuge", "chemical", "output:1", OUTPUT_CAPACITY);
        long outputCapacity3 = MeknucMachineSettings.bufferCapacity(
              "high_speed_gas_centrifuge", "chemical", "output:2", OUTPUT_CAPACITY);
        inputTank = BasicChemicalTank.createModern(inputCapacity,
              (stack, automationType) -> automationType != AutomationType.EXTERNAL,
              (stack, automationType) -> true,
              stack -> true,
              ChemicalAttributeValidator.ALWAYS_ALLOW,
              listener);
        outputTank1 = BasicChemicalTank.output(outputCapacity1, listener);
        outputTank2 = BasicChemicalTank.output(outputCapacity2, listener);
        outputTank3 = BasicChemicalTank.output(outputCapacity3, listener);
        ChemicalTankHelper builder = ChemicalTankHelper.forSideWithConfig(this);
        builder.addTank(inputTank);
        builder.addTank(outputTank1);
        builder.addTank(outputTank2);
        builder.addTank(outputTank3);
        return builder.build();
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
        inputSlot = ChemicalInventorySlot.fill(inputTank, listener, 5, 56);
        outputSlot1 = ChemicalInventorySlot.drain(outputTank1, listener, 76, 56);
        outputSlot2 = ChemicalInventorySlot.drain(outputTank2, listener, 98, 56);
        outputSlot3 = ChemicalInventorySlot.drain(outputTank3, listener, 120, 56);
        energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 155, 14);

        inputSlot.setSlotType(ContainerSlotType.INPUT);
        inputSlot.setSlotOverlay(SlotOverlay.MINUS);
        outputSlot1.setSlotType(ContainerSlotType.OUTPUT);
        outputSlot1.setSlotOverlay(SlotOverlay.PLUS);
        outputSlot2.setSlotType(ContainerSlotType.OUTPUT);
        outputSlot2.setSlotOverlay(SlotOverlay.PLUS);
        outputSlot3.setSlotType(ContainerSlotType.OUTPUT);
        outputSlot3.setSlotOverlay(SlotOverlay.PLUS);
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(inputSlot);
        builder.addSlot(outputSlot1);
        builder.addSlot(outputSlot2);
        builder.addSlot(outputSlot3);
        builder.addSlot(energySlot);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        if (ejectorComponent != null) {
            ejectorComponent.tickServer();
        }
        ejectExtraOutput();
        energySlot.fillContainerOrConvert();
        inputSlot.fillTank();
        outputSlot1.drainTank();
        outputSlot2.drainTank();
        outputSlot3.drainTank();

        long usedEnergy = 0L;
        if (level == null) {
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }

        List<MeknucHighSpeedGasCentrifugeRecipe> recipes = getCachedRecipes();
        ChemicalStack input = inputTank.getStack();
        if (input.isEmpty()) {
            resetProgress();
            setStatus(STATUS_IDLE);
            setActive(false);
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }

        if (currentRecipe != null && (progress <= 0 || !recipes.contains(currentRecipe) || !currentRecipe.test(input))) {
            resetProgress();
        }
        if (currentRecipe == null) {
            for (MeknucHighSpeedGasCentrifugeRecipe recipe : recipes) {
                if (recipe.test(input)) {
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
            setStatus(STATUS_NO_RECIPE);
            setActive(false);
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }
        if (currentRecipe.inputSlot() != 0) {
            // 本机器只有一个输入罐（输入槽 0）
            setStatus(STATUS_NO_RECIPE);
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
        // 与 Mekanism CachedRecipe 相同的批量操作规则：
        // 速度升级让单次处理时间低于 1 tick 时，每 tick 执行 operationsPerTick 次操作，
        // 能量、输入、输出按实际执行次数等比例放大，直到被能量/输入/输出空间限制。
        int maxOps = ticksRequired <= 1 ? Math.max(1, operationsPerTick) : 1;
        long energyPerTick = MekanismUtils.getEnergyPerTick(this, currentRecipe.energy());
        if (energyPerTick > 0L) {
            long energyOps = energyContainer.getEnergy() / energyPerTick;
            maxOps = (int) Math.min(maxOps, Math.min(Integer.MAX_VALUE, energyOps));
        }
        long inputNeeded = currentRecipe.getInput().getNeededAmount(input);
        if (inputNeeded > 0L) {
            maxOps = (int) Math.min(maxOps, Math.min(Integer.MAX_VALUE, inputTank.getStored() / inputNeeded));
        }
        maxOps = limitOpsByOutputs(currentRecipe, maxOps);
        if (maxOps <= 0) {
            if (energyPerTick > 0L && energyContainer.getEnergy() < energyPerTick) {
                setStatus(STATUS_NO_ENERGY);
            } else if (!canFitOutputs(currentRecipe)) {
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
            if (inputNeeded > 0L) {
                inputTank.extract(inputNeeded * (long) maxOps, Action.EXECUTE, AutomationType.INTERNAL);
            }
            List<ChemicalStack> outputs = currentRecipe.outputs();
            List<Integer> outputSlots = currentRecipe.outputSlots();
            for (int i = 0; i < outputs.size(); i++) {
                int slot = i < outputSlots.size() ? outputSlots.get(i) : i;
                if (slot >= 0 && slot < OUTPUT_COUNT) {
                    ChemicalStack output = outputs.get(i);
                    outputTank(slot).insert(output.copyWithAmount(output.getAmount() * (long) maxOps),
                          Action.EXECUTE, AutomationType.INTERNAL);
                }
            }
            setProgress(0);
            currentRecipe = null;
        } else {
            setProgress(nextProgress);
        }
        markForSave();
        clientEnergyUsed = usedEnergy;
        return sendUpdatePacket;
    }

    /** EXTRA 在 Mekanism 中默认不是可输出类型，这里为“输出（3）”补上向相邻方块自动输出。 */
    private void ejectExtraOutput() {
        if (level == null || outputTank3 == null || outputTank3.isEmpty()) return;
        ConfigInfo chemicalConfig = configComponent.getConfig(TransmissionType.CHEMICAL);
        if (chemicalConfig == null || !chemicalConfig.isEjecting()) return;
        for (Map.Entry<RelativeSide, DataType> entry : chemicalConfig.getSideConfig()) {
            if (entry.getValue() != DataType.EXTRA) continue;
            Direction direction = entry.getKey().getDirection(getDirection());
            BlockPos targetPos = getBlockPos().relative(direction);
            IChemicalHandler handler = level.getCapability(Capabilities.CHEMICAL.block(), targetPos, direction.getOpposite());
            if (handler == null) continue;
            ChemicalStack stack = outputTank3.getStack();
            if (stack.isEmpty()) return;
            ChemicalStack remainder = handler.insertChemical(stack.copy(), Action.EXECUTE);
            long inserted = stack.getAmount() - remainder.getAmount();
            if (inserted > 0L) {
                outputTank3.extract(inserted, Action.EXECUTE, AutomationType.INTERNAL);
            }
        }
    }

    private List<MeknucHighSpeedGasCentrifugeRecipe> getCachedRecipes() {
        if (level == null) {
            return List.of();
        }
        RecipeManager manager = level.getRecipeManager();
        // RecipeManager 在 /reload 后可能复用同一实例，但 RecipeHolder 列表会变化；
        // 必须同时比较 holder 列表，否则机器会继续使用旧配方。
        List<RecipeHolder<MeknucHighSpeedGasCentrifugeRecipe>> holders =
              List.copyOf(manager.getAllRecipesFor(MeknucHighSpeedGasCentrifugeRecipes.RECIPE_TYPE.get()));
        if (manager != recipeManager || !holders.equals(cachedRecipeHolders)) {
            recipeManager = manager;
            cachedRecipeHolders = holders;
            cachedRecipes = holders.stream().map(RecipeHolder::value).toList();
        }
        return cachedRecipes;
    }

    private boolean canFitOutputs(MeknucHighSpeedGasCentrifugeRecipe recipe) {
        List<ChemicalStack> outputs = recipe.outputs();
        List<Integer> outputSlots = recipe.outputSlots();
        boolean[] usedSlots = new boolean[OUTPUT_COUNT];
        for (int i = 0; i < outputs.size(); i++) {
            int slot = i < outputSlots.size() ? outputSlots.get(i) : i;
            if (slot < 0 || slot >= OUTPUT_COUNT || usedSlots[slot]) {
                // 超出本机 3 个输出罐范围，或两个输出绑定了同一个输出罐
                return false;
            }
            usedSlots[slot] = true;
            ChemicalStack output = outputs.get(i);
            IChemicalTank tank = outputTank(slot);
            if (!tank.isEmpty() && !tank.isTypeEqual(output)) {
                return false;
            }
            if (tank.getCapacity() - tank.getStored() < output.getAmount()) {
                return false;
            }
        }
        return true;
    }

    /** 按输出罐剩余空间/类型限制本 tick 最多可执行的配方次数（同一次配方可批量多次）。 */
    private int limitOpsByOutputs(MeknucHighSpeedGasCentrifugeRecipe recipe, int maxOps) {
        List<ChemicalStack> outputs = recipe.outputs();
        List<Integer> outputSlots = recipe.outputSlots();
        boolean[] usedSlots = new boolean[OUTPUT_COUNT];
        int ops = Math.max(0, maxOps);
        for (int i = 0; i < outputs.size(); i++) {
            int slot = i < outputSlots.size() ? outputSlots.get(i) : i;
            if (slot < 0 || slot >= OUTPUT_COUNT || usedSlots[slot]) {
                return 0;
            }
            usedSlots[slot] = true;
            ChemicalStack output = outputs.get(i);
            IChemicalTank tank = outputTank(slot);
            if (!tank.isEmpty() && !tank.isTypeEqual(output)) {
                return 0;
            }
            if (output.getAmount() <= 0L) {
                continue;
            }
            long space = tank.getCapacity() - tank.getStored();
            ops = Math.min(ops, (int) Math.min(Integer.MAX_VALUE, space / output.getAmount()));
        }
        return ops;
    }

    private IChemicalTank outputTank(int index) {
        return switch (index) {
            case 0 -> outputTank1;
            case 1 -> outputTank2;
            case 2 -> outputTank3;
            default -> throw new IllegalArgumentException("Invalid output tank index: " + index);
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
        tag.putInt("centrifuge_progress", progress);
        tag.putInt("centrifuge_ticks_required", ticksRequired);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        progress = Math.max(0, tag.getInt("centrifuge_progress"));
        int savedTicks = tag.getInt("centrifuge_ticks_required");
        if (savedTicks > 0) {
            ticksRequired = savedTicks;
        }
    }

    public MachineEnergyContainer<TileEntityHighSpeedGasCentrifuge> getEnergyContainer() {
        return energyContainer;
    }

    public int getProgress() {
        return progress;
    }

    private void setProgress(int progress) {
        this.progress = Math.max(0, progress);
    }

    public int getTicksRequired() {
        return ticksRequired;
    }

    private void setTicksRequired(int ticksRequired) {
        this.ticksRequired = Math.max(1, ticksRequired);
    }

    public int getProgressPercent() {
        return ticksRequired <= 0 ? 0 : Math.min(100, progress * 100 / ticksRequired);
    }

    public int getStatus() {
        return status;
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
