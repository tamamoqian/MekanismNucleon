package meknuc.fuelassembly;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/** JSON recipe for one empty fuel unit plus one material producing one fuel rod. */
public final class MeknucFuelRodAssemblyRecipe extends MekanismRecipe<RecipeInput> {

    private static final Codec<ItemStack> OUTPUT_CODEC = ItemStack.CODEC.validate(stack -> stack.isEmpty()
          ? DataResult.error(() -> "Fuel rod assembly output cannot be empty")
          : DataResult.success(stack));

    public static final MapCodec<MeknucFuelRodAssemblyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
          instance.group(
                ItemStackIngredient.CODEC.fieldOf("empty_fuel").forGetter(recipe -> recipe.emptyFuel),
                ItemStackIngredient.CODEC.fieldOf("material").forGetter(recipe -> recipe.material),
                OUTPUT_CODEC.fieldOf("output").forGetter(recipe -> recipe.output)
          ).apply(instance, MeknucFuelRodAssemblyRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucFuelRodAssemblyRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.emptyFuel);
              ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.material);
              ItemStack.STREAM_CODEC.encode(buffer, recipe.output);
          },
          buffer -> new MeknucFuelRodAssemblyRecipe(
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                ItemStack.STREAM_CODEC.decode(buffer)));

    private final ItemStackIngredient emptyFuel;
    private final ItemStackIngredient material;
    private final ItemStack output;

    public MeknucFuelRodAssemblyRecipe(ItemStackIngredient emptyFuel, ItemStackIngredient material, ItemStack output) {
        this.emptyFuel = emptyFuel;
        this.material = material;
        this.output = output.copy();
        if (output.isEmpty()) {
            throw new IllegalArgumentException("Fuel rod assembly output cannot be empty");
        }
    }

    public ItemStackIngredient emptyFuel() {
        return emptyFuel;
    }

    public ItemStackIngredient material() {
        return material;
    }

    public ItemStack output() {
        return output.copy();
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull HolderLookup.Provider provider) {
        return output.copy();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public boolean isIncomplete() {
        return emptyFuel.hasNoMatchingInstances() || material.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        emptyFuel.logMissingTags();
        material.logMissingTags();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MeknucFuelRodAssemblyRecipes.RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MeknucFuelRodAssemblyRecipes.RECIPE_TYPE.get();
    }
}
