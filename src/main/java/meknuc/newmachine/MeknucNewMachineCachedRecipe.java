package meknuc.newmachine;

import java.util.List;
import java.util.function.BooleanSupplier;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import mekanism.api.fluid.IExtendedFluidTank;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.outputs.IOutputHandler;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

public class MeknucNewMachineCachedRecipe extends CachedRecipe<MeknucNewMachineRecipe> {

    private final IInventorySlot[] itemInputs;
    private final IChemicalTank[] chemicalInputs;
    private final IExtendedFluidTank[] fluidInputs;
    private final List<IOutputHandler<ItemStack>> itemOutputs;
    private final List<IOutputHandler<ChemicalStack>> chemicalOutputs;
    private final List<IOutputHandler<FluidStack>> fluidOutputs;

    public MeknucNewMachineCachedRecipe(MeknucNewMachineRecipe recipe, BooleanSupplier recheckAllErrors,
          IInventorySlot[] itemInputs, IChemicalTank[] chemicalInputs, IExtendedFluidTank[] fluidInputs,
          List<IOutputHandler<ItemStack>> itemOutputs, List<IOutputHandler<ChemicalStack>> chemicalOutputs,
          List<IOutputHandler<FluidStack>> fluidOutputs) {
        super(recipe, recheckAllErrors);
        this.itemInputs = itemInputs;
        this.chemicalInputs = chemicalInputs;
        this.fluidInputs = fluidInputs;
        this.itemOutputs = itemOutputs;
        this.chemicalOutputs = chemicalOutputs;
        this.fluidOutputs = fluidOutputs;
    }

    @Override
    protected void calculateOperationsThisTick(CachedRecipe.OperationTracker tracker) {
        super.calculateOperationsThisTick(tracker);
        if (!tracker.shouldContinueChecking()) {
            return;
        }
        int operations = maxItemOperations(recipe.itemInputs(), itemInputs);
        operations = Math.min(operations, maxChemicalOperations(recipe.chemicalInputs(), chemicalInputs));
        operations = Math.min(operations, maxFluidOperations(recipe.fluidInputs(), fluidInputs));
        if (operations <= 0) {
            tracker.resetProgress(CachedRecipe.OperationTracker.RecipeError.NOT_ENOUGH_INPUT);
            return;
        }
        tracker.updateOperations(operations);
        if (!tracker.shouldContinueChecking()) {
            return;
        }
        if (!checkItemOutputs(tracker, recipe.itemOutputs())) {
            return;
        }
        if (!checkChemicalOutputs(tracker, recipe.chemicalOutputs())) {
            return;
        }
        checkFluidOutputs(tracker, recipe.fluidOutputs());
    }

    private boolean checkItemOutputs(CachedRecipe.OperationTracker tracker, List<ItemStack> recipeOutputs) {
        if (recipeOutputs.size() > itemOutputs.size()) {
            tracker.mismatchedRecipe();
            return false;
        }
        for (int i = 0; i < recipeOutputs.size(); i++) {
            ItemStack output = recipeOutputs.get(i);
            if (output.isEmpty()) {
                continue;
            }
            itemOutputs.get(i).calculateOperationsCanSupport(tracker, output);
            if (!tracker.shouldContinueChecking()) {
                return false;
            }
        }
        return true;
    }

    private boolean checkChemicalOutputs(CachedRecipe.OperationTracker tracker, List<ChemicalStack> recipeOutputs) {
        if (recipeOutputs.size() > chemicalOutputs.size()) {
            tracker.mismatchedRecipe();
            return false;
        }
        for (int i = 0; i < recipeOutputs.size(); i++) {
            ChemicalStack output = recipeOutputs.get(i);
            if (output.isEmpty()) {
                continue;
            }
            chemicalOutputs.get(i).calculateOperationsCanSupport(tracker, output);
            if (!tracker.shouldContinueChecking()) {
                return false;
            }
        }
        return true;
    }

