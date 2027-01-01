package meknuc.centrifuge;

import java.util.Arrays;
import java.util.List;
import java.util.function.BooleanSupplier;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import org.jetbrains.annotations.Nullable;

public class MeknucCentrifugeCachedRecipe extends CachedRecipe<MeknucHighSpeedGasCentrifugeRecipe> {

    private final IInputHandler<ChemicalStack> inputHandler;
    private final List<IOutputHandler<ChemicalStack>> outputHandlers;
    private final ChemicalStack[] outputs;
    private final boolean[] assigned;
    @Nullable
    private ChemicalStack input;

    public MeknucCentrifugeCachedRecipe(MeknucHighSpeedGasCentrifugeRecipe recipe, BooleanSupplier recheckAllErrors,
          IInputHandler<ChemicalStack> inputHandler, List<IOutputHandler<ChemicalStack>> outputHandlers) {
        super(recipe, recheckAllErrors);
        this.inputHandler = inputHandler;
        this.outputHandlers = outputHandlers;
        this.outputs = new ChemicalStack[outputHandlers.size()];
        this.assigned = new boolean[outputHandlers.size()];
    }

    @Override
    protected void calculateOperationsThisTick(CachedRecipe.OperationTracker tracker) {
        super.calculateOperationsThisTick(tracker);
        if (!tracker.shouldContinueChecking()) {
            return;
        }
        Arrays.fill(outputs, null);
        Arrays.fill(assigned, false);
        ChemicalStack recipeInput = inputHandler.getRecipeInput(recipe.getInput());
        input = recipeInput;
        if (recipeInput.isEmpty()) {
            tracker.mismatchedRecipe();
            return;
        }
        inputHandler.calculateOperationsCanSupport(tracker, recipeInput);
        if (!tracker.shouldContinueChecking()) {
            return;
        }
        List<ChemicalStack> recipeOutputs = recipe.outputs();
        List<Integer> slots = recipe.outputSlots();
        for (int i = 0; i < recipeOutputs.size(); i++) {
            int slot = i < slots.size() ? slots.get(i) : i;
            if (slot < 0 || slot >= outputHandlers.size() || assigned[slot]) {
                tracker.mismatchedRecipe();
                return;
            }
            assigned[slot] = true;
            outputs[slot] = recipeOutputs.get(i);
            outputHandlers.get(slot).calculateOperationsCanSupport(tracker, outputs[slot]);
            if (!tracker.shouldContinueChecking()) {
                return;
            }
        }
    }

    @Override
    public boolean isInputValid() {
        ChemicalStack stack = inputHandler.getInput();
        return !stack.isEmpty() && recipe.getInput().test(stack);
    }

    @Override
    protected void finishProcessing(int operations) {
        if (input == null || input.isEmpty()) {
            return;
        }
        inputHandler.use(input, operations);
        for (int i = 0; i < outputs.length; i++) {
            ChemicalStack output = outputs[i];
            if (output != null && !output.isEmpty()) {
                outputHandlers.get(i).handleOutput(output, operations);
            }
        }
    }
}
