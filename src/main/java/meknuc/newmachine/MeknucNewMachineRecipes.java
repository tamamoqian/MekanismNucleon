package meknuc.newmachine;

import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import meknuc.Meknuc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MeknucNewMachineRecipes {
    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Meknuc.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Meknuc.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MeknucNewMachineRecipe>> RECIPE_TYPE =
          RECIPE_TYPES.register("new_machine", () -> new RecipeType<>() {
              @Override
              public String toString() {
                  return Meknuc.MOD_ID + ":new_machine";
              }
          });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MeknucNewMachineRecipe>> RECIPE_SERIALIZER =
          RECIPE_SERIALIZERS.register("new_machine", () -> new MekanismRecipeSerializer<>(MeknucNewMachineRecipe.CODEC,
                MeknucNewMachineRecipe.STREAM_CODEC));

    private MeknucNewMachineRecipes() {
    }
}
