package meknuc.centrifuge;

import java.util.List;
import java.util.Map;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.IChemicalHandler;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
import mekanism.common.capabilities.Capabilities;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.slot.SlotOverlay;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.IBoundingBlock;
import mekanism.common.util.MekanismUtils;
import meknuc.MeknucClient;
import meknuc.machine.MeknucProgressMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TileEntityHighSpeedGasCentrifuge extends MeknucProgressMachine<MeknucHighSpeedGasCentrifugeRecipe>
      implements IBoundingBlock {

    public static final long ENERGY_CAPACITY = 500_000L;
    public static final long BASE_ENERGY_USAGE = 2_000L;
    public static final int BASE_PROCESSING_TICKS = 100;
    public static final long INPUT_CAPACITY = 100_000L;
    public static final long OUTPUT_CAPACITY = 10_000L;
    public static final int OUTPUT_COUNT = 3;

    private static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
          RecipeError.NOT_ENOUGH_ENERGY,
          RecipeError.NOT_ENOUGH_INPUT,
          RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
          RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    public IChemicalTank inputTank;
    public IChemicalTank outputTank1;
    public IChemicalTank outputTank2;
    public IChemicalTank outputTank3;

    ChemicalInventorySlot inputSlot;
    ChemicalInventorySlot outputSlot1;
    ChemicalInventorySlot outputSlot2;
    ChemicalInventorySlot outputSlot3;
    EnergyInventorySlot energySlot;

    private MachineEnergyContainer<TileEntityHighSpeedGasCentrifuge> energyContainer;
    private final IInputHandler<ChemicalStack> inputHandler;
    private final List<IOutputHandler<ChemicalStack>> outputHandlers;

    public TileEntityHighSpeedGasCentrifuge(BlockPos pos, BlockState state) {
        super(MeknucHighSpeedGasCentrifugeBlocks.HIGH_SPEED_GAS_CENTRIFUGE, pos, state, TRACKED_ERROR_TYPES, BASE_PROCESSING_TICKS);
        configComponent.setupItemIOConfig(List.of(inputSlot),
              List.of(outputSlot1, outputSlot2, outputSlot3), energySlot, false);
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            itemConfig.addSlotInfo(DataType.OUTPUT_1, new InventorySlotInfo(false, true, new IInventorySlot[]{outputSlot1}));
            itemConfig.addSlotInfo(DataType.OUTPUT_2, new InventorySlotInfo(false, true, new IInventorySlot[]{outputSlot2}));
        }
        ConfigInfo chemicalConfig = configComponent.getConfig(TransmissionType.CHEMICAL);
        if (chemicalConfig != null) {
            chemicalConfig.addSlotInfo(DataType.INPUT, new ChemicalSlotInfo(true, false, inputTank));
            chemicalConfig.addSlotInfo(DataType.OUTPUT,
                  new ChemicalSlotInfo(false, true, outputTank1, outputTank2, outputTank3));
            chemicalConfig.addSlotInfo(DataType.OUTPUT_1, new ChemicalSlotInfo(false, true, outputTank1));
            chemicalConfig.addSlotInfo(DataType.OUTPUT_2, new ChemicalSlotInfo(false, true, outputTank2));
            chemicalConfig.addSlotInfo(DataType.EXTRA, new ChemicalSlotInfo(false, true, outputTank3));
            chemicalConfig.addSlotInfo(DataType.INPUT_OUTPUT,
                  new ChemicalSlotInfo(true, true, inputTank, outputTank1, outputTank2, outputTank3));
        }
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM, TransmissionType.CHEMICAL);
        inputHandler = InputHelper.getInputHandler(inputTank, RecipeError.NOT_ENOUGH_INPUT);
        outputHandlers = List.of(
              OutputHelper.getOutputHandler(outputTank1, RecipeError.NOT_ENOUGH_OUTPUT_SPACE),
              OutputHelper.getOutputHandler(outputTank2, RecipeError.NOT_ENOUGH_OUTPUT_SPACE),
              OutputHelper.getOutputHandler(outputTank3, RecipeError.NOT_ENOUGH_OUTPUT_SPACE));
    }

    @Override
    public void onAdded() {
        super.onAdded();
        resyncMasterToBounding();
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
        if (level != null && level.isClientSide) {
            MeknucClient.stopTileSound(getBlockPos());
        }
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        inputTank = BasicChemicalTank.createModern(INPUT_CAPACITY,
              (stack, automationType) -> automationType != AutomationType.EXTERNAL,
              (stack, automationType) -> true,
              stack -> true,
              ChemicalAttributeValidator.ALWAYS_ALLOW,
              recipeCacheLookupMonitor);
        outputTank1 = BasicChemicalTank.output(OUTPUT_CAPACITY, recipeCacheLookupMonitor);
        outputTank2 = BasicChemicalTank.output(OUTPUT_CAPACITY, recipeCacheLookupMonitor);
        outputTank3 = BasicChemicalTank.output(OUTPUT_CAPACITY, recipeCacheLookupMonitor);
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
        inputSlot = ChemicalInventorySlot.fill(inputTank, recipeCacheLookupMonitor, 15, 82);
        outputSlot1 = ChemicalInventorySlot.drain(outputTank1, recipeCacheLookupMonitor, 113, 82);
        outputSlot2 = ChemicalInventorySlot.drain(outputTank2, recipeCacheLookupMonitor, 135, 82);
        outputSlot3 = ChemicalInventorySlot.drain(outputTank3, recipeCacheLookupMonitor, 157, 82);
        energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 62, 82);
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
        ejectExtraOutput();
        energySlot.fillContainerOrConvert();
        inputSlot.fillTank();
        outputSlot1.drainTank();
        outputSlot2.drainTank();
        outputSlot3.drainTank();
        clientEnergyUsed = processRecipe();
        return sendUpdatePacket;
    }

    @Nullable
    @Override
    protected MeknucHighSpeedGasCentrifugeRecipe findRecipe() {
        if (level == null) {
            return null;
        }
        ChemicalStack input = inputTank.getStack();
        if (input.isEmpty()) {
            return null;
        }
        for (RecipeHolder<MeknucHighSpeedGasCentrifugeRecipe> holder : level.getRecipeManager()
              .getAllRecipesFor(MeknucHighSpeedGasCentrifugeRecipes.RECIPE_TYPE.get())) {
            MeknucHighSpeedGasCentrifugeRecipe recipe = holder.value();
            if (recipe.inputSlot() == 0 && recipe.getInput().test(input)) {
                return recipe;
            }
        }
        return null;
    }

    @NotNull
    @Override
    protected CachedRecipe<MeknucHighSpeedGasCentrifugeRecipe> createNewCachedRecipe(@NotNull MeknucHighSpeedGasCentrifugeRecipe recipe) {
        setBaseTicksRequired(recipe.duration());
        return new MeknucCentrifugeCachedRecipe(recipe, recheckAllRecipeErrors, inputHandler, outputHandlers)
              .setErrorsChanged(this::onErrorsChanged)
              .setCanHolderFunction(this::canFunction)
              .setActive(this::setActive)
              .setEnergyRequirements(() -> MekanismUtils.getEnergyPerTick(this, recipe.energy()), energyContainer)
              .setRequiredTicks(this::getTicksRequired)
              .setBaselineMaxOperations(this::getOperationsPerTick)
              .setOnFinish(this::markForSave)
              .setOperatingTicksChanged(this::setOperatingTicks);
    }

    @Override
    public MachineEnergyContainer<TileEntityHighSpeedGasCentrifuge> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    protected boolean hasInputForRecipe() {
        return !inputTank.isEmpty();
    }

    @Nullable
    @Override
    protected String getLegacyProgressKey() {
        return "centrifuge_progress";
    }

    private void ejectExtraOutput() {
        if (level == null || outputTank3 == null || outputTank3.isEmpty()) {
            return;
        }
        ConfigInfo chemicalConfig = configComponent.getConfig(TransmissionType.CHEMICAL);
        if (chemicalConfig == null || !chemicalConfig.isEjecting()) {
            return;
        }
        for (Map.Entry<RelativeSide, DataType> entry : chemicalConfig.getSideConfig()) {
            if (entry.getValue() != DataType.EXTRA) {
                continue;
            }
            Direction direction = entry.getKey().getDirection(getDirection());
            BlockPos targetPos = getBlockPos().relative(direction);
            IChemicalHandler handler = level.getCapability(Capabilities.CHEMICAL.block(), targetPos, direction.getOpposite());
            if (handler == null) {
                continue;
            }
            ChemicalStack stack = outputTank3.getStack();
            if (stack.isEmpty()) {
                return;
            }
            ChemicalStack remainder = handler.insertChemical(stack.copy(), Action.EXECUTE);
            long inserted = stack.getAmount() - remainder.getAmount();
            if (inserted > 0L) {
                outputTank3.extract(inserted, Action.EXECUTE, AutomationType.INTERNAL);
            }
        }
    }
}
