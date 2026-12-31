package meknuc.newmachine;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.IContentsListener;
import mekanism.api.RelativeSide;
import mekanism.api.Upgrade;
import mekanism.api.chemical.BasicChemicalTank;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.chemical.attribute.ChemicalAttributeValidator;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.common.capabilities.energy.MachineEnergyContainer;
import mekanism.common.capabilities.fluid.VariableCapacityFluidTank;
import mekanism.common.capabilities.holder.chemical.ChemicalTankHelper;
import mekanism.common.capabilities.holder.chemical.IChemicalTankHolder;
import mekanism.common.capabilities.holder.energy.EnergyContainerHelper;
import mekanism.common.capabilities.holder.energy.IEnergyContainerHolder;
import mekanism.common.capabilities.holder.fluid.FluidTankHelper;
import mekanism.common.capabilities.holder.fluid.IFluidTankHolder;
import mekanism.common.capabilities.holder.slot.IInventorySlotHolder;
import mekanism.common.capabilities.holder.slot.InventorySlotHelper;
import mekanism.common.inventory.container.MekanismContainer;
import mekanism.common.inventory.container.slot.ContainerSlotType;
import mekanism.common.inventory.container.sync.SyncableInt;
import mekanism.common.inventory.container.sync.SyncableLong;
import mekanism.common.inventory.slot.EnergyInventorySlot;
import mekanism.common.inventory.slot.FluidInventorySlot;
import mekanism.common.inventory.slot.InputInventorySlot;
import mekanism.common.inventory.slot.OutputInventorySlot;
import mekanism.common.inventory.slot.chemical.ChemicalInventorySlot;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.tile.component.TileComponentConfig;
import mekanism.common.tile.component.TileComponentEjector;
import mekanism.common.tile.component.config.ConfigInfo;
import mekanism.common.tile.component.config.DataType;
import mekanism.common.tile.component.config.slot.ChemicalSlotInfo;
import mekanism.common.tile.component.config.slot.FluidSlotInfo;
import mekanism.common.tile.interfaces.ISideConfiguration;
import mekanism.common.util.EnumUtils;
import mekanism.common.util.MekanismUtils;
import mekanism.common.util.UpgradeUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;

/** 乏燃料处置室：通用物品/化学品/流体输入输出配方。 */
public class TileEntityNewMachine extends TileEntityMekanism implements ISideConfiguration {
    public static final long ENERGY_CAPACITY = 1_000_000L;
    public static final long BASE_ENERGY_USAGE = 1_000L;
    public static final int BASE_PROCESSING_TICKS = 200;
    public static final long CHEMICAL_TANK_CAPACITY = 10_000L;
    public static final int FLUID_TANK_CAPACITY = 10_000;

    public static final int STATUS_IDLE = 0;
    public static final int STATUS_RUNNING = 1;
    public static final int STATUS_NO_RECIPE = 2;
    public static final int STATUS_OUTPUT_FULL = 3;
    public static final int STATUS_NO_ENERGY = 4;

    InputInventorySlot itemInput1, itemInput2, itemInput3, itemInput4;
    OutputInventorySlot itemOutput1, itemOutput2, itemOutput3, itemOutput4;
    ChemicalInventorySlot chemicalFill1, chemicalFill2, chemicalFill3, chemicalFill4;
    ChemicalInventorySlot chemicalDrain1, chemicalDrain2, chemicalDrain3, chemicalDrain4;
    FluidInventorySlot fluidFill1, fluidFill2, fluidFill3, fluidFill4;
    FluidInventorySlot fluidDrain1, fluidDrain2, fluidDrain3, fluidDrain4;
    EnergyInventorySlot energySlot;

    public IChemicalTank chemicalInputTank1, chemicalInputTank2, chemicalInputTank3, chemicalInputTank4;
    public IChemicalTank chemicalOutputTank1, chemicalOutputTank2, chemicalOutputTank3, chemicalOutputTank4;
    public IExtendedFluidTank fluidInputTank1, fluidInputTank2, fluidInputTank3, fluidInputTank4;
    public IExtendedFluidTank fluidOutputTank1, fluidOutputTank2, fluidOutputTank3, fluidOutputTank4;

