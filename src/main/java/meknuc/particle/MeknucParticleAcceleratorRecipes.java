package meknuc.particle;

import java.util.List;
import mekanism.common.recipe.serializer.MekanismRecipeSerializer;
import meknuc.Meknuc;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class MeknucParticleAcceleratorRecipes {

    public static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, Meknuc.MOD_ID);
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Meknuc.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<MeknucParticleAcceleratorRecipe>> RECIPE_TYPE =
          RECIPE_TYPES.register("particle_accelerator", () -> new RecipeType<>() {
              @Override
              public String toString() {
                  return Meknuc.MOD_ID + ":particle_accelerator";
              }
          });

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<MeknucParticleAcceleratorRecipe>> RECIPE_SERIALIZER =
          RECIPE_SERIALIZERS.register("particle_accelerator",
                () -> new MekanismRecipeSerializer<>(MeknucParticleAcceleratorRecipe.CODEC,
                      MeknucParticleAcceleratorRecipe.STREAM_CODEC));

    public static final int MODE_ACCELERATION = 0;
    public static final int MODE_COLLECTION = 1;

    private MeknucParticleAcceleratorRecipes() {
    }

    public static List<RecipeHolder<MeknucParticleAcceleratorRecipe>> getRecipes(Level level) {
        return level.getRecipeManager().getAllRecipesFor(RECIPE_TYPE.get());
    }
}
