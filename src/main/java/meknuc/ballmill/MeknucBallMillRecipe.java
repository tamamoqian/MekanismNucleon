package meknuc.ballmill;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import meknuc.Meknuc;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * 球磨机配方：1~4 个物品输入合成一个物品输出。
 *
 * <p>JSON 示例：
 * <pre>{@code
 * {
 *   "type": "meknuc:ball_mill",
 *   "inputs": [
 *     {"count": 1, "item": "meknuc:beryllium_dust"},
 *     {"count": 1, "item": "meknuc:boron_dust"}
 *   ],
 *   "output": {"id": "meknuc:high_strength_alloy_dust", "count": 1}
 * }
 * }</pre>
 */
public final class MeknucBallMillRecipe extends MekanismRecipe<RecipeInput> {

    private static final Codec<List<ItemStackIngredient>> INPUTS_CODEC = ItemStackIngredient.CODEC.listOf()
          .validate(inputs -> inputs.isEmpty() || inputs.size() > 4
                ? DataResult.error(() -> "A ball mill recipe must have between 1 and 4 inputs")
                : DataResult.success(inputs));

    public static final MapCodec<MeknucBallMillRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
          instance.group(
                INPUTS_CODEC.fieldOf("inputs").forGetter(MeknucBallMillRecipe::inputs),
                ItemStack.CODEC.fieldOf("output").forGetter(recipe -> recipe.output)
          ).apply(instance, MeknucBallMillRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucBallMillRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              buffer.writeVarInt(recipe.inputs.size());
              for (ItemStackIngredient input : recipe.inputs) {
                  ItemStackIngredient.STREAM_CODEC.encode(buffer, input);
              }
              ItemStack.STREAM_CODEC.encode(buffer, recipe.output);
          },
          buffer -> {
              int inputCount = buffer.readVarInt();
              List<ItemStackIngredient> inputs = new ArrayList<>(inputCount);
              for (int i = 0; i < inputCount; i++) {
                  inputs.add(ItemStackIngredient.STREAM_CODEC.decode(buffer));
              }
              return new MeknucBallMillRecipe(inputs, ItemStack.STREAM_CODEC.decode(buffer));
          }
    );

    private final List<ItemStackIngredient> inputs;
    private final ItemStack output;

    public MeknucBallMillRecipe(List<ItemStackIngredient> inputs, ItemStack output) {
        Objects.requireNonNull(inputs, "Inputs cannot be null");
        if (inputs.isEmpty() || inputs.size() > 4) {
            throw new IllegalArgumentException("A ball mill recipe must have between 1 and 4 inputs");
        }
        for (ItemStackIngredient input : inputs) {
            Objects.requireNonNull(input, "Input cannot be null");
        }
        Objects.requireNonNull(output, "Output cannot be null");
        if (output.isEmpty()) {
            throw new IllegalArgumentException("Ball mill output cannot be empty");
        }
        if (output.getCount() > 64) {
            throw new IllegalArgumentException("Ball mill output count cannot exceed 64");
        }
        this.inputs = List.copyOf(inputs);
        this.output = output.copy();
    }

    public List<ItemStackIngredient> inputs() {
        return inputs;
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
        for (ItemStackIngredient input : inputs) {
            if (input.hasNoMatchingInstances()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void logMissingTags() {
        for (ItemStackIngredient input : inputs) {
            input.logMissingTags();
        }
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MeknucBallMillRecipes.RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MeknucBallMillRecipes.RECIPE_TYPE.get();
    }
}
