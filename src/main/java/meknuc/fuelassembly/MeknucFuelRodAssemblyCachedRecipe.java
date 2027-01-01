package meknuc.fuelassembly;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import mekanism.api.Action;
import mekanism.api.inventory.IInventorySlot;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.api.recipes.outputs.IOutputHandler;
import meknuc.items.MeknucItemEmptyFuelUnit;
import meknuc.items.MeknucItemFuelRodBase;
import meknuc.items.MeknucItems;
import net.minecraft.world.item.ItemStack;

public class MeknucFuelRodAssemblyCachedRecipe extends CachedRecipe<MeknucFuelRodAssemblyRecipe> {

    private final IInventorySlot emptyFuelSlot;
    private final IInventorySlot fuelRodSlot;
    private final IInventorySlot[] materialSlots;
    private final IOutputHandler<ItemStack> outputHandler;

    public MeknucFuelRodAssemblyCachedRecipe(MeknucFuelRodAssemblyRecipe recipe, BooleanSupplier recheckAllErrors,
          IInventorySlot emptyFuelSlot, IInventorySlot fuelRodSlot, IInventorySlot[] materialSlots,
          IOutputHandler<ItemStack> outputHandler) {
        super(recipe, recheckAllErrors);
        this.emptyFuelSlot = emptyFuelSlot;
        this.fuelRodSlot = fuelRodSlot;
        this.materialSlots = materialSlots;
        this.outputHandler = outputHandler;
    }

    @Override
    protected void calculateOperationsThisTick(CachedRecipe.OperationTracker tracker) {
        super.calculateOperationsThisTick(tracker);
        if (!tracker.shouldContinueChecking()) {
            return;
        }
        int operations = maxOperations(recipe, emptyFuelSlot, fuelRodSlot, materialSlots);
        if (operations <= 0) {
            tracker.resetProgress(CachedRecipe.OperationTracker.RecipeError.NOT_ENOUGH_INPUT);
            return;
        }
        tracker.updateOperations(operations);
        if (tracker.shouldContinueChecking()) {
            outputHandler.calculateOperationsCanSupport(tracker, recipe.output());
        }
    }

    @Override
    public boolean isInputValid() {
        return canConsume(recipe, emptyFuelSlot, fuelRodSlot, materialSlots, 1);
    }

    @Override
    protected void finishProcessing(int operations) {
        consume(recipe, emptyFuelSlot, fuelRodSlot, materialSlots, operations);
        outputHandler.handleOutput(recipe.output(), operations);
    }

    public static boolean canConsume(MeknucFuelRodAssemblyRecipe recipe, IInventorySlot emptyFuelSlot,
          IInventorySlot fuelRodSlot, IInventorySlot[] materialSlots, int operations) {
        return maxOperations(recipe, emptyFuelSlot, fuelRodSlot, materialSlots) >= operations;
    }

    public static int maxOperations(MeknucFuelRodAssemblyRecipe recipe, IInventorySlot emptyFuelSlot,
          IInventorySlot fuelRodSlot, IInventorySlot[] materialSlots) {
        int operations;
        if (usesEmptyFuelSlot(recipe)) {
            operations = maxOperationsFor(List.of(recipe.emptyFuel()), new IInventorySlot[]{emptyFuelSlot});
            operations = Math.min(operations, maxOperationsFor(recipe.materials(), materialSlots));
        } else if (isFuelRodIngredient(recipe.emptyFuel())) {
            operations = maxOperationsFor(List.of(recipe.emptyFuel()), new IInventorySlot[]{emptyFuelSlot, fuelRodSlot});
            operations = Math.min(operations, maxOperationsFor(recipe.materials(), materialSlots));
        } else {
            List<ItemStackIngredient> all = new ArrayList<>();
            all.add(recipe.emptyFuel());
            all.addAll(recipe.materials());
            operations = maxOperationsFor(all, materialSlots);
        }
        return Math.max(0, operations);
    }

    public static void consume(MeknucFuelRodAssemblyRecipe recipe, IInventorySlot emptyFuelSlot,
          IInventorySlot fuelRodSlot, IInventorySlot[] materialSlots, int operations) {
        if (usesEmptyFuelSlot(recipe)) {
            consumeIngredients(List.of(recipe.emptyFuel()), operations, new IInventorySlot[]{emptyFuelSlot});
            consumeIngredients(recipe.materials(), operations, materialSlots);
        } else if (isFuelRodIngredient(recipe.emptyFuel())) {
            consumeIngredients(List.of(recipe.emptyFuel()), operations, new IInventorySlot[]{emptyFuelSlot, fuelRodSlot});
            consumeIngredients(recipe.materials(), operations, materialSlots);
        } else {
            List<ItemStackIngredient> all = new ArrayList<>();
            all.add(recipe.emptyFuel());
            all.addAll(recipe.materials());
            consumeIngredients(all, operations, materialSlots);
        }
    }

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

    private static boolean isFuelRodIngredient(ItemStackIngredient ingredient) {
        for (ItemStack representation : ingredient.getRepresentations()) {
            if (representation.getItem() instanceof MeknucItemFuelRodBase) {
                return true;
            }
        }
        return false;
    }

    private static long requiredAmount(ItemStackIngredient ingredient, IInventorySlot[] slots) {
        for (IInventorySlot slot : slots) {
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

    private static int maxOperationsFor(List<ItemStackIngredient> ingredients, IInventorySlot[] slots) {
        if (ingredients.isEmpty()) {
            return Integer.MAX_VALUE;
        }
        int[] available = new int[slots.length];
        for (int i = 0; i < slots.length; i++) {
            available[i] = slots[i].getStack().getCount();
        }
        int operations = Integer.MAX_VALUE;
        for (ItemStackIngredient ingredient : ingredients) {
            long needed = requiredAmount(ingredient, slots);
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

    private static void consumeIngredients(List<ItemStackIngredient> ingredients, int operations, IInventorySlot[] slots) {
        for (ItemStackIngredient ingredient : ingredients) {
            long remaining = requiredAmount(ingredient, slots);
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
}
