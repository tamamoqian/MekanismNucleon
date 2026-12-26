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
                ItemStack.CODEC.fieldOf("output").forGetter(recipe -> recipe.output),
                Codec.INT.optionalFieldOf("duration", 200).forGetter(MeknucBallMillRecipe::duration),
                Codec.LONG.optionalFieldOf("energy", 1000L).forGetter(MeknucBallMillRecipe::energy),
                Codec.INT.listOf().optionalFieldOf("input_slots", List.of()).forGetter(MeknucBallMillRecipe::inputSlots),
                Codec.INT.optionalFieldOf("output_slot", 0).forGetter(MeknucBallMillRecipe::outputSlot)
          ).apply(instance, MeknucBallMillRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucBallMillRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              buffer.writeVarInt(recipe.inputs.size());
              for (ItemStackIngredient input : recipe.inputs) {
                  ItemStackIngredient.STREAM_CODEC.encode(buffer, input);
              }
              ItemStack.STREAM_CODEC.encode(buffer, recipe.output);
              buffer.writeVarInt(recipe.duration);
              buffer.writeVarLong(recipe.energy);
              buffer.writeVarInt(recipe.inputSlots.size());
              for (int slot : recipe.inputSlots) {
                  buffer.writeVarInt(slot);
              }
              buffer.writeVarInt(recipe.outputSlot);
          },
          buffer -> {
              int inputCount = buffer.readVarInt();
              List<ItemStackIngredient> inputs = new ArrayList<>(inputCount);
              for (int i = 0; i < inputCount; i++) {
                  inputs.add(ItemStackIngredient.STREAM_CODEC.decode(buffer));
              }
              ItemStack output = ItemStack.STREAM_CODEC.decode(buffer);
              int duration = buffer.readVarInt();
              long energy = buffer.readVarLong();
              int slotCount = buffer.readVarInt();
              List<Integer> inputSlots = new ArrayList<>(slotCount);
              for (int i = 0; i < slotCount; i++) {
                  inputSlots.add(buffer.readVarInt());
              }
              int outputSlot = buffer.readVarInt();
              return new MeknucBallMillRecipe(inputs, output, duration, energy, inputSlots, outputSlot);
          }
    );

    private final List<ItemStackIngredient> inputs;
    private final ItemStack output;
    private final int duration;
    private final long energy;
    private final List<Integer> inputSlots;
    private final int outputSlot;

    public MeknucBallMillRecipe(List<ItemStackIngredient> inputs, ItemStack output) {
        this(inputs, output, 200, 1000L, List.of(), 0);
    }

    public MeknucBallMillRecipe(List<ItemStackIngredient> inputs, ItemStack output, int duration, long energy) {
        this(inputs, output, duration, energy, List.of(), 0);
    }

    public MeknucBallMillRecipe(List<ItemStackIngredient> inputs, ItemStack output, int duration, long energy,
          List<Integer> inputSlots, int outputSlot) {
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
        this.duration = Math.max(1, duration);
        this.energy = Math.max(0L, energy);
        if (inputSlots != null && inputSlots.size() == inputs.size()) {
            List<Integer> slots = new ArrayList<>(inputSlots.size());
            for (Integer slot : inputSlots) {
                slots.add(Math.max(0, Math.min(15, slot == null ? 0 : slot)));
            }
            this.inputSlots = List.copyOf(slots);
        } else {
            this.inputSlots = List.of();
        }
        this.outputSlot = Math.max(0, Math.min(15, outputSlot));
    }

    /** 每个输入按顺序绑定的输入槽位（0-15）；为空表示沿用任意输入槽匹配。 */
    public List<Integer> inputSlots() {
        return inputSlots;
    }

    /** 输出绑定的输出槽位（0-15）；默认 0。 */
    public int outputSlot() {
        return outputSlot;
    }

    public List<ItemStackIngredient> inputs() {
        return inputs;
    }

    /** 配方处理时间（tick）；缺省为 200。 */
    public int duration() {
        return duration;
    }

    /** 配方每 tick 能耗（FE）；缺省为 1000。 */
    public long energy() {
        return energy;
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