    private MachineEnergyContainer<TileEntityNewMachine> energyContainer;
    public final TileComponentConfig configComponent;
    public TileComponentEjector ejectorComponent;
    private int progress;
    private int ticksRequired = BASE_PROCESSING_TICKS;
    private int status = STATUS_IDLE;
    private long clientEnergyUsed;
    private MeknucNewMachineRecipe currentRecipe;
    private RecipeManager recipeManager;
    private List<RecipeHolder<MeknucNewMachineRecipe>> cachedRecipeHolders = List.of();
    private List<MeknucNewMachineRecipe> cachedRecipes = List.of();

    public TileEntityNewMachine(BlockPos pos, BlockState state) {
        super(MeknucNewMachineBlocks.NEW_MACHINE, pos, state);
        this.configComponent = new TileComponentConfig(this,
              EnumSet.of(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.FLUID, TransmissionType.ENERGY));
        this.configComponent.setupItemIOConfig(List.of(itemInput1, itemInput2, itemInput3, itemInput4),
              List.of(itemOutput1, itemOutput2, itemOutput3, itemOutput4), energySlot, false);
        ConfigInfo chemical = this.configComponent.getConfig(TransmissionType.CHEMICAL);
        if (chemical != null) {
            chemical.addSlotInfo(DataType.INPUT, new ChemicalSlotInfo(true, false,
                  chemicalInputTank1, chemicalInputTank2, chemicalInputTank3, chemicalInputTank4));
            chemical.addSlotInfo(DataType.OUTPUT, new ChemicalSlotInfo(false, true,
                  chemicalOutputTank1, chemicalOutputTank2, chemicalOutputTank3, chemicalOutputTank4));
            chemical.addSlotInfo(DataType.INPUT_OUTPUT, new ChemicalSlotInfo(true, true,
                  chemicalInputTank1, chemicalInputTank2, chemicalInputTank3, chemicalInputTank4,
                  chemicalOutputTank1, chemicalOutputTank2, chemicalOutputTank3, chemicalOutputTank4));
        }
        ConfigInfo fluid = this.configComponent.getConfig(TransmissionType.FLUID);
        if (fluid != null) {
            fluid.addSlotInfo(DataType.INPUT, new FluidSlotInfo(true, false,
                  fluidInputTank1, fluidInputTank2, fluidInputTank3, fluidInputTank4));
            fluid.addSlotInfo(DataType.OUTPUT, new FluidSlotInfo(false, true,
                  fluidOutputTank1, fluidOutputTank2, fluidOutputTank3, fluidOutputTank4));
            fluid.addSlotInfo(DataType.INPUT_OUTPUT, new FluidSlotInfo(true, true,
                  fluidInputTank1, fluidInputTank2, fluidInputTank3, fluidInputTank4,
                  fluidOutputTank1, fluidOutputTank2, fluidOutputTank3, fluidOutputTank4));
        }
        this.configComponent.setupInputConfig(TransmissionType.ENERGY, energyContainer);
        this.ejectorComponent = new TileComponentEjector(this);
        this.ejectorComponent.setOutputData(this.configComponent, TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.FLUID);
        // 默认允许从任意面输入能量/物品/化学品/流体，并可输出物品/化学品/流体；
        // 用户仍可在侧面配置窗口内逐面修改。
        for (RelativeSide side : EnumUtils.SIDES) {
            setDefaultSide(TransmissionType.ENERGY, DataType.INPUT, side);
            setDefaultSide(TransmissionType.ITEM, DataType.INPUT_OUTPUT, side);
            setDefaultSide(TransmissionType.CHEMICAL, DataType.INPUT_OUTPUT, side);
            setDefaultSide(TransmissionType.FLUID, DataType.INPUT_OUTPUT, side);
        }
    }

    private void setDefaultSide(TransmissionType type, DataType dataType, RelativeSide side) {
        ConfigInfo info = this.configComponent.getConfig(type);
        if (info != null) {
            info.setDataType(dataType, side);
        }
    }

