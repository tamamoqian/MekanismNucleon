package meknuc.fuelassembly;

import java.util.ArrayList;
import java.util.EnumSet;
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
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.InventorySlotInfo;
import mekanism.common.tile.interfaces.ISideConfiguration;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UpgradeUtils;
import meknuc.MeknucClient;
import meknuc.items.MeknucItemEmptyFuelUnit;
import meknuc.items.MeknucItemFuelRodBase;
import meknuc.items.MeknucItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.NotNull;

/**
 * Fuel rod assembly machine. The first input slot is strictly limited to the empty fuel unit item.
 */
public class TileEntityFuelRodAssembly extends TileEntityMekanism implements ISideConfiguration {

    public static final long ENERGY_CAPACITY = 1_000_000L;
    public static final long BASE_ENERGY_USAGE = 1_500L;
    public static final int BASE_PROCESSING_TICKS = 160;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_ENERGY = 4;

    InputInventorySlot emptyFuelSlot;
    /** 额外燃料棒输入槽：用于放燃料棒，绑定侧面配置输入(0)通道。 */
    InputInventorySlot fuelRodSlot;
    InputInventorySlot materialSlot;
    InputInventorySlot materialSlot2;
    InputInventorySlot materialSlot3;
    OutputInventorySlot outputSlot;
    EnergyInventorySlot energySlot;

    private MachineEnergyContainer<TileEntityFuelRodAssembly> energyContainer;
    public final TileComponentConfig configComponent;
    public TileComponentEjector ejectorComponent;
    private int progress;
    private int ticksRequired = BASE_PROCESSING_TICKS;
    private int operationsPerTick = 1;
    private int status = STATUS_IDLE;
    private long clientEnergyUsed;
    private MeknucFuelRodAssemblyRecipe currentRecipe;
    private RecipeManager recipeManager;
    private List<MeknucFuelRodAssemblyRecipe> cachedRecipes = List.of();

    public TileEntityFuelRodAssembly(BlockPos pos, BlockState state) {
        super(MeknucFuelRodAssemblyBlocks.FUEL_ROD_ASSEMBLY_MACHINE, pos, state);
        // Mekanism 原生侧面配置：物品（输入/输出）与能量输入
        this.configComponent = new TileComponentConfig(this,
              EnumSet.of(TransmissionType.ITEM, TransmissionType.ENERGY));
        // 物品输入槽与 Mekanism 侧面配置通道绑定：
        // 输入 = 空燃料单元槽；输入1 = 燃料棒槽；输入2 = 材料槽 1、2；输入3（EXTRA）= 材料槽 3。
        ConfigInfo itemConfig = this.configComponent.getConfig(TransmissionType.ITEM);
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
        this.configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        this.ejectorComponent = new TileComponentEjector(this);
        this.ejectorComponent.setOutputData(this.configComponent, TransmissionType.ITEM);
    }