    private boolean checkFluidOutputs(CachedRecipe.OperationTracker tracker, List<FluidStack> recipeOutputs) {
        if (recipeOutputs.size() > fluidOutputs.size()) {
            tracker.mismatchedRecipe();
            return false;
        }
        for (int i = 0; i < recipeOutputs.size(); i++) {
            FluidStack output = recipeOutputs.get(i);
            if (output.isEmpty()) {
                continue;
            }
            fluidOutputs.get(i).calculateOperationsCanSupport(tracker, output);
            if (!tracker.shouldContinueChecking()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean isInputValid() {
        return canConsume(recipe, itemInputs, chemicalInputs, fluidInputs);
    }

    @Override
    protected void finishProcessing(int operations) {
        consumeItems(recipe.itemInputs(), itemInputs, operations);
        consumeChemicals(recipe.chemicalInputs(), chemicalInputs, operations);
        consumeFluids(recipe.fluidInputs(), fluidInputs, operations);
        List<ItemStack> itemOut = recipe.itemOutputs();
        for (int i = 0; i < itemOut.size() && i < itemOutputs.size(); i++) {
            if (!itemOut.get(i).isEmpty()) {
                itemOutputs.get(i).handleOutput(itemOut.get(i), operations);
            }
        }
        List<ChemicalStack> chemicalOut = recipe.chemicalOutputs();
        for (int i = 0; i < chemicalOut.size() && i < chemicalOutputs.size(); i++) {
            if (!chemicalOut.get(i).isEmpty()) {
                chemicalOutputs.get(i).handleOutput(chemicalOut.get(i), operations);
            }
        }
        List<FluidStack> fluidOut = recipe.fluidOutputs();
        for (int i = 0; i < fluidOut.size() && i < fluidOutputs.size(); i++) {
            if (!fluidOut.get(i).isEmpty()) {
                fluidOutputs.get(i).handleOutput(fluidOut.get(i), operations);
            }
        }
    }

    public static boolean canConsume(MeknucNewMachineRecipe recipe, IInventorySlot[] itemInputs,
          IChemicalTank[] chemicalInputs, IExtendedFluidTank[] fluidInputs) {
        return maxItemOperations(recipe.itemInputs(), itemInputs) > 0
              && maxChemicalOperations(recipe.chemicalInputs(), chemicalInputs) > 0
              && maxFluidOperations(recipe.fluidInputs(), fluidInputs) > 0;
    }

    private static int maxItemOperations(List<ItemStackIngredient> ingredients, IInventorySlot[] slots) {
        if (ingredients.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        int[] available = new int[slots.length];
        for (int i = 0; i < slots.length; i++) {
            available[i] = slots[i].getStack().getCount();
        }
        int operations = Integer.MAX_VALUE;
        for (ItemStackIngredient ingredient : ingredients) {
            long needed = neededItem(ingredient, slots);
            if (needed <= 0L) {
                return 0;
            }
            long total = 0L;
            for (int i = 0; i < slots.length; i++) {
                ItemStack stack = slots[i].getStack();
                if (available[i] > 0 && !stack.isEmpty() && ingredient.testType(stack)) {
                    total += available[i];
                }
            }
            int ingredientOperations = (int) Math.min(Integer.MAX_VALUE, total / needed);
            if (ingredientOperations <= 0) {
                return 0;
            }
            long remaining = needed * (long) ingredientOperations;
            for (int i = 0; i < slots.length && remaining > 0L; i++) {
                int take = (int) Math.min(remaining, available[i]);
                available[i] -= take;
                remaining -= take;
            }
            operations = Math.min(operations, ingredientOperations);
        }
        return operations;
    }

    private static long neededItem(ItemStackIngredient ingredient, IInventorySlot[] slots) {
        for (IInventorySlot slot : slots) {
            ItemStack stack = slot.getStack();
            if (!stack.isEmpty() && ingredient.testType(stack)) {
                long needed = ingredient.getNeededAmount(stack);
                if (needed > 0L) {
                    return needed;
                }
            }
        }
        for (ItemStack representation : ingredient.getRepresentations()) {
            long needed = ingredient.getNeededAmount(representation);
            if (needed > 0L) {
                return needed;
            }
        }
        return -1L;
    }

    private static int maxChemicalOperations(List<ChemicalStackIngredient> ingredients, IChemicalTank[] tanks) {
        if (ingredients.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        long[] available = new long[tanks.length];
        for (int i = 0; i < tanks.length; i++) {
            available[i] = tanks[i].getStored();
        }
        int operations = Integer.MAX_VALUE;
        for (ChemicalStackIngredient ingredient : ingredients) {
            long needed = neededChemical(ingredient, tanks);
            if (needed <= 0L) {
                return 0;
            }
            long total = 0L;
            for (int i = 0; i < tanks.length; i++) {
                ChemicalStack stack = tanks[i].getStack();
                if (available[i] > 0L && !stack.isEmpty() && ingredient.testType(stack)) {
                    total += available[i];
                }
            }
            int ingredientOperations = (int) Math.min(Integer.MAX_VALUE, total / needed);
            if (ingredientOperations <= 0) {
                return 0;
            }
            long remaining = needed * (long) ingredientOperations;
            for (int i = 0; i < tanks.length && remaining > 0L; i++) {
                long take = Math.min(remaining, available[i]);
                available[i] -= take;
                remaining -= take;
            }
            operations = Math.min(operations, ingredientOperations);
        }
        return operations;
    }

    private static long neededChemical(ChemicalStackIngredient ingredient, IChemicalTank[] tanks) {
        for (IChemicalTank tank : tanks) {
            ChemicalStack stack = tank.getStack();
            if (!stack.isEmpty() && ingredient.testType(stack)) {
                long needed = ingredient.getNeededAmount(stack);
                if (needed > 0L) {
                    return needed;
                }
            }
        }
        for (ChemicalStack representation : ingredient.getRepresentations()) {
            long needed = ingredient.getNeededAmount(representation);
            if (needed > 0L) {
                return needed;
            }
        }
        return -1L;
    }

    private static int maxFluidOperations(List<FluidStackIngredient> ingredients, IExtendedFluidTank[] tanks) {
        if (ingredients.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        long[] available = new long[tanks.length];
        for (int i = 0; i < tanks.length; i++) {
            available[i] = tanks[i].getFluidAmount();
        }
        int operations = Integer.MAX_VALUE;
        for (FluidStackIngredient ingredient : ingredients) {
            long needed = neededFluid(ingredient, tanks);
            if (needed <= 0L) {
                return 0;
            }
            long total = 0L;
            for (int i = 0; i < tanks.length; i++) {
                FluidStack stack = tanks[i].getFluid();
                if (available[i] > 0L && !stack.isEmpty() && ingredient.testType(stack)) {
                    total += available[i];
                }
            }
            int ingredientOperations = (int) Math.min(Integer.MAX_VALUE, total / needed);
            if (ingredientOperations <= 0) {
                return 0;
            }
            long remaining = needed * (long) ingredientOperations;
            for (int i = 0; i < tanks.length && remaining > 0L; i++) {
                long take = Math.min(remaining, available[i]);
                available[i] -= take;
                remaining -= take;
            }
            operations = Math.min(operations, ingredientOperations);
        }
        return operations;
    }

    private static long neededFluid(FluidStackIngredient ingredient, IExtendedFluidTank[] tanks) {
        for (IExtendedFluidTank tank : tanks) {
            FluidStack stack = tank.getFluid();
            if (!stack.isEmpty() && ingredient.testType(stack)) {
                long needed = ingredient.getNeededAmount(stack);
                if (needed > 0L) {
                    return needed;
                }
            }
        }
        for (FluidStack representation : ingredient.getRepresentations()) {
            long needed = ingredient.getNeededAmount(representation);
            if (needed > 0L) {
                return needed;
            }
        }
        return -1L;
    }

    private static void consumeItems(List<ItemStackIngredient> ingredients, IInventorySlot[] slots, int operations) {
        for (ItemStackIngredient ingredient : ingredients) {
            long remaining = neededItem(ingredient, slots);
            if (remaining <= 0L) {
                continue;
            }
            remaining *= (long) operations;
            for (IInventorySlot slot : slots) {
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

    private static void consumeChemicals(List<ChemicalStackIngredient> ingredients, IChemicalTank[] tanks, int operations) {
        for (ChemicalStackIngredient ingredient : ingredients) {
            long remaining = neededChemical(ingredient, tanks);
            if (remaining <= 0L) {
                continue;
            }
            remaining *= (long) operations;
            for (IChemicalTank tank : tanks) {
                if (remaining <= 0L) {
                    break;
                }
                ChemicalStack stack = tank.getStack();
                if (!stack.isEmpty() && ingredient.testType(stack)) {
                    long take = Math.min(remaining, tank.getStored());
                    tank.extract(take, Action.EXECUTE, AutomationType.INTERNAL);
                    remaining -= take;
                }
            }
        }
    }

    private static void consumeFluids(List<FluidStackIngredient> ingredients, IExtendedFluidTank[] tanks, int operations) {
        for (FluidStackIngredient ingredient : ingredients) {
            long remaining = neededFluid(ingredient, tanks);
            if (remaining <= 0L) {
                continue;
            }
            remaining *= (long) operations;
            for (IExtendedFluidTank tank : tanks) {
                if (remaining <= 0L) {
                    break;
                }
                FluidStack stack = tank.getFluid();
                if (!stack.isEmpty() && ingredient.testType(stack)) {
                    int take = (int) Math.min(remaining, tank.getFluidAmount());
                    tank.extract(take, Action.EXECUTE, AutomationType.INTERNAL);
                    remaining -= take;
                }
            }
        }
    }
}