    @Override public TileComponentConfig getConfig() { return configComponent; }
    @Override public TileComponentEjector getEjector() { return ejectorComponent; }

    @NotNull
    @Override
    public IChemicalTankHolder getInitialChemicalTanks(IContentsListener listener) {
        chemicalInputTank1 = createChemicalInputTank(listener);
        chemicalInputTank2 = createChemicalInputTank(listener);
        chemicalInputTank3 = createChemicalInputTank(listener);
        chemicalInputTank4 = createChemicalInputTank(listener);
        chemicalOutputTank1 = BasicChemicalTank.output(CHEMICAL_TANK_CAPACITY, listener);
        chemicalOutputTank2 = BasicChemicalTank.output(CHEMICAL_TANK_CAPACITY, listener);
        chemicalOutputTank3 = BasicChemicalTank.output(CHEMICAL_TANK_CAPACITY, listener);
        chemicalOutputTank4 = BasicChemicalTank.output(CHEMICAL_TANK_CAPACITY, listener);
        ChemicalTankHelper builder = ChemicalTankHelper.forSideWithConfig(this);
        builder.addTank(chemicalInputTank1); builder.addTank(chemicalInputTank2);
        builder.addTank(chemicalInputTank3); builder.addTank(chemicalInputTank4);
        builder.addTank(chemicalOutputTank1); builder.addTank(chemicalOutputTank2);
        builder.addTank(chemicalOutputTank3); builder.addTank(chemicalOutputTank4);
        return builder.build();
    }

    private static IChemicalTank createChemicalInputTank(IContentsListener listener) {
        return BasicChemicalTank.createModern(CHEMICAL_TANK_CAPACITY,
              (stack, automationType) -> automationType != AutomationType.EXTERNAL,
              (stack, automationType) -> true,
              stack -> true,
              ChemicalAttributeValidator.ALWAYS_ALLOW,
              listener);
    }

