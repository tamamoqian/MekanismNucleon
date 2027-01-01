package meknuc.fuelassembly;

import java.util.List;
import mekanism.api.IContentsListener;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.outputs.IOutputHandler;
import mekanism.api.recipes.outputs.OutputHelper;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import meknuc.MeknucClient;
import meknuc.items.MeknucItemEmptyFuelUnit;
import meknuc.items.MeknucItemFuelRodBase;
import meknuc.machine.MeknucProgressMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TileEntityFuelRodAssembly extends MeknucProgressMachine<MeknucFuelRodAssemblyRecipe> {

    public static final long ENERGY_CAPACITY = 1_000_000L;
    public static final long BASE_ENERGY_USAGE = 1_500L;
    public static final int BASE_PROCESSING_TICKS = 160;

    private static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
          RecipeError.NOT_ENOUGH_ENERGY,
          RecipeError.NOT_ENOUGH_INPUT,
          RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
          RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    InputInventorySlot emptyFuelSlot;
    InputInventorySlot fuelRodSlot;
    InputInventorySlot materialSlot;
    InputInventorySlot materialSlot2;
    InputInventorySlot materialSlot3;
    OutputInventorySlot outputSlot;
    EnergyInventorySlot energySlot;

    private MachineEnergyContainer<TileEntityFuelRodAssembly> energyContainer;
    private final IOutputHandler<net.minecraft.world.item.ItemStack> outputHandler;

    public TileEntityFuelRodAssembly(BlockPos pos, BlockState state) {
        super(MeknucFuelRodAssemblyBlocks.FUEL_ROD_ASSEMBLY_MACHINE, pos, state, TRACKED_ERROR_TYPES, BASE_PROCESSING_TICKS);
        ConfigInfo itemConfig = configComponent.getConfig(TransmissionType.ITEM);
        if (itemConfig != null) {
            itemConfig.addSlotInfo(DataType.INPUT, new InventorySlotInfo(true, false, emptyFuelSlot));
            itemConfig.addSlotInfo(DataType.INPUT_1, new InventorySlotInfo(true, false, fuelRodSlot));
            itemConfig.addSlotInfo(DataType.INPUT_2, new InventorySlotInfo(true, false, materialSlot, materialSlot2));
            itemConfig.addSlotInfo(DataType.EXTRA, new InventorySlotInfo(true, false, materialSlot3));
            itemConfig.addSlotInfo(DataType.OUTPUT, new InventorySlotInfo(false, true, outputSlot));
            itemConfig.addSlotInfo(DataType.INPUT_OUTPUT,
                  new InventorySlotInfo(true, true, emptyFuelSlot, fuelRodSlot, materialSlot, materialSlot2, materialSlot3, outputSlot));
            itemConfig.addSlotInfo(DataType.ENERGY, new InventorySlotInfo(true, true, energySlot));
        }
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
        outputHandler = OutputHelper.getOutputHandler(outputSlot, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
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
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = MachineEnergyContainer.input(this, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        builder.addSlot(emptyFuelSlot = InputInventorySlot.at(
              stack -> stack.getItem() instanceof MeknucItemEmptyFuelUnit
                    || stack.getItem() instanceof MeknucItemFuelRodBase, recipeCacheLookupMonitor, 13, 28));
        builder.addSlot(materialSlot = InputInventorySlot.at(recipeCacheLookupMonitor, 13, 6));
        builder.addSlot(materialSlot2 = InputInventorySlot.at(recipeCacheLookupMonitor, 13, 51));
        builder.addSlot(materialSlot3 = InputInventorySlot.at(recipeCacheLookupMonitor, 37, 28));
        builder.addSlot(fuelRodSlot = InputInventorySlot.at(
              stack -> stack.getItem() instanceof MeknucItemFuelRodBase, recipeCacheLookupMonitor, 37, 6));
        builder.addSlot(outputSlot = OutputInventorySlot.at(recipeCacheLookupMonitor, 129, 30));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 64, 53));
        emptyFuelSlot.setSlotType(ContainerSlotType.INPUT);
        fuelRodSlot.setSlotType(ContainerSlotType.INPUT);
        materialSlot.setSlotType(ContainerSlotType.INPUT);
        materialSlot2.setSlotType(ContainerSlotType.INPUT);
        materialSlot3.setSlotType(ContainerSlotType.INPUT);
        outputSlot.setSlotType(ContainerSlotType.OUTPUT);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        energySlot.fillContainerOrConvert();
        clientEnergyUsed = processRecipe();
        return sendUpdatePacket;
    }

    @Nullable
    @Override
    protected MeknucFuelRodAssemblyRecipe findRecipe() {
        if (level == null || !hasAnyInput()) {
            return null;
        }
        IInventorySlot[] materials = materialSlots();
        for (RecipeHolder<MeknucFuelRodAssemblyRecipe> holder : level.getRecipeManager()
              .getAllRecipesFor(MeknucFuelRodAssemblyRecipes.RECIPE_TYPE.get())) {
            MeknucFuelRodAssemblyRecipe recipe = holder.value();
            if (MeknucFuelRodAssemblyCachedRecipe.canConsume(recipe, emptyFuelSlot, fuelRodSlot, materials, 1)) {
                return recipe;
            }
        }
        return null;
    }

    @NotNull
    @Override
    protected CachedRecipe<MeknucFuelRodAssemblyRecipe> createNewCachedRecipe(@NotNull MeknucFuelRodAssemblyRecipe recipe) {
        return new MeknucFuelRodAssemblyCachedRecipe(recipe, recheckAllRecipeErrors, emptyFuelSlot, fuelRodSlot,
              materialSlots(), outputHandler)
              .setErrorsChanged(this::onErrorsChanged)
              .setCanHolderFunction(this::canFunction)
              .setActive(this::setActive)
              .setEnergyRequirements(energyContainer::getEnergyPerTick, energyContainer)
              .setRequiredTicks(this::getTicksRequired)
              .setBaselineMaxOperations(this::getOperationsPerTick)
              .setOnFinish(this::markForSave)
              .setOperatingTicksChanged(this::setOperatingTicks);
    }

    @Override
    public MachineEnergyContainer<TileEntityFuelRodAssembly> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    protected boolean hasInputForRecipe() {
        return hasAnyInput();
    }

    @Nullable
    @Override
    protected String getLegacyProgressKey() {
        return "fuel_rod_assembly_progress";
    }

    private IInventorySlot[] materialSlots() {
        return new IInventorySlot[]{materialSlot, materialSlot2, materialSlot3};
    }

    private boolean hasAnyInput() {
        return !emptyFuelSlot.isEmpty() || !fuelRodSlot.isEmpty() || !materialSlot.isEmpty()
              || !materialSlot2.isEmpty() || !materialSlot3.isEmpty();
    }
}
