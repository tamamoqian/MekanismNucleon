package meknuc.fuelassembly;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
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
                ItemStackIngredient.CODEC.optionalFieldOf("material2").forGetter(recipe -> Optional.ofNullable(recipe.material2)),
                ItemStackIngredient.CODEC.optionalFieldOf("material3").forGetter(recipe -> Optional.ofNullable(recipe.material3)),
                OUTPUT_CODEC.fieldOf("output").forGetter(recipe -> recipe.output)
          ).apply(instance, MeknucFuelRodAssemblyRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucFuelRodAssemblyRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.emptyFuel);
              ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.material);
              writeOptionalIngredient(buffer, recipe.material2);
              writeOptionalIngredient(buffer, recipe.material3);
              ItemStack.STREAM_CODEC.encode(buffer, recipe.output);
          },
          buffer -> new MeknucFuelRodAssemblyRecipe(
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                readOptionalIngredient(buffer),
                readOptionalIngredient(buffer),
                ItemStack.STREAM_CODEC.decode(buffer)));

    private final ItemStackIngredient emptyFuel;
    private final ItemStackIngredient material;
    private final ItemStackIngredient material2;
    private final ItemStackIngredient material3;
    private final ItemStack output;

    public MeknucFuelRodAssemblyRecipe(ItemStackIngredient emptyFuel, ItemStackIngredient material, ItemStack output) {
        this(emptyFuel, material, Optional.empty(), Optional.empty(), output);
    }

    public MeknucFuelRodAssemblyRecipe(ItemStackIngredient emptyFuel, ItemStackIngredient material,
          Optional<ItemStackIngredient> material2, Optional<ItemStackIngredient> material3, ItemStack output) {
        this.emptyFuel = emptyFuel;
        this.material = material;
        this.material2 = material2.orElse(null);
        this.material3 = material3.orElse(null);
        this.output = output.copy();
        if (output.isEmpty()) {
            throw new IllegalArgumentException("Fuel rod assembly output cannot be empty");
        }
    }

    private static void writeOptionalIngredient(RegistryFriendlyByteBuf buffer, ItemStackIngredient ingredient) {
        buffer.writeBoolean(ingredient != null);
        if (ingredient != null) {
            ItemStackIngredient.STREAM_CODEC.encode(buffer, ingredient);
        }
    }

    private static Optional<ItemStackIngredient> readOptionalIngredient(RegistryFriendlyByteBuf buffer) {
        return buffer.readBoolean()
              ? Optional.of(ItemStackIngredient.STREAM_CODEC.decode(buffer))
              : Optional.empty();
    }

    public ItemStackIngredient emptyFuel() {
        return emptyFuel;
    }

    public ItemStackIngredient material() {
        return material;
    }

    /** 可选第二材料；与 material 一起从材料槽读取。 */
    public Optional<ItemStackIngredient> material2() {
        return Optional.ofNullable(material2);
    }

    /** 可选第三材料；与 material 一起从材料槽读取。 */
    public Optional<ItemStackIngredient> material3() {
        return Optional.ofNullable(material3);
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
        if (emptyFuel.hasNoMatchingInstances() || material.hasNoMatchingInstances()) return true;
        if (material2 != null && material2.hasNoMatchingInstances()) return true;
        return material3 != null && material3.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        emptyFuel.logMissingTags();
        material.logMissingTags();
        if (material2 != null) material2.logMissingTags();
        if (material3 != null) material3.logMissingTags();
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