    @NotNull
    @Override
    protected IFluidTankHolder getInitialFluidTanks(IContentsListener listener) {
        fluidInputTank1 = VariableCapacityFluidTank.input(() -> FLUID_TANK_CAPACITY, stack -> true, listener);
        fluidInputTank2 = VariableCapacityFluidTank.input(() -> FLUID_TANK_CAPACITY, stack -> true, listener);
        fluidInputTank3 = VariableCapacityFluidTank.input(() -> FLUID_TANK_CAPACITY, stack -> true, listener);
        fluidInputTank4 = VariableCapacityFluidTank.input(() -> FLUID_TANK_CAPACITY, stack -> true, listener);
        fluidOutputTank1 = VariableCapacityFluidTank.output(() -> FLUID_TANK_CAPACITY, stack -> true, listener);
        fluidOutputTank2 = VariableCapacityFluidTank.output(() -> FLUID_TANK_CAPACITY, stack -> true, listener);
        fluidOutputTank3 = VariableCapacityFluidTank.output(() -> FLUID_TANK_CAPACITY, stack -> true, listener);
        fluidOutputTank4 = VariableCapacityFluidTank.output(() -> FLUID_TANK_CAPACITY, stack -> true, listener);
        FluidTankHelper builder = FluidTankHelper.forSideWithConfig(this);
        builder.addTank(fluidInputTank1); builder.addTank(fluidInputTank2);
        builder.addTank(fluidInputTank3); builder.addTank(fluidInputTank4);
        builder.addTank(fluidOutputTank1); builder.addTank(fluidOutputTank2);
        builder.addTank(fluidOutputTank3); builder.addTank(fluidOutputTank4);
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
        builder.addSlot(itemInput1 = InputInventorySlot.at(listener, 8, 14));
        builder.addSlot(itemInput2 = InputInventorySlot.at(listener, 26, 14));
        builder.addSlot(itemInput3 = InputInventorySlot.at(listener, 8, 32));
        builder.addSlot(itemInput4 = InputInventorySlot.at(listener, 26, 32));
        builder.addSlot(itemOutput1 = OutputInventorySlot.at(listener, 126, 14));
        builder.addSlot(itemOutput2 = OutputInventorySlot.at(listener, 144, 14));
        builder.addSlot(itemOutput3 = OutputInventorySlot.at(listener, 126, 32));
        builder.addSlot(itemOutput4 = OutputInventorySlot.at(listener, 144, 32));
        builder.addSlot(chemicalFill1 = ChemicalInventorySlot.fill(chemicalInputTank1, listener, 7, 114));
        builder.addSlot(chemicalFill2 = ChemicalInventorySlot.fill(chemicalInputTank2, listener, 25, 114));
        builder.addSlot(chemicalFill3 = ChemicalInventorySlot.fill(chemicalInputTank3, listener, 43, 114));
        builder.addSlot(chemicalFill4 = ChemicalInventorySlot.fill(chemicalInputTank4, listener, 61, 114));
        builder.addSlot(chemicalDrain1 = ChemicalInventorySlot.drain(chemicalOutputTank1, listener, 79, 114));
        builder.addSlot(chemicalDrain2 = ChemicalInventorySlot.drain(chemicalOutputTank2, listener, 97, 114));
        builder.addSlot(chemicalDrain3 = ChemicalInventorySlot.drain(chemicalOutputTank3, listener, 115, 114));
        builder.addSlot(chemicalDrain4 = ChemicalInventorySlot.drain(chemicalOutputTank4, listener, 133, 114));
        builder.addSlot(fluidFill1 = FluidInventorySlot.fill(fluidInputTank1, listener, 7, 190));
        builder.addSlot(fluidFill2 = FluidInventorySlot.fill(fluidInputTank2, listener, 25, 190));
        builder.addSlot(fluidFill3 = FluidInventorySlot.fill(fluidInputTank3, listener, 43, 190));
        builder.addSlot(fluidFill4 = FluidInventorySlot.fill(fluidInputTank4, listener, 61, 190));
        builder.addSlot(fluidDrain1 = FluidInventorySlot.drain(fluidOutputTank1, listener, 79, 190));
        builder.addSlot(fluidDrain2 = FluidInventorySlot.drain(fluidOutputTank2, listener, 97, 190));
        builder.addSlot(fluidDrain3 = FluidInventorySlot.drain(fluidOutputTank3, listener, 115, 190));
        builder.addSlot(fluidDrain4 = FluidInventorySlot.drain(fluidOutputTank4, listener, 133, 190));
        builder.addSlot(energySlot = EnergyInventorySlot.fillOrConvert(energyContainer, this::getLevel, listener, 155, 110));
        for (InputInventorySlot slot : itemInputs()) slot.setSlotType(ContainerSlotType.INPUT);
        for (OutputInventorySlot slot : itemOutputs()) slot.setSlotType(ContainerSlotType.OUTPUT);
        for (ChemicalInventorySlot slot : chemicalFillSlots()) slot.setSlotType(ContainerSlotType.INPUT);
        for (ChemicalInventorySlot slot : chemicalDrainSlots()) slot.setSlotType(ContainerSlotType.OUTPUT);
        for (FluidInventorySlot slot : fluidFillSlots()) slot.setSlotType(ContainerSlotType.INPUT);
        for (FluidInventorySlot slot : fluidDrainSlots()) slot.setSlotType(ContainerSlotType.OUTPUT);
        return builder.build();
    }

