package meknuc.centrifuge;

import java.util.List;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.Upgrade;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.MekanismUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * 单方块高速气体离心机。
 *
 * <p>一个输入气体罐、三个输出气体罐。每 tick 从输入罐中找到第一条满足输入量、输出空间和能量条件的
 * JSON 配方，消耗能量推进处理进度，完成时一次性消耗输入气体并写入 1~3 个输出气体罐。
 * 处理逻辑使用 Mekanism 的机器基类、能量容器、化学品罐、物品槽位和升级机制。
 */
public class TileEntityHighSpeedGasCentrifuge extends TileEntityMekanism {

    public static final long ENERGY_CAPACITY = 1_000_000L;
    public static final long BASE_ENERGY_USAGE = 2_000L;
    public static final int BASE_PROCESSING_TICKS = 100;
    public static final long INPUT_CAPACITY = 64_000L;
    public static final long OUTPUT_CAPACITY = 64_000L;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_ENERGY = 4;

    public IChemicalTank inputTank;
    public IChemicalTank outputTank1;
    public IChemicalTank outputTank2;
    public IChemicalTank outputTank3;

    private MachineEnergyContainer<TileEntityHighSpeedGasCentrifuge> energyContainer;
    ChemicalInventorySlot inputSlot;
    ChemicalInventorySlot outputSlot1;
    ChemicalInventorySlot outputSlot2;
    ChemicalInventorySlot outputSlot3;
    EnergyInventorySlot energySlot;

    private int progress;
    private int ticksRequired = BASE_PROCESSING_TICKS;
    private int status = STATUS_IDLE;
    private long clientEnergyUsed;
    private MeknucHighSpeedGasCentrifugeRecipe currentRecipe;
    private RecipeManager recipeManager;
    private List<MeknucHighSpeedGasCentrifugeRecipe> cachedRecipes = List.of();

    public TileEntityHighSpeedGasCentrifuge(BlockPos pos, BlockState state) {
        super(MeknucHighSpeedGasCentrifugeBlocks.HIGH_SPEED_GAS_CENTRIFUGE, pos, state);
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        ChemicalTankHelper builder = ChemicalTankHelper.forSide(facingSupplier);
        builder.addTank(inputTank = BasicChemicalTank.createModern(INPUT_CAPACITY,
              (stack, automationType) -> automationType != AutomationType.EXTERNAL,
              (stack, automationType) -> true,
              stack -> true,
              ChemicalAttributeValidator.ALWAYS_ALLOW,
              listener));
        builder.addTank(outputTank1 = BasicChemicalTank.output(OUTPUT_CAPACITY, listener));
        builder.addTank(outputTank2 = BasicChemicalTank.output(OUTPUT_CAPACITY, listener));
        builder.addTank(outputTank3 = BasicChemicalTank.output(OUTPUT_CAPACITY, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSide(facingSupplier);
        builder.addContainer(energyContainer = MachineEnergyContainer.input(this, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSide(facingSupplier);
        builder.addSlot(inputSlot = ChemicalInventorySlot.fill(inputTank, listener, 5, 56));
        builder.addSlot(outputSlot1 = ChemicalInventorySlot.drain(outputTank1, listener, 76, 56));
        builder.addSlot(outputSlot2 = ChemicalInventorySlot.drain(outputTank2, listener, 98, 56));
        builder.addSlot(outputSlot3 = ChemicalInventorySlot.drain(outputTank3, listener, 120, 56));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 155, 14));

        inputSlot.setSlotType(ContainerSlotType.INPUT);
        inputSlot.setSlotOverlay(SlotOverlay.MINUS);
        outputSlot1.setSlotType(ContainerSlotType.OUTPUT);
        outputSlot1.setSlotOverlay(SlotOverlay.PLUS);
        outputSlot2.setSlotType(ContainerSlotType.OUTPUT);
        outputSlot2.setSlotOverlay(SlotOverlay.PLUS);
        outputSlot3.setSlotType(ContainerSlotType.OUTPUT);
        outputSlot3.setSlotOverlay(SlotOverlay.PLUS);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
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
        }
        if (currentRecipe == null) {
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
        if (!canFitOutputs(currentRecipe)) {
            setStatus(STATUS_OUTPUT_FULL);
            setActive(false);
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }

        long energyPerTick = energyContainer.getEnergyPerTick();
        if (energyPerTick > 0L && energyContainer.getEnergy() < energyPerTick) {
            setStatus(STATUS_NO_ENERGY);
            setActive(false);
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }
        if (energyPerTick > 0L) {
            usedEnergy = energyContainer.extract(energyPerTick, Action.EXECUTE, AutomationType.INTERNAL);
            if (usedEnergy < energyPerTick) {
                setStatus(STATUS_NO_ENERGY);
                setActive(false);
                clientEnergyUsed = usedEnergy;
                return sendUpdatePacket;
            }
        }

        setStatus(STATUS_RUNNING);
        setActive(true);
        int nextProgress = progress + 1;
        if (nextProgress >= ticksRequired) {
            long inputAmount = currentRecipe.getInput().getNeededAmount(input);
            if (inputAmount > 0L) {
                inputTank.extract(inputAmount, Action.EXECUTE, AutomationType.INTERNAL);
            }
            List<ChemicalStack> outputs = currentRecipe.outputs();
            for (int i = 0; i < outputs.size(); i++) {
                outputTank(i).insert(outputs.get(i).copy(), Action.EXECUTE, AutomationType.INTERNAL);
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

    private List<MeknucHighSpeedGasCentrifugeRecipe> getCachedRecipes() {
        if (level == null) {
            return List.of();
        }
        RecipeManager manager = level.getRecipeManager();
        if (manager != recipeManager) {
            recipeManager = manager;
            cachedRecipes = manager.getAllRecipesFor(MeknucHighSpeedGasCentrifugeRecipes.RECIPE_TYPE.get())
                  .stream().map(RecipeHolder::value).toList();
        }
        return cachedRecipes;
    }

    private boolean canFitOutputs(MeknucHighSpeedGasCentrifugeRecipe recipe) {
        List<ChemicalStack> outputs = recipe.outputs();
        for (int i = 0; i < outputs.size(); i++) {
            ChemicalStack output = outputs.get(i);
            IChemicalTank tank = outputTank(i);
            if (!tank.isEmpty() && !tank.isTypeEqual(output)) {
                return false;
            }
            if (tank.getCapacity() - tank.getStored() < output.getAmount()) {
                return false;
            }
        }
        return true;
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
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == Upgrade.SPEED) {
            ticksRequired = Math.max(1, MekanismUtils.getTicks(this, BASE_PROCESSING_TICKS));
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
