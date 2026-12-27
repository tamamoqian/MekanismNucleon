package meknuc.fuelassembly;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

public final class MeknucFuelRodAssemblyRecipe extends MekanismRecipe<RecipeInput> {

    private static final Codec<ItemStack> OUTPUT_CODEC = ItemStack.CODEC.validate(stack -> stack.isEmpty()
          ? DataResult.error(() -> "Fuel rod assembly output cannot be empty")
          : DataResult.success(stack));

    private static final Codec<List<ItemStackIngredient>> MATERIALS_CODEC = ItemStackIngredient.CODEC.listOf()
          .validate(materials -> materials.size() > 3
                ? DataResult.error(() -> "Fuel rod assembly accepts at most three materials")
                : DataResult.success(materials));

    public static final MapCodec<MeknucFuelRodAssemblyRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
          instance.group(
                ItemStackIngredient.CODEC.fieldOf("empty_fuel").forGetter(recipe -> recipe.emptyFuel),
                MATERIALS_CODEC.fieldOf("materials").forGetter(recipe -> recipe.materials),
                OUTPUT_CODEC.fieldOf("output").forGetter(recipe -> recipe.output)
          ).apply(instance, MeknucFuelRodAssemblyRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucFuelRodAssemblyRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.emptyFuel);
              ItemStackIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(3)).encode(buffer, recipe.materials);
              ItemStack.STREAM_CODEC.encode(buffer, recipe.output);
          },
          buffer -> new MeknucFuelRodAssemblyRecipe(
                ItemStackIngredient.STREAM_CODEC.decode(buffer),
                ItemStackIngredient.STREAM_CODEC.apply(ByteBufCodecs.list(3)).decode(buffer),
                ItemStack.STREAM_CODEC.decode(buffer)));

    private final ItemStackIngredient emptyFuel;
    private final List<ItemStackIngredient> materials;
    private final ItemStack output;

    public MeknucFuelRodAssemblyRecipe(ItemStackIngredient emptyFuel, List<ItemStackIngredient> materials, ItemStack output) {
        this.emptyFuel = emptyFuel;
        if (materials.size() > 3) {
            throw new IllegalArgumentException("Fuel rod assembly accepts at most three materials");
        }
        this.materials = List.copyOf(materials);
        this.output = output.copy();
        if (output.isEmpty()) {
            throw new IllegalArgumentException("Fuel rod assembly output cannot be empty");
        }
    }

    public ItemStackIngredient emptyFuel() {
        return emptyFuel;
    }

    public List<ItemStackIngredient> materials() {
        return materials;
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
        if (emptyFuel.hasNoMatchingInstances()) {
            return true;
        }
        for (ItemStackIngredient material : materials) {
            if (material.hasNoMatchingInstances()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void logMissingTags() {
        emptyFuel.logMissingTags();
        for (ItemStackIngredient material : materials) {
            material.logMissingTags();
        }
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
