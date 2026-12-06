package meknuc.particle;

import java.util.List;
import mekanism.api.Action;
import mekanism.api.AutomationType;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.chemical.IChemicalTank;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

final class MeknucParticleAcceleratorProcessor {

    private final MeknucParticleAcceleratorMultiblockData data;

    MeknucParticleAcceleratorProcessor(MeknucParticleAcceleratorMultiblockData data) {
        this.data = data;
    }

    void tick(Level world) {
        List<RecipeHolder<MeknucParticleAcceleratorRecipe>> recipes = MeknucParticleAcceleratorRecipes.getRecipes(world);
        int mode = data.getMode();
        if (data.getProgressTicks() > 0) {
            RecipeHolder<MeknucParticleAcceleratorRecipe> holder = findActive(recipes, data.getActiveRecipeId(), mode);
            if (holder == null) {
                resetProgress();
                data.clearActiveRecipe();
                data.setStatus(MeknucParticleAcceleratorConstants.STATUS_IDLE);
                return;
            }
            MeknucParticleAcceleratorRecipe recipe = holder.value();
            data.setActiveRecipe(holder.id(), recipe);
            data.setRecipeDuration(scaledDuration(recipe));
            data.setActiveEnergyPerTick(scaledEnergyPerTick(recipe));
            if (!consumeEnergy(recipe)) {
                data.setStatus(MeknucParticleAcceleratorConstants.STATUS_NO_ENERGY);
                return;
            }
            data.setProgressTicks(data.getProgressTicks() + 1);
            if (data.getProgressTicks() >= data.getRecipeDuration()) {
                finishRecipe(recipe);
            } else {
                data.setStatus(MeknucParticleAcceleratorConstants.STATUS_RUNNING);
            }
            return;
        }

        RecipeHolder<MeknucParticleAcceleratorRecipe> holder = findStartableRecipe(recipes, mode);
        if (holder == null) {
            reportBlockedRecipe(recipes, mode);
            return;
        }

        MeknucParticleAcceleratorRecipe recipe = holder.value();
        data.setActiveRecipe(holder.id(), recipe);
        data.setRecipeDuration(scaledDuration(recipe));
        data.setActiveEnergyPerTick(scaledEnergyPerTick(recipe));

        if (recipe.hasItemInput()) {
            data.getTargetInputSlot().extractItem(recipe.inputCount(), Action.EXECUTE, AutomationType.INTERNAL);
        }
        for (ChemicalStack chemicalInput : recipe.chemicalInputs()) {
            IChemicalTank tank = data.tankFor(chemicalInput.getChemical());
            if (tank != null) {
                tank.extract(chemicalInput.getAmount(), Action.EXECUTE, AutomationType.INTERNAL);
            }
        }
        if (!consumeEnergy(recipe)) {
            data.setStatus(MeknucParticleAcceleratorConstants.STATUS_NO_ENERGY);
            return;
        }
        data.setProgressTicks(1);
        data.setStatus(MeknucParticleAcceleratorConstants.STATUS_RUNNING);
        if (data.getProgressTicks() >= data.getRecipeDuration()) {
            finishRecipe(recipe);
        }
        data.markChanged();
    }

    @Nullable
    private RecipeHolder<MeknucParticleAcceleratorRecipe> findActive(
          List<RecipeHolder<MeknucParticleAcceleratorRecipe>> recipes, @Nullable ResourceLocation id, int mode) {
        if (id == null) {
            return null;
        }
        for (RecipeHolder<MeknucParticleAcceleratorRecipe> holder : recipes) {
            if (holder.id().equals(id) && holder.value().mode() == mode) {
                return holder;
            }
        }
        return null;
    }

    @Nullable
    private RecipeHolder<MeknucParticleAcceleratorRecipe> findStartableRecipe(
          List<RecipeHolder<MeknucParticleAcceleratorRecipe>> recipes, int mode) {
        for (RecipeHolder<MeknucParticleAcceleratorRecipe> holder : recipes) {
            MeknucParticleAcceleratorRecipe recipe = holder.value();
            if (recipe.mode() == mode && recipe.hasItemInput() && isStartable(recipe)) {
                return holder;
            }
        }
        RecipeHolder<MeknucParticleAcceleratorRecipe> active = findActive(recipes, data.getActiveRecipeId(), mode);
        if (active != null && isStartable(active.value())) {
            return active;
        }
        for (RecipeHolder<MeknucParticleAcceleratorRecipe> holder : recipes) {
            if (holder.value().mode() == mode && isStartable(holder.value())) {
                return holder;
            }
        }
        return null;
    }

    private boolean isStartable(MeknucParticleAcceleratorRecipe recipe) {
        return hasTarget(recipe) && hasChemicals(recipe) && canStoreOutput(recipe)
              && data.energyContainer.getEnergy() >= scaledEnergyPerTick(recipe);
    }