    @Override
    protected boolean onUpdateServer() {
        boolean sendUpdatePacket = super.onUpdateServer();
        if (ejectorComponent != null) ejectorComponent.tickServer();
        energySlot.fillContainerOrConvert();
        for (ChemicalInventorySlot slot : chemicalFillSlots()) slot.fillTank();
        for (ChemicalInventorySlot slot : chemicalDrainSlots()) slot.drainTank();
        for (FluidInventorySlot slot : fluidFillSlots()) slot.fillTank();
        for (FluidInventorySlot slot : fluidDrainSlots()) slot.drainTank(slot);
        long usedEnergy = 0L;
        if (level == null) { clientEnergyUsed = 0L; return sendUpdatePacket; }
        List<MeknucNewMachineRecipe> recipes = getCachedRecipes();
        if (currentRecipe != null && (!recipes.contains(currentRecipe) || !matches(currentRecipe))) resetProgress();
        if (currentRecipe == null) {
            for (MeknucNewMachineRecipe recipe : recipes) {
                if (matches(recipe)) {
                    currentRecipe = recipe;
                    ticksRequired = Math.max(1, MekanismUtils.getTicks(this, recipe.durationTicks()));
                    break;
                }
            }
        }
        if (currentRecipe == null) {
            setStatus(hasAnyInput() ? STATUS_NO_RECIPE : STATUS_IDLE);
            setActive(false); clientEnergyUsed = 0L; return sendUpdatePacket;
        }
        if (!canFunction()) { setStatus(STATUS_IDLE); setActive(false); clientEnergyUsed = 0L; return sendUpdatePacket; }
        setStatus(STATUS_RUNNING);
        setActive(true);
        int next = progress + 1;
        if (next >= ticksRequired) {
            // 完成前再次检查输出空间，输出缓存已满时不扣能量、不消耗输入、不产出
            if (!canProduce(currentRecipe)) {
                resetProgress();
                setStatus(STATUS_OUTPUT_FULL);
                setActive(false);
                clientEnergyUsed = 0L;
                return sendUpdatePacket;
            }
            long energy = currentRecipe.energy();
            long extracted = energy > 0L ? energyContainer.extract(energy, Action.EXECUTE, AutomationType.INTERNAL) : 0L;
            usedEnergy = extracted;
            if (energy > 0L && extracted < energy) {
                setStatus(STATUS_NO_ENERGY); setActive(false); clientEnergyUsed = extracted; return sendUpdatePacket;
            }
            consumeRecipeInputs(currentRecipe);
            produceRecipeOutputs(currentRecipe);
            setProgress(0); currentRecipe = null;
        } else setProgress(next);
        markForSave();
        clientEnergyUsed = usedEnergy;
        return sendUpdatePacket;
    }

    private List<MeknucNewMachineRecipe> getCachedRecipes() {
        if (level == null) return List.of();
        RecipeManager manager = level.getRecipeManager();
        List<RecipeHolder<MeknucNewMachineRecipe>> holders =
              List.copyOf(manager.getAllRecipesFor(MeknucNewMachineRecipes.RECIPE_TYPE.get()));
        if (manager != recipeManager || !holders.equals(cachedRecipeHolders)) {
            recipeManager = manager;
            cachedRecipeHolders = holders;
            cachedRecipes = holders.stream().map(RecipeHolder::value).toList();
        }
        return cachedRecipes;
    }

    private boolean matches(MeknucNewMachineRecipe recipe) {
        if (energyContainer.getEnergy() < recipe.energy()) return false;
        if (!canConsumeItems(recipe.itemInputs())) return false;
        if (!canConsumeChemicals(recipe.chemicalInputs())) return false;
        if (!canConsumeFluids(recipe.fluidInputs())) return false;
        return canProduce(recipe);
    }

    private boolean canConsumeItems(List<ItemStackIngredient> ingredients) {
        InputInventorySlot[] slots = itemInputs();
        int[] available = new int[slots.length];
        for (int i = 0; i < slots.length; i++) available[i] = slots[i].getStack().getCount();
        for (ItemStackIngredient ingredient : ingredients) {
            long need = neededItem(ingredient);
            if (need <= 0L) return false;
            for (int i = 0; i < slots.length && need > 0L; i++) {
                ItemStack stack = slots[i].getStack();
                if (available[i] > 0 && !stack.isEmpty() && ingredient.testType(stack)) {
                    int take = (int) Math.min(need, available[i]);
                    available[i] -= take; need -= take;
                }
            }
            if (need > 0L) return false;
        }
        return true;
    }

    private long neededItem(ItemStackIngredient ingredient) {
        for (InputInventorySlot slot : itemInputs()) {
            ItemStack stack = slot.getStack();
            if (!stack.isEmpty() && ingredient.testType(stack)) {
                long need = ingredient.getNeededAmount(stack);
                if (need > 0L) return need;
            }
        }
        for (ItemStack rep : ingredient.getRepresentations()) {
            long need = ingredient.getNeededAmount(rep);
            if (need > 0L) return need;
        }
        return -1L;
    }

