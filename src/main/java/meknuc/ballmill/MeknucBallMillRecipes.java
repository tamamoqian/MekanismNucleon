package meknuc.ballmill;

import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import meknuc.Meknuc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MeknucBallMillRecipes {

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
          DeferredRegister.create(Registries.RECIPE_TYPE, Meknuc.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
          DeferredRegister.create(Registries.RECIPE_SERIALIZER, Meknuc.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MeknucBallMillRecipe>> RECIPE_TYPE =
          RECIPE_TYPES.register("ball_mill", () -> new RecipeType<>() {
              @Override
              public String toString() {
                  return Meknuc.MOD_ID + ":ball_mill";
              }
          });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MeknucBallMillRecipe>> RECIPE_SERIALIZER =
          RECIPE_SERIALIZERS.register("ball_mill",
                () -> new MekanismRecipeSerializer<>(MeknucBallMillRecipe.CODEC, MeknucBallMillRecipe.STREAM_CODEC));

    private MeknucBallMillRecipes() {
    }
}
