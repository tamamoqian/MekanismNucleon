package meknuc.fuelassembly;

import java.util.List;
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
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.MekanismUtils;
import meknuc.items.MeknucItemEmptyFuelUnit;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Fuel rod assembly machine. The first input slot is strictly limited to the empty fuel unit item.
 */
public class TileEntityFuelRodAssembly extends TileEntityMekanism {

    public static final long ENERGY_CAPACITY = 1_000_000L;
    public static final long BASE_ENERGY_USAGE = 1_500L;
    public static final int BASE_PROCESSING_TICKS = 160;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_ENERGY = 4;

    InputInventorySlot emptyFuelSlot;
    InputInventorySlot materialSlot;
    OutputInventorySlot outputSlot;
    EnergyInventorySlot energySlot;

    private MachineEnergyContainer<TileEntityFuelRodAssembly> energyContainer;
    private int progress;
    private int ticksRequired = BASE_PROCESSING_TICKS;
    private int status = STATUS_IDLE;
    private long clientEnergyUsed;
    private MeknucFuelRodAssemblyRecipe currentRecipe;
    private RecipeManager recipeManager;
    private List<MeknucFuelRodAssemblyRecipe> cachedRecipes = List.of();

    public TileEntityFuelRodAssembly(BlockPos pos, BlockState state) {
        super(MeknucFuelRodAssemblyBlocks.FUEL_ROD_ASSEMBLY_MACHINE, pos, state);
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
        builder.addSlot(emptyFuelSlot = InputInventorySlot.at(stack -> stack.getItem() instanceof MeknucItemEmptyFuelUnit,
              listener, 46, 17));
        builder.addSlot(materialSlot = InputInventorySlot.at(listener, 64, 17));
        builder.addSlot(outputSlot = OutputInventorySlot.at(listener, 116, 35));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 64, 53));
        emptyFuelSlot.setSlotType(ContainerSlotType.INPUT);
        materialSlot.setSlotType(ContainerSlotType.INPUT);
        outputSlot.setSlotType(ContainerSlotType.OUTPUT);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        energySlot.fillContainerOrConvert();
        long usedEnergy = 0L;
        if (level == null) {
            clientEnergyUsed = 0L;
            return sendUpdatePacket;
        }

        List<MeknucFuelRodAssemblyRecipe> recipes = getCachedRecipes();
        if (currentRecipe != null && (recipes.contains(currentRecipe) == false || !matches(currentRecipe))) {
            resetProgress();
        }
        if (currentRecipe == null) {
            for (MeknucFuelRodAssemblyRecipe recipe : recipes) {
                if (matches(recipe)) {
                    currentRecipe = recipe;
                    break;
                }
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
        if (!canFitOutput(currentRecipe.output())) {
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
            emptyFuelSlot.shrinkStack((int) currentRecipe.emptyFuel().getNeededAmount(emptyFuelSlot.getStack()), Action.EXECUTE);
            materialSlot.shrinkStack((int) currentRecipe.material().getNeededAmount(materialSlot.getStack()), Action.EXECUTE);
            outputSlot.insertItem(currentRecipe.output(), Action.EXECUTE, AutomationType.INTERNAL);
            setProgress(0);
            currentRecipe = null;
        } else {
            setProgress(nextProgress);
        }
        markForSave();
        clientEnergyUsed = usedEnergy;
        return sendUpdatePacket;
    }

    private List<MeknucFuelRodAssemblyRecipe> getCachedRecipes() {
        if (level == null) {
            return List.of();
        }
        RecipeManager manager = level.getRecipeManager();
        if (manager != recipeManager) {
            recipeManager = manager;
            cachedRecipes = manager.getAllRecipesFor(MeknucFuelRodAssemblyRecipes.RECIPE_TYPE.get())
                  .stream().map(RecipeHolder::value).toList();
        }
        return cachedRecipes;
    }

    private boolean matches(MeknucFuelRodAssemblyRecipe recipe) {
        return recipe.emptyFuel().test(emptyFuelSlot.getStack()) && recipe.material().test(materialSlot.getStack());
    }

    private boolean canFitOutput(ItemStack output) {
        return outputSlot.insertItem(output, Action.SIMULATE, AutomationType.INTERNAL).isEmpty();
    }

    private boolean hasAnyInput() {
        return !emptyFuelSlot.isEmpty() || !materialSlot.isEmpty();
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
        tag.putInt("fuel_rod_assembly_progress", progress);
        tag.putInt("fuel_rod_assembly_ticks_required", ticksRequired);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        progress = Math.max(0, tag.getInt("fuel_rod_assembly_progress"));
        int savedTicks = tag.getInt("fuel_rod_assembly_ticks_required");
        if (savedTicks > 0) {
            ticksRequired = savedTicks;
        }
    }

    public MachineEnergyContainer<TileEntityFuelRodAssembly> getEnergyContainer() {
        return energyContainer;
    }

    public int getProgressPercent() {
        return ticksRequired <= 0 ? 0 : Math.min(100, progress * 100 / ticksRequired);
    }

    public int getStatus() {
        return status;
    }

    public long getEnergyUsed() {
        return clientEnergyUsed;
    }

    private void setProgress(int progress) {
        this.progress = Math.max(0, progress);
    }

    private void setStatus(int status) {
        this.status = status;
    }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(() -> progress, this::setProgress));
        container.track(SyncableInt.create(() -> ticksRequired, value -> ticksRequired = Math.max(1, value)));
        container.track(SyncableInt.create(this::getStatus, this::setStatus));
        container.track(SyncableLong.create(this::getEnergyUsed, value -> clientEnergyUsed = value));
    }
}