    private void reportBlockedRecipe(List<RecipeHolder<MeknucParticleAcceleratorRecipe>> recipes, int mode) {
        data.setProgressTicks(0);
        data.setRecipeDuration(0);
        data.setActiveEnergyPerTick(0.0D);
        ItemStack input = data.getTargetInputSlot().getStack();

        RecipeHolder<MeknucParticleAcceleratorRecipe> candidate = null;
        if (!input.isEmpty()) {
            for (RecipeHolder<MeknucParticleAcceleratorRecipe> holder : recipes) {
                MeknucParticleAcceleratorRecipe recipe = holder.value();
                if (recipe.mode() == mode && recipe.hasItemInput()
                      && ItemStack.isSameItemSameComponents(input, recipe.input())) {
                    candidate = holder;
                    break;
                }
            }
        }
        if (candidate == null) {
            for (RecipeHolder<MeknucParticleAcceleratorRecipe> holder : recipes) {
                MeknucParticleAcceleratorRecipe recipe = holder.value();
                if (recipe.mode() == mode && !recipe.hasItemInput() && hasTarget(recipe)) {
                    candidate = holder;
                    break;
                }
            }
        }
        if (candidate == null) {
            data.clearActiveRecipe();
            data.setStatus(MeknucParticleAcceleratorConstants.STATUS_NO_RECIPE);
            return;
        }

        MeknucParticleAcceleratorRecipe recipe = candidate.value();
        data.setActiveRecipe(candidate.id(), recipe);
        data.setRecipeDuration(scaledDuration(recipe));
        data.setActiveEnergyPerTick(scaledEnergyPerTick(recipe));
        if (!hasTarget(recipe)) {
            data.setStatus(MeknucParticleAcceleratorConstants.STATUS_MISSING_ITEM);
        } else if (!hasChemicals(recipe)) {
            data.setStatus(MeknucParticleAcceleratorConstants.STATUS_MISSING_CHEMICAL);
        } else if (!canStoreOutput(recipe)) {
            data.setStatus(MeknucParticleAcceleratorConstants.STATUS_OUTPUT_FULL);
        } else if (data.energyContainer.getEnergy() < scaledEnergyPerTick(recipe)) {
            data.setStatus(MeknucParticleAcceleratorConstants.STATUS_NO_ENERGY);
        } else {
            data.setStatus(MeknucParticleAcceleratorConstants.STATUS_IDLE);
        }
    }

    private boolean hasTarget(MeknucParticleAcceleratorRecipe recipe) {
        if (!recipe.hasItemInput()) {
            return true;
        }
        ItemStack stack = data.getTargetInputSlot().getStack();
        return !stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, recipe.input())
              && stack.getCount() >= recipe.inputCount();
    }

    private boolean hasChemicals(MeknucParticleAcceleratorRecipe recipe) {
        for (ChemicalStack chemicalInput : recipe.chemicalInputs()) {
            IChemicalTank tank = data.tankFor(chemicalInput.getChemical());
            if (tank == null || tank.getStored() < chemicalInput.getAmount()) {
                return false;
            }
        }
        return true;
    }

    private boolean consumeEnergy(MeknucParticleAcceleratorRecipe recipe) {
        long energyPerTick = scaledEnergyPerTick(recipe);
        if (data.energyContainer.getEnergy() < energyPerTick) {
            return false;
        }
        return data.energyContainer.extract(energyPerTick, Action.EXECUTE, AutomationType.INTERNAL) >= energyPerTick;
    }

    private boolean canStoreOutput(MeknucParticleAcceleratorRecipe recipe) {
        if (recipe.hasChemicalOutput()) {
            IChemicalTank tank = data.tankFor(recipe.chemicalOutput().getChemical());
            return tank != null && tank.getStored() + recipe.chemicalOutput().getAmount() <= tank.getCapacity();
        }
        ItemStack result = recipe.output();
        ItemStack current = data.getTargetOutputSlot().getStack();
        if (current.isEmpty()) {
            return result.getCount() <= data.getTargetOutputSlot().getLimit(result);
        }
        return ItemStack.isSameItemSameComponents(current, result)
              && current.getCount() + result.getCount() <= data.getTargetOutputSlot().getLimit(result);
    }

    private void finishRecipe(MeknucParticleAcceleratorRecipe recipe) {
        if (recipe.hasChemicalOutput()) {
            IChemicalTank tank = data.tankFor(recipe.chemicalOutput().getChemical());
            if (tank != null) {
                tank.insert(recipe.chemicalOutput().copy(), Action.EXECUTE, AutomationType.INTERNAL);
            }
        } else {
            data.getTargetOutputSlot().insertItem(recipe.output().copy(), Action.EXECUTE, AutomationType.INTERNAL);
        }
        data.setProgressTicks(0);
        data.setStatus(MeknucParticleAcceleratorConstants.STATUS_RUNNING);
        data.markChanged();
    }

    void resetProgress() {
        data.setProgressTicks(0);
        data.setRecipeDuration(0);
        data.setActiveEnergyPerTick(0.0D);
    }

    private int scaledDuration(MeknucParticleAcceleratorRecipe recipe) {
        return data.scaledDuration(recipe);
    }

    private long scaledEnergyPerTick(MeknucParticleAcceleratorRecipe recipe) {
        return data.scaledEnergyPerTick(recipe);
    }
}
