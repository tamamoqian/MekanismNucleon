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
 * 球磨机配方：1 个物品输入研磨为 1~2 个物品输出，与球磨机 GUI 的 1 个输入槽和 2 个输出槽一一对应。
 *
 * <p>输入固定对应 GUI 的 {@code input:0}；输出列表第 1 项对应 {@code output:0}，第 2 项（如有）对应
 * {@code output:1}。
 *
 * <p>JSON 示例：
 * <pre>{@code
 * {
 *   "type": "meknuc:ball_mill",
 *   "input": {"count": 1, "item": "meknuc:high_strength_alloy_ingot"},
 *   "outputs": [
 *     {"id": "meknuc:high_strength_alloy_dust", "count": 1}
 *   ]
 * }
 * }</pre>
 */
public final class MeknucBallMillRecipe extends MekanismRecipe<RecipeInput> {

    private static final Codec<List<ItemStack>> OUTPUTS_CODEC = ItemStack.CODEC.listOf()
          .validate(outputs -> outputs.isEmpty() || outputs.size() > 2
                ? DataResult.error(() -> "A ball mill recipe must have between 1 and 2 outputs")
                : DataResult.success(outputs));

    public static final MapCodec<MeknucBallMillRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
          instance.group(
                ItemStackIngredient.CODEC.fieldOf("input").forGetter(MeknucBallMillRecipe::input),
                OUTPUTS_CODEC.fieldOf("outputs").forGetter(MeknucBallMillRecipe::outputs),
                Codec.INT.optionalFieldOf("duration", 200).forGetter(MeknucBallMillRecipe::duration),
                Codec.LONG.optionalFieldOf("energy", 1000L).forGetter(MeknucBallMillRecipe::energy)
          ).apply(instance, MeknucBallMillRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucBallMillRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              ItemStackIngredient.STREAM_CODEC.encode(buffer, recipe.input);
              buffer.writeVarInt(recipe.outputs.size());
              for (ItemStack output : recipe.outputs) {
                  ItemStack.STREAM_CODEC.encode(buffer, output);
              }
              buffer.writeVarInt(recipe.duration);
              buffer.writeVarLong(recipe.energy);
          },
          buffer -> {
              ItemStackIngredient input = ItemStackIngredient.STREAM_CODEC.decode(buffer);
              int outputCount = buffer.readVarInt();
              if (outputCount < 1 || outputCount > 2) {
                  throw new IllegalArgumentException("Ball mill recipe output count must be between 1 and 2, got " + outputCount);
              }
              List<ItemStack> outputs = new ArrayList<>(outputCount);
              for (int i = 0; i < outputCount; i++) {
                  outputs.add(ItemStack.STREAM_CODEC.decode(buffer));
              }
              int duration = buffer.readVarInt();
              long energy = buffer.readVarLong();
              return new MeknucBallMillRecipe(input, outputs, duration, energy);
          }
    );

    private final ItemStackIngredient input;
    private final List<ItemStack> outputs;
    private final int duration;
    private final long energy;

    public MeknucBallMillRecipe(ItemStackIngredient input, List<ItemStack> outputs) {
        this(input, outputs, 200, 1000L);
    }

    public MeknucBallMillRecipe(ItemStackIngredient input, List<ItemStack> outputs, int duration, long energy) {
        this.input = Objects.requireNonNull(input, "Input cannot be null");
        Objects.requireNonNull(outputs, "Outputs cannot be null");
        if (outputs.isEmpty() || outputs.size() > 2) {
            throw new IllegalArgumentException("A ball mill recipe must have between 1 and 2 outputs");
        }
        List<ItemStack> copiedOutputs = new ArrayList<>(outputs.size());
        for (ItemStack output : outputs) {
            Objects.requireNonNull(output, "Output cannot be null");
            if (output.isEmpty()) {
                throw new IllegalArgumentException("Ball mill output cannot be empty");
            }
            if (output.getCount() > 64) {
                throw new IllegalArgumentException("Ball mill output count cannot exceed 64");
            }
            copiedOutputs.add(output.copy());
        }
        this.outputs = List.copyOf(copiedOutputs);
        this.duration = Math.max(1, duration);
        this.energy = Math.max(0L, energy);
    }

    /** 唯一的物品输入，对应 GUI 的 input:0。 */
    public ItemStackIngredient input() {
        return input;
    }

    /** 1~2 个物品输出，依次对应 GUI 的 output:0、output:1。 */
    public List<ItemStack> outputs() {
        return outputs.stream().map(ItemStack::copy).toList();
    }

    /** 配方处理时间（tick）；缺省为 200。 */
    public int duration() {
        return duration;
    }

    /** 配方每 tick 能耗（FE）；缺省为 1000。 */
    public long energy() {
        return energy;
    }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull HolderLookup.Provider provider) {
        return outputs.get(0).copy();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public boolean isIncomplete() {
        return input.hasNoMatchingInstances();
    }

    @Override
    public void logMissingTags() {
        input.logMissingTags();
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