    private boolean canConsumeChemicals(List<ChemicalStackIngredient> ingredients) {
        IChemicalTank[] tanks = chemicalInputTanksArray();
        long[] available = new long[tanks.length];
        for (int i = 0; i < tanks.length; i++) available[i] = tanks[i].getStored();
        for (ChemicalStackIngredient ingredient : ingredients) {
            long need = neededChemical(ingredient);
            if (need <= 0L) return false;
            for (int i = 0; i < tanks.length && need > 0L; i++) {
                ChemicalStack stack = tanks[i].getStack();
                if (available[i] > 0L && !stack.isEmpty() && ingredient.testType(stack)) {
                    long take = Math.min(need, available[i]);
                    available[i] -= take; need -= take;
                }
            }
            if (need > 0L) return false;
        }
        return true;
    }

    private long neededChemical(ChemicalStackIngredient ingredient) {
        for (IChemicalTank tank : chemicalInputTanksArray()) {
            ChemicalStack stack = tank.getStack();
            if (!stack.isEmpty() && ingredient.testType(stack)) {
                long need = ingredient.getNeededAmount(stack);
                if (need > 0L) return need;
            }
        }
        for (ChemicalStack rep : ingredient.getRepresentations()) {
            long need = ingredient.getNeededAmount(rep);
            if (need > 0L) return need;
        }
        return -1L;
    }

    private boolean canConsumeFluids(List<FluidStackIngredient> ingredients) {
        IExtendedFluidTank[] tanks = fluidInputTanksArray();
        long[] available = new long[tanks.length];
        for (int i = 0; i < tanks.length; i++) available[i] = tanks[i].getFluidAmount();
        for (FluidStackIngredient ingredient : ingredients) {
            long need = neededFluid(ingredient);
            if (need <= 0L) return false;
            for (int i = 0; i < tanks.length && need > 0L; i++) {
                FluidStack stack = tanks[i].getFluid();
                if (available[i] > 0L && !stack.isEmpty() && ingredient.testType(stack)) {
                    long take = Math.min(need, available[i]);
                    available[i] -= take; need -= take;
                }
            }
            if (need > 0L) return false;
        }
        return true;
    }

    private long neededFluid(FluidStackIngredient ingredient) {
        for (IExtendedFluidTank tank : fluidInputTanksArray()) {
            FluidStack stack = tank.getFluid();
            if (!stack.isEmpty() && ingredient.testType(stack)) {
                long need = ingredient.getNeededAmount(stack);
                if (need > 0L) return need;
            }
        }
        for (FluidStack rep : ingredient.getRepresentations()) {
            long need = ingredient.getNeededAmount(rep);
            if (need > 0L) return need;
        }
        return -1L;
    }

    private boolean canProduce(MeknucNewMachineRecipe recipe) {
        // 每个配方输出只对应一个固定输出槽/罐，不向隐藏的其他输出槽/罐溢出。
        // 这样只要对应输出缓存已满，机器就会停止，而不会继续消耗输入/能量。
        List<ItemStack> itemOut = recipe.itemOutputs();
        OutputInventorySlot[] itemSlots = itemOutputs();
        if (itemOut.size() > itemSlots.length) return false;
        for (int i = 0; i < itemOut.size(); i++) {
            ItemStack output = itemOut.get(i);
            if (output.isEmpty()) continue;
            ItemStack remainder = itemSlots[i].insertItem(output.copy(), Action.SIMULATE, AutomationType.INTERNAL);
            if (!remainder.isEmpty()) return false;
        }
        List<ChemicalStack> chemOut = recipe.chemicalOutputs();
        IChemicalTank[] chemTanks = chemicalOutputTanksArray();
        if (chemOut.size() > chemTanks.length) return false;
        for (int i = 0; i < chemOut.size(); i++) {
            ChemicalStack output = chemOut.get(i);
            if (output.isEmpty()) continue;
            ChemicalStack remainder = chemTanks[i].insert(output.copy(), Action.SIMULATE, AutomationType.INTERNAL);
            if (!remainder.isEmpty()) return false;
        }
        List<FluidStack> fluidOut = recipe.fluidOutputs();
        IExtendedFluidTank[] fluidTanks = fluidOutputTanksArray();
        if (fluidOut.size() > fluidTanks.length) return false;
        for (int i = 0; i < fluidOut.size(); i++) {
            FluidStack output = fluidOut.get(i);
            if (output.isEmpty()) continue;
            FluidStack remainder = fluidTanks[i].insert(output.copy(), Action.SIMULATE, AutomationType.INTERNAL);
            if (!remainder.isEmpty()) return false;
        }
        return true;
    }

