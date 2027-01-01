package meknuc.ballmill;

import java.util.List;
import java.util.function.BooleanSupplier;
import mekanism.api.recipes.cache.CachedRecipe;
import mekanism.api.recipes.inputs.IInputHandler;
import mekanism.api.recipes.outputs.IOutputHandler;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

public class MeknucBallMillCachedRecipe extends CachedRecipe<MeknucBallMillRecipe> {

    private final IInputHandler<ItemStack> inputHandler;
    private final IOutputHandler<ItemStack> primaryOutputHandler;
    private final IOutputHandler<ItemStack> secondaryOutputHandler;
    @Nullable
    private ItemStack input;
    @Nullable
    private ItemStack primaryOutput;
    @Nullable
    private ItemStack secondaryOutput;

    public MeknucBallMillCachedRecipe(MeknucBallMillRecipe recipe, BooleanSupplier recheckAllErrors,
          IInputHandler<ItemStack> inputHandler, IOutputHandler<ItemStack> primaryOutputHandler,
          IOutputHandler<ItemStack> secondaryOutputHandler) {
        super(recipe, recheckAllErrors);
        this.inputHandler = inputHandler;
        this.primaryOutputHandler = primaryOutputHandler;
        this.secondaryOutputHandler = secondaryOutputHandler;
    }

    @Override
    protected void calculateOperationsThisTick(CachedRecipe.OperationTracker tracker) {
        super.calculateOperationsThisTick(tracker);
        if (!tracker.shouldContinueChecking()) {
            return;
        }
        ItemStack recipeInput = inputHandler.getRecipeInput(recipe.input());
        input = recipeInput;
        if (recipeInput.isEmpty()) {
            tracker.mismatchedRecipe();
            return;
        }
        inputHandler.calculateOperationsCanSupport(tracker, recipeInput);
        if (!tracker.shouldContinueChecking()) {
            return;
        }
        List<ItemStack> outputs = recipe.outputs();
        primaryOutput = outputs.get(0);
        secondaryOutput = outputs.size() > 1 ? outputs.get(1) : ItemStack.EMPTY;
        primaryOutputHandler.calculateOperationsCanSupport(tracker, primaryOutput);
        if (tracker.shouldContinueChecking() && !secondaryOutput.isEmpty()) {
            secondaryOutputHandler.calculateOperationsCanSupport(tracker, secondaryOutput);
        }
    }

    @Override
    public boolean isInputValid() {
        ItemStack stack = inputHandler.getInput();
        return !stack.isEmpty() && recipe.input().testType(stack);
    }

    @Override
    protected void finishProcessing(int operations) {
        if (input == null || primaryOutput == null || input.isEmpty() || primaryOutput.isEmpty()) {
            return;
        }
        inputHandler.use(input, operations);
        primaryOutputHandler.handleOutput(primaryOutput, operations);
        if (secondaryOutput != null && !secondaryOutput.isEmpty()) {
            secondaryOutputHandler.handleOutput(secondaryOutput, operations);
        }
    }
}
