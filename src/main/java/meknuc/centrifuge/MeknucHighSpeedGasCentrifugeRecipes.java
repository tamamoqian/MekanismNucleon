package meknuc.centrifuge;

import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import meknuc.Meknuc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MeknucHighSpeedGasCentrifugeRecipes {

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
          DeferredRegister.create(Registries.RECIPE_TYPE, Meknuc.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
          DeferredRegister.create(Registries.RECIPE_SERIALIZER, Meknuc.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MeknucHighSpeedGasCentrifugeRecipe>> RECIPE_TYPE =
          RECIPE_TYPES.register("high_speed_gas_centrifuge", () -> new RecipeType<>() {
              @Override
              public String toString() {
                  return Meknuc.MOD_ID + ":high_speed_gas_centrifuge";
              }
          });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MeknucHighSpeedGasCentrifugeRecipe>> RECIPE_SERIALIZER =
          RECIPE_SERIALIZERS.register("high_speed_gas_centrifuge",
                () -> new MekanismRecipeSerializer<>(MeknucHighSpeedGasCentrifugeRecipe.CODEC,
                      MeknucHighSpeedGasCentrifugeRecipe.STREAM_CODEC));

    private MeknucHighSpeedGasCentrifugeRecipes() {
    }
}
