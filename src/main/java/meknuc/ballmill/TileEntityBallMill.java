package meknuc.ballmill;

import java.util.List;
import mekanism.api.IContentsListener;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.cache.CachedRecipe.OperationTracker.RecipeError;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.inputs.InputHelper;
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
import mekanism.common.util.MekanismUtils;
import meknuc.machine.MeknucProgressMachine;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class TileEntityBallMill extends MeknucProgressMachine<MeknucBallMillRecipe> {

    public static final long ENERGY_CAPACITY = 1_000_000L;
    public static final long BASE_ENERGY_USAGE = 1_000L;
    public static final int BASE_PROCESSING_TICKS = 200;
    public static final int INPUT_SLOT_COUNT = 1;
    public static final int OUTPUT_SLOT_COUNT = 2;

    private static final List<RecipeError> TRACKED_ERROR_TYPES = List.of(
          RecipeError.NOT_ENOUGH_ENERGY,
          RecipeError.NOT_ENOUGH_INPUT,
          RecipeError.NOT_ENOUGH_OUTPUT_SPACE,
          RecipeError.INPUT_DOESNT_PRODUCE_OUTPUT);

    InputInventorySlot inputSlot;
    OutputInventorySlot outputSlot1;
    OutputInventorySlot outputSlot2;
    EnergyInventorySlot energySlot;

    private MachineEnergyContainer<TileEntityBallMill> energyContainer;
    private final IInputHandler<ItemStack> inputHandler;
    private final IOutputHandler<ItemStack> outputHandler1;
    private final IOutputHandler<ItemStack> outputHandler2;

    public TileEntityBallMill(BlockPos pos, BlockState state) {
        super(MeknucBallMillBlocks.BALL_MILL, pos, state, TRACKED_ERROR_TYPES, BASE_PROCESSING_TICKS);
        configComponent.setupItemIOConfig(List.of(inputSlot), List.of(outputSlot1, outputSlot2), energySlot, false);
        configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        ejectorComponent = new TileComponentEjector(this);
        ejectorComponent.setOutputData(configComponent, TransmissionType.ITEM);
        inputHandler = InputHelper.getInputHandler(inputSlot, RecipeError.NOT_ENOUGH_INPUT);
        outputHandler1 = OutputHelper.getOutputHandler(outputSlot1, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
        outputHandler2 = OutputHelper.getOutputHandler(outputSlot2, RecipeError.NOT_ENOUGH_OUTPUT_SPACE);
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
        builder.addSlot(inputSlot = InputInventorySlot.at(recipeCacheLookupMonitor, 64, 17));
        builder.addSlot(outputSlot1 = OutputInventorySlot.at(recipeCacheLookupMonitor, 116, 35));
        builder.addSlot(outputSlot2 = OutputInventorySlot.at(recipeCacheLookupMonitor, 136, 35));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 64, 53));
        inputSlot.setSlotType(ContainerSlotType.INPUT);
        outputSlot1.setSlotType(ContainerSlotType.OUTPUT);
        outputSlot2.setSlotType(ContainerSlotType.OUTPUT);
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
    protected MeknucBallMillRecipe findRecipe() {
        if (level == null) {
            return null;
        }
        ItemStack stack = inputSlot.getStack();
        if (stack.isEmpty()) {
            return null;
        }
        for (RecipeHolder<MeknucBallMillRecipe> holder : level.getRecipeManager()
              .getAllRecipesFor(MeknucBallMillRecipes.RECIPE_TYPE.get())) {
            MeknucBallMillRecipe recipe = holder.value();
            if (recipe.input().testType(stack)) {
                return recipe;
            }
        }
        return null;
    }

    @NotNull
    @Override
    protected CachedRecipe<MeknucBallMillRecipe> createNewCachedRecipe(@NotNull MeknucBallMillRecipe recipe) {
        setBaseTicksRequired(recipe.duration());
        return new MeknucBallMillCachedRecipe(recipe, recheckAllRecipeErrors, inputHandler, outputHandler1, outputHandler2)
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
    public MachineEnergyContainer<TileEntityBallMill> getEnergyContainer() {
        return energyContainer;
    }

    @Override
    protected boolean hasInputForRecipe() {
        return !inputSlot.isEmpty();
    }

    @Nullable
    @Override
    protected String getLegacyProgressKey() {
        return "ball_mill_progress";
    }
}
