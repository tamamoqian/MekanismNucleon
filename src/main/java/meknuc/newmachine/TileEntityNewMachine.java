package meknuc.newmachine;

import java.util.List;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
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
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.util.EnumUtils;
import meknuc.machine.MeknucProgressMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TileEntityNewMachine extends MeknucProgressMachine<MeknucNewMachineRecipe> {

    public static final long ENERGY_CAPACITY = 1_000_000L;
    public static final long BASE_ENERGY_USAGE = 1_000L;
    public static final int BASE_PROCESSING_TICKS = 200;
    public static final long CHEMICAL_TANK_CAPACITY = 10_000L;

    private static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
          RecipeError.NOT_ENOUGH_ENERGY,
          RecipeError.NOT_ENOUGH_INPUT,
          RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
          RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    InputInventorySlot itemInput;
    OutputInventorySlot itemOutput;
    ChemicalInventorySlot chemicalFill;
    ChemicalInventorySlot chemicalDrain;
    EnergyInventorySlot energySlot;

    public IChemicalTank chemicalInputTank;
    public IChemicalTank chemicalOutputTank;

    private MachineEnergyContainer<TileEntityNewMachine> energyContainer;
    private final IOutputHandler<ItemStack> itemOutputHandler;
    private final IOutputHandler<ChemicalStack> chemicalOutputHandler;

    public TileEntityNewMachine(BlockPos pos, BlockState state) {
        super(MeknucNewMachineBlocks.NEW_MACHINE, pos, state, TRACKED_ERROR_TYPES, BASE_PROCESSING_TICKS);
        configComponent.setupItemIOConfig(List.of(itemInput), List.of(itemOutput), energySlot, false);
        ConfigInfo chemical = configComponent.getConfig(TransmissionType.CHEMICAL);
        if (chemical != null) {
            chemical.addSlotInfo(DataType.INPUT, new ChemicalSlotInfo(true, false, chemicalInputTank));
            chemical.addSlotInfo(DataType.OUTPUT, new ChemicalSlotInfo(false, true, chemicalOutputTank));
            chemical.addSlotInfo(DataType.INPUT_OUTPUT, new ChemicalSlotInfo(true, true, chemicalInputTank, chemicalOutputTank));
        }
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM, TransmissionType.CHEMICAL);
        for (RelativeSide side : EnumUtils.SIDES) {
            setDefaultSide(TransmissionType.CHEMICAL, DataType.INPUT_OUTPUT, side);
        }
        itemOutputHandler = OutputHelper.getOutputHandler(itemOutput, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
        chemicalOutputHandler = OutputHelper.getOutputHandler(chemicalOutputTank, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
    }

    private void setDefaultSide(TransmissionType type, DataType dataType, RelativeSide side) {
        ConfigInfo info = configComponent.getConfig(type);
        if (info != null) {
            info.setDataType(dataType, side);
        }
    }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        chemicalInputTank = BasicChemicalTank.createModern(CHEMICAL_TANK_CAPACITY,
              (stack, automationType) -> automationType != AutomationType.EXTERNAL,
              (stack, automationType) -> true,
              stack -> true,
              ChemicalAttributeValidator.ALWAYS_ALLOW,
              recipeCacheLookupMonitor);
        chemicalOutputTank = BasicChemicalTank.output(CHEMICAL_TANK_CAPACITY, recipeCacheLookupMonitor);
        ChemicalTankHelper builder = ChemicalTankHelper.forSideWithConfig(this);
        builder.addTank(chemicalInputTank);
        builder.addTank(chemicalOutputTank);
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
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(itemInput = InputInventorySlot.at(recipeCacheLookupMonitor, 28, 16));
        builder.addSlot(itemOutput = OutputInventorySlot.at(recipeCacheLookupMonitor, 132, 16));
        builder.addSlot(chemicalFill = ChemicalInventorySlot.fill(chemicalInputTank, recipeCacheLookupMonitor, 28, 40));
        builder.addSlot(chemicalDrain = ChemicalInventorySlot.drain(chemicalOutputTank, recipeCacheLookupMonitor, 132, 40));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 88, 40));
        itemInput.setSlotType(ContainerSlotType.INPUT);
        itemOutput.setSlotType(ContainerSlotType.OUTPUT);
        chemicalFill.setSlotType(ContainerSlotType.INPUT);
        chemicalFill.setSlotOverlay(SlotOverlay.MINUS);
        chemicalDrain.setSlotType(ContainerSlotType.OUTPUT);
        chemicalDrain.setSlotOverlay(SlotOverlay.PLUS);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        energySlot.fillContainerOrConvert();
        chemicalFill.fillTank();
        chemicalDrain.drainTank();
        clientEnergyUsed = processRecipe();
        return sendUpdatePacket;
    }

    @Nullable
    @Override
    protected MeknucNewMachineRecipe findRecipe() {
        if (level == null || !hasAnyInput()) {
            return null;
        }
        for (RecipeHolder<MeknucNewMachineRecipe> holder : level.getRecipeManager()
              .getAllRecipesFor(MeknucNewMachineRecipes.RECIPE_TYPE.get())) {
            MeknucNewMachineRecipe recipe = holder.value();
            if (MeknucNewMachineCachedRecipe.canConsume(recipe, itemInputArray(), chemicalInputArray(), new IExtendedFluidTank[0])) {
                return recipe;
            }
        }
        return null;
    }

    @NotNull
    @Override
    protected CachedRecipe<MeknucNewMachineRecipe> createNewCachedRecipe(@NotNull MeknucNewMachineRecipe recipe) {
        setBaseTicksRequired(recipe.durationTicks());
        return new MeknucNewMachineCachedRecipe(recipe, recheckAllRecipeErrors, itemInputArray(), chemicalInputArray(),
              new IExtendedFluidTank[0], List.of(itemOutputHandler), List.of(chemicalOutputHandler), List.of())
              .setErrorsChanged(this::onErrorsChanged)
              .setCanHolderFunction(this::canFunction)
              .setActive(this::setActive)
              .setEnergyRequirements(() -> energyPerTick(recipe), energyContainer)
              .setRequiredTicks(this::getTicksRequired)
              .setBaselineMaxOperations(this::getOperationsPerTick)
              .setOnFinish(this::markForSave)
              .setOperatingTicksChanged(this::setOperatingTicks);
    }

    private long energyPerTick(MeknucNewMachineRecipe recipe) {
        long energy = recipe.energy();
        if (energy <= 0L) {
            return 0L;
        }
        return Math.max(1L, (energy + getTicksRequired() - 1L) / getTicksRequired());
    }

    @Override
    public MachineEnergyContainer<TileEntityNewMachine> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    protected boolean hasInputForRecipe() {
        return hasAnyInput();
    }

    private boolean hasAnyInput() {
        return !itemInput.isEmpty() || !chemicalInputTank.isEmpty();
    }

    private IInventorySlot[] itemInputArray() {
        return new IInventorySlot[]{itemInput};
    }

    private IChemicalTank[] chemicalInputArray() {
        return new IChemicalTank[]{chemicalInputTank};
    }
}
