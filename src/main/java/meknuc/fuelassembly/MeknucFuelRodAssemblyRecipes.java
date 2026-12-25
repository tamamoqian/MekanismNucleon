package meknuc.fuelassembly;

import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import meknuc.Meknuc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MeknucFuelRodAssemblyRecipes {

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
          DeferredRegister.create(Registries.RECIPE_TYPE, Meknuc.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
          DeferredRegister.create(Registries.RECIPE_SERIALIZER, Meknuc.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MeknucFuelRodAssemblyRecipe>> RECIPE_TYPE =
          RECIPE_TYPES.register("fuel_rod_assembly", () -> new RecipeType<>() {
              @Override
              public String toString() {
                  return Meknuc.MOD_ID + ":fuel_rod_assembly";
              }
          });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MeknucFuelRodAssemblyRecipe>> RECIPE_SERIALIZER =
          RECIPE_SERIALIZERS.register("fuel_rod_assembly",
                () -> new MekanismRecipeSerializer<>(MeknucFuelRodAssemblyRecipe.CODEC,
                      MeknucFuelRodAssemblyRecipe.STREAM_CODEC));

    private MeknucFuelRodAssemblyRecipes() {
    }
}