    private void consumeRecipeInputs(MeknucNewMachineRecipe recipe) {
        for (ItemStackIngredient ingredient : recipe.itemInputs()) {
            long need = neededItem(ingredient);
            if (need <= 0L) continue;
            for (InputInventorySlot slot : itemInputs()) {
                if (need <= 0L) break;
                ItemStack stack = slot.getStack();
                if (!stack.isEmpty() && ingredient.testType(stack)) {
                    int take = (int) Math.min(need, stack.getCount());
                    slot.shrinkStack(take, Action.EXECUTE); need -= take;
                }
            }
        }
        for (ChemicalStackIngredient ingredient : recipe.chemicalInputs()) {
            long need = neededChemical(ingredient);
            if (need <= 0L) continue;
            for (IChemicalTank tank : chemicalInputTanksArray()) {
                if (need <= 0L) break;
                ChemicalStack stack = tank.getStack();
                if (!stack.isEmpty() && ingredient.testType(stack)) {
                    long take = Math.min(need, tank.getStored());
                    tank.extract(take, Action.EXECUTE, AutomationType.INTERNAL); need -= take;
                }
            }
        }
        for (FluidStackIngredient ingredient : recipe.fluidInputs()) {
            long need = neededFluid(ingredient);
            if (need <= 0L) continue;
            for (IExtendedFluidTank tank : fluidInputTanksArray()) {
                if (need <= 0L) break;
                FluidStack stack = tank.getFluid();
                if (!stack.isEmpty() && ingredient.testType(stack)) {
                    int take = (int) Math.min(need, tank.getFluidAmount());
                    tank.extract(take, Action.EXECUTE, AutomationType.INTERNAL); need -= take;
                }
            }
        }
    }

    private void produceRecipeOutputs(MeknucNewMachineRecipe recipe) {
        List<ItemStack> itemOut = recipe.itemOutputs();
        OutputInventorySlot[] itemSlots = itemOutputs();
        for (int i = 0; i < itemOut.size() && i < itemSlots.length; i++) {
            ItemStack output = itemOut.get(i);
            if (!output.isEmpty()) itemSlots[i].insertItem(output.copy(), Action.EXECUTE, AutomationType.INTERNAL);
        }
        List<ChemicalStack> chemOut = recipe.chemicalOutputs();
        IChemicalTank[] chemTanks = chemicalOutputTanksArray();
        for (int i = 0; i < chemOut.size() && i < chemTanks.length; i++) {
            ChemicalStack output = chemOut.get(i);
            if (!output.isEmpty()) chemTanks[i].insert(output.copy(), Action.EXECUTE, AutomationType.INTERNAL);
        }
        List<FluidStack> fluidOut = recipe.fluidOutputs();
        IExtendedFluidTank[] fluidTanks = fluidOutputTanksArray();
        for (int i = 0; i < fluidOut.size() && i < fluidTanks.length; i++) {
            FluidStack output = fluidOut.get(i);
            if (!output.isEmpty()) fluidTanks[i].insert(output.copy(), Action.EXECUTE, AutomationType.INTERNAL);
        }
    }

    private boolean hasAnyInput() {
        for (InputInventorySlot slot : itemInputs()) if (!slot.isEmpty()) return true;
        for (IChemicalTank tank : chemicalInputTanksArray()) if (!tank.isEmpty()) return true;
        for (IExtendedFluidTank tank : fluidInputTanksArray()) if (!tank.isEmpty()) return true;
        return false;
    }