    @Override
    public void setRemoved() {
        super.setRemoved();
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
    protected IEnergyContainerHolder getInitialEnergyContainers(IContentsListener listener) {
        EnergyContainerHelper builder = EnergyContainerHelper.forSideWithConfig(this);
        builder.addContainer(energyContainer = MachineEnergyContainer.input(this, listener));
        return builder.build();
    }

    @NotNull
    @Override
    protected IInventorySlotHolder getInitialInventory(IContentsListener listener) {
        InventorySlotHelper builder = InventorySlotHelper.forSideWithConfig(this);
        // 输入槽 0：保留空燃料单元兼容，同时允许直接放燃料棒（燃料棒输入槽）。
        builder.addSlot(emptyFuelSlot = InputInventorySlot.at(
              stack -> stack.getItem() instanceof MeknucItemEmptyFuelUnit
                    || stack.getItem() instanceof MeknucItemFuelRodBase, listener, 13, 28));
        builder.addSlot(materialSlot = InputInventorySlot.at(listener, 13, 6));
        builder.addSlot(materialSlot2 = InputInventorySlot.at(listener, 13, 51));
        builder.addSlot(materialSlot3 = InputInventorySlot.at(listener, 37, 28));
        // 额外燃料棒槽（绑定侧面配置输入(0)通道）。
        builder.addSlot(fuelRodSlot = InputInventorySlot.at(
              stack -> stack.getItem() instanceof MeknucItemFuelRodBase, listener, 37, 6));
        builder.addSlot(outputSlot = OutputInventorySlot.at(listener, 129, 30));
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
        if (ejectorComponent != null) {
            ejectorComponent.tickServer();
        }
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
            if (currentRecipe != null) {
                ticksRequired = Math.max(1, MekanismUtils.getTicks(this, BASE_PROCESSING_TICKS));
                operationsPerTick = MekanismUtils.getOperationsPerTick(this, BASE_PROCESSING_TICKS, 1);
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
        int maxOps = ticksRequired <= 1 ? Math.max(1, operationsPerTick) : 1;
        long energyPerTick = energyContainer.getEnergyPerTick();
        if (energyPerTick > 0L) {
            long energyOps = energyContainer.getEnergy() / energyPerTick;
            maxOps = (int) Math.min(maxOps, Math.min(Integer.MAX_VALUE, energyOps));
        }
        ItemStack product = currentRecipe.output();
        if (product.getCount() > 0) {
            maxOps = Math.min(maxOps, product.getMaxStackSize() / product.getCount());
        }
        while (maxOps > 0 && !canRun(currentRecipe, maxOps)) {
            maxOps--;
        }
        while (maxOps > 0 && !canFitOutput(product, maxOps)) {
            maxOps--;
        }
        if (maxOps <= 0) {
            if (energyPerTick > 0L && energyContainer.getEnergy() < energyPerTick) {
                setStatus(STATUS_NO_ENERGY);
            } else if (!canFitOutput(product, 1)) {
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
            consumeRecipe(currentRecipe, maxOps);
            ItemStack scaled = product.copy();
            scaled.setCount(product.getCount() * maxOps);
            outputSlot.insertItem(scaled, Action.EXECUTE, AutomationType.INTERNAL);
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

    /** 判断配方的 empty_fuel 是否真的是空燃料单元（使用槽 0）；否则它只是第一材料。 */
    private static boolean usesEmptyFuelSlot(MeknucFuelRodAssemblyRecipe recipe) {
        ItemStackIngredient ingredient = recipe.emptyFuel();
        if (ingredient.testType(new ItemStack(MeknucItems.EMPTY_FUEL_UNIT.get()))) {
            return true;
        }
        for (ItemStack representation : ingredient.getRepresentations()) {
            if (representation.getItem() instanceof MeknucItemEmptyFuelUnit) {
                return true;
            }
        }
        return false;
    }

    private boolean matches(MeknucFuelRodAssemblyRecipe recipe) {
        return canRun(recipe, 1);
    }

    /** 模拟配方连续执行 {@code operations} 次所需的原料是否足够；不修改真实库存。 */
    private boolean canRun(MeknucFuelRodAssemblyRecipe recipe, int operations) {
        if (usesEmptyFuelSlot(recipe)) {
            ItemStack emptyStack = emptyFuelSlot.getStack();
            long emptyNeed = recipe.emptyFuel().getNeededAmount(emptyStack);
            if (emptyNeed <= 0L || emptyStack.getCount() < emptyNeed * operations) {
                return false;
            }
            return canConsumeIngredients(recipe.materials(), operations, materialSlots());
        }
        if (isFuelRodIngredient(recipe.emptyFuel())) {
            if (!canConsumeIngredients(java.util.List.of(recipe.emptyFuel()), operations, fuelRodSlots())) {
                return false;
            }
            return canConsumeIngredients(recipe.materials(), operations, materialSlots());
        }
        java.util.List<ItemStackIngredient> all = new ArrayList<>();
        all.add(recipe.emptyFuel());
        all.addAll(recipe.materials());
        return canConsumeIngredients(all, operations, materialSlots());
    }

    private static boolean isFuelRodIngredient(ItemStackIngredient ingredient) {
        for (ItemStack representation : ingredient.getRepresentations()) {
            if (representation.getItem() instanceof MeknucItemFuelRodBase) {
                return true;
            }
        }
        return false;
    }

    private long requiredAmount(ItemStackIngredient ingredient, InputInventorySlot... slots) {
        for (InputInventorySlot slot : slots) {
            ItemStack stack = slot.getStack();
            if (!stack.isEmpty() && ingredient.testType(stack)) {
                long need = ingredient.getNeededAmount(stack);
                if (need > 0L) {
                    return need;
                }
            }
        }
        for (ItemStack representation : ingredient.getRepresentations()) {
            long need = ingredient.getNeededAmount(representation);
            if (need > 0L) {
                return need;
            }
        }
        return -1L;
    }

    /** 按顺序模拟消耗指定槽位中的多个原料，避免原料相同/重叠时重复计数。 */
    private boolean canConsumeIngredients(java.util.List<ItemStackIngredient> ingredients, int operations,
          InputInventorySlot... slots) {
        int[] available = new int[slots.length];
        for (int i = 0; i < slots.length; i++) {
            available[i] = slots[i].getStack().getCount();
        }
        for (ItemStackIngredient ingredient : ingredients) {
            long remaining = requiredAmount(ingredient, slots);
            if (remaining <= 0L) {
                return false;
            }
            remaining *= (long) operations;
            for (int i = 0; i < slots.length && remaining > 0L; i++) {
                ItemStack stack = slots[i].getStack();
                if (available[i] > 0 && !stack.isEmpty() && ingredient.testType(stack)) {
                    int take = (int) Math.min(remaining, available[i]);
                    available[i] -= take;
                    remaining -= take;
                }
            }
            if (remaining > 0L) {
                return false;
            }
        }
        return true;
    }

    private void consumeRecipe(MeknucFuelRodAssemblyRecipe recipe, int operations) {
        if (usesEmptyFuelSlot(recipe)) {
            long emptyNeed = recipe.emptyFuel().getNeededAmount(emptyFuelSlot.getStack());
            if (emptyNeed > 0L) {
                emptyFuelSlot.shrinkStack((int) Math.min(Integer.MAX_VALUE, emptyNeed * operations), Action.EXECUTE);
            }
            consumeIngredients(recipe.materials(), operations, materialSlots());
        } else if (isFuelRodIngredient(recipe.emptyFuel())) {
            consumeIngredients(java.util.List.of(recipe.emptyFuel()), operations, fuelRodSlots());
            consumeIngredients(recipe.materials(), operations, materialSlots());
        } else {
            java.util.List<ItemStackIngredient> all = new ArrayList<>();
            all.add(recipe.emptyFuel());
            all.addAll(recipe.materials());
            consumeIngredients(all, operations, materialSlots());
        }
    }

    private void consumeIngredients(java.util.List<ItemStackIngredient> ingredients, int operations,
          InputInventorySlot... slots) {
        for (ItemStackIngredient ingredient : ingredients) {
            long remaining = requiredAmount(ingredient, slots);
            if (remaining <= 0L) {
                continue;
            }
            remaining *= (long) operations;
            for (InputInventorySlot slot : slots) {
                if (remaining <= 0L) {
                    break;
                }
                ItemStack stack = slot.getStack();
                if (!stack.isEmpty() && ingredient.testType(stack)) {
                    int take = (int) Math.min(remaining, stack.getCount());
                    slot.shrinkStack(take, Action.EXECUTE);
                    remaining -= take;
                }
            }
        }
    }

    private InputInventorySlot[] materialSlots() {
        return new InputInventorySlot[]{materialSlot, materialSlot2, materialSlot3};
    }

    private InputInventorySlot[] fuelRodSlots() {
        return new InputInventorySlot[]{emptyFuelSlot, fuelRodSlot};
    }

    private boolean canFitOutput(ItemStack output, int operations) {
        if (output.isEmpty()) {
            return true;
        }
        ItemStack scaled = output.copy();
        long total = (long) output.getCount() * operations;
        if (total > scaled.getMaxStackSize()) {
            return false;
        }
        scaled.setCount((int) total);
        return outputSlot.insertItem(scaled, Action.SIMULATE, AutomationType.INTERNAL).isEmpty();
    }

    private boolean hasAnyInput() {
        return !emptyFuelSlot.isEmpty() || !fuelRodSlot.isEmpty() || !materialSlot.isEmpty()
              || !materialSlot2.isEmpty() || !materialSlot3.isEmpty();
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
            operationsPerTick = MekanismUtils.getOperationsPerTick(this, BASE_PROCESSING_TICKS, 1);
        }
    }

    @Override
    public @NotNull List<Component> getInfo(@NotNull Upgrade upgrade) {
        return UpgradeUtils.getMultScaledInfo(this, upgrade);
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