    private InputInventorySlot[] itemInputs() { return new InputInventorySlot[]{itemInput1, itemInput2, itemInput3, itemInput4}; }
    private OutputInventorySlot[] itemOutputs() { return new OutputInventorySlot[]{itemOutput1, itemOutput2, itemOutput3, itemOutput4}; }
    private ChemicalInventorySlot[] chemicalFillSlots() { return new ChemicalInventorySlot[]{chemicalFill1, chemicalFill2, chemicalFill3, chemicalFill4}; }
    private ChemicalInventorySlot[] chemicalDrainSlots() { return new ChemicalInventorySlot[]{chemicalDrain1, chemicalDrain2, chemicalDrain3, chemicalDrain4}; }
    private FluidInventorySlot[] fluidFillSlots() { return new FluidInventorySlot[]{fluidFill1, fluidFill2, fluidFill3, fluidFill4}; }
    private FluidInventorySlot[] fluidDrainSlots() { return new FluidInventorySlot[]{fluidDrain1, fluidDrain2, fluidDrain3, fluidDrain4}; }
    private IChemicalTank[] chemicalInputTanksArray() { return new IChemicalTank[]{chemicalInputTank1, chemicalInputTank2, chemicalInputTank3, chemicalInputTank4}; }
    private IChemicalTank[] chemicalOutputTanksArray() { return new IChemicalTank[]{chemicalOutputTank1, chemicalOutputTank2, chemicalOutputTank3, chemicalOutputTank4}; }
    private IExtendedFluidTank[] fluidInputTanksArray() { return new IExtendedFluidTank[]{fluidInputTank1, fluidInputTank2, fluidInputTank3, fluidInputTank4}; }
    private IExtendedFluidTank[] fluidOutputTanksArray() { return new IExtendedFluidTank[]{fluidOutputTank1, fluidOutputTank2, fluidOutputTank3, fluidOutputTank4}; }

    private void resetProgress() {
        if (progress != 0 || currentRecipe != null) { setProgress(0); currentRecipe = null; markForSave(); }
    }

    @Override
    public @NotNull List<Component> getInfo(@NotNull Upgrade upgrade) { return UpgradeUtils.getMultScaledInfo(this, upgrade); }

    @Override
    public void recalculateUpgrades(Upgrade upgrade) {
        super.recalculateUpgrades(upgrade);
        if (upgrade == Upgrade.SPEED) {
            int baseTicks = currentRecipe != null ? currentRecipe.durationTicks() : BASE_PROCESSING_TICKS;
            ticksRequired = Math.max(1, MekanismUtils.getTicks(this, baseTicks));
        }
    }

    @Override
    public void saveAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.saveAdditional(tag, provider);
        tag.putInt("new_machine_progress", progress);
        tag.putInt("new_machine_ticks_required", ticksRequired);
    }

    @Override
    public void loadAdditional(@NotNull CompoundTag tag, @NotNull HolderLookup.Provider provider) {
        super.loadAdditional(tag, provider);
        progress = Math.max(0, tag.getInt("new_machine_progress"));
        int savedTicks = tag.getInt("new_machine_ticks_required");
        if (savedTicks > 0) ticksRequired = savedTicks;
    }

    public MachineEnergyContainer<TileEntityNewMachine> getEnergyContainer() { return energyContainer; }
    public int getProgressPercent() { return ticksRequired <= 0 ? 0 : Math.min(100, progress * 100 / ticksRequired); }
    public int getStatus() { return status; }
    public long getEnergyUsed() { return clientEnergyUsed; }

    private void setProgress(int progress) { this.progress = Math.max(0, progress); }
    private void setStatus(int status) { this.status = status; }
    private void setTicksRequired(int ticks) { ticksRequired = Math.max(1, ticks); }

    @Override
    public void addContainerTrackers(MekanismContainer container) {
        super.addContainerTrackers(container);
        container.track(SyncableInt.create(() -> progress, this::setProgress));
        container.track(SyncableInt.create(() -> ticksRequired, this::setTicksRequired));
        container.track(SyncableInt.create(this::getStatus, this::setStatus));
        container.track(SyncableLong.create(this::getEnergyUsed, value -> clientEnergyUsed = value));
    }
}
