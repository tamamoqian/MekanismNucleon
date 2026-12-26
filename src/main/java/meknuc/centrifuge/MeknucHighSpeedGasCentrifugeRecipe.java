package meknuc.centrifuge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ChemicalToChemicalRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import net.minecraft.core.Holder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/**
 * 高速气体离心机配方：一种气体输入，产出 1~3 种气体。
 *
 * <p>JSON 示例：
 * <pre>{@code
 * {
 *   "type": "meknuc:high_speed_gas_centrifuge",
 *   "input": {"chemical": "meknuc:uranyl_nitrate_fission_residue_mixture", "amount": 1000},
 *   "outputs": [
 *     {"id": "meknuc:uranium", "amount": 500},
 *     {"id": "meknuc:plutonium_239", "amount": 200}
 *   ]
 * }
 * }</pre>
 */
public final class MeknucHighSpeedGasCentrifugeRecipe extends ChemicalToChemicalRecipe {

    private static final Codec<List<ChemicalStack>> OUTPUTS_CODEC = ChemicalStack.CODEC.listOf().validate(outputs -> {
        if (outputs.isEmpty() || outputs.size() > 3) {
            return DataResult.error(() -> "A high-speed gas centrifuge recipe must have between 1 and 3 outputs");
        }
        Set<Holder<Chemical>> seen = new HashSet<>();
        for (ChemicalStack output : outputs) {
            if (!seen.add(output.getChemicalHolder())) {
                return DataResult.error(() -> "A high-speed gas centrifuge recipe cannot list the same output chemical twice");
            }
        }
        return DataResult.success(outputs);
    });

    public static final MapCodec<MeknucHighSpeedGasCentrifugeRecipe> CODEC = RecordCodecBuilder.mapCodec(instance ->
          instance.group(
                ChemicalStackIngredient.CODEC.fieldOf("input").forGetter(MeknucHighSpeedGasCentrifugeRecipe::getInput),
                OUTPUTS_CODEC.fieldOf("outputs").forGetter(MeknucHighSpeedGasCentrifugeRecipe::outputs),
                Codec.INT.optionalFieldOf("duration", 100).forGetter(MeknucHighSpeedGasCentrifugeRecipe::duration),
                Codec.LONG.optionalFieldOf("energy", 2000L).forGetter(MeknucHighSpeedGasCentrifugeRecipe::energy),
                Codec.INT.optionalFieldOf("input_slot", 0).forGetter(MeknucHighSpeedGasCentrifugeRecipe::inputSlot),
                Codec.INT.listOf().optionalFieldOf("output_slots", List.of())
                      .forGetter(MeknucHighSpeedGasCentrifugeRecipe::outputSlots)
          ).apply(instance, MeknucHighSpeedGasCentrifugeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucHighSpeedGasCentrifugeRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              ChemicalStackIngredient.STREAM_CODEC.encode(buffer, recipe.input);
              buffer.writeVarInt(recipe.outputs.size());
              for (ChemicalStack output : recipe.outputs) {
                  ChemicalStack.STREAM_CODEC.encode(buffer, output);
              }
              buffer.writeVarInt(recipe.duration);
              buffer.writeVarLong(recipe.energy);
              buffer.writeVarInt(recipe.inputSlot);
              buffer.writeVarInt(recipe.outputSlots.size());
              for (int slot : recipe.outputSlots) {
                  buffer.writeVarInt(slot);
              }
          },
          buffer -> {
              ChemicalStackIngredient input = ChemicalStackIngredient.STREAM_CODEC.decode(buffer);
              int outputCount = buffer.readVarInt();
              List<ChemicalStack> outputs = new ArrayList<>(outputCount);
              for (int i = 0; i < outputCount; i++) {
                  outputs.add(ChemicalStack.STREAM_CODEC.decode(buffer));
              }
              int duration = buffer.readVarInt();
              long energy = buffer.readVarLong();
              int inputSlot = buffer.readVarInt();
              int slotCount = buffer.readVarInt();
              List<Integer> outputSlots = new ArrayList<>(slotCount);
              for (int i = 0; i < slotCount; i++) {
                  outputSlots.add(buffer.readVarInt());
              }
              return new MeknucHighSpeedGasCentrifugeRecipe(input, outputs, duration, energy, inputSlot, outputSlots);
          }
    );

    private final ChemicalStackIngredient input;
    private final List<ChemicalStack> outputs;
    private final int duration;
    private final long energy;
    private final int inputSlot;
    private final List<Integer> outputSlots;

    public MeknucHighSpeedGasCentrifugeRecipe(ChemicalStackIngredient input, List<ChemicalStack> outputs) {
        this(input, outputs, 100, 2000L, 0, List.of());
    }

    public MeknucHighSpeedGasCentrifugeRecipe(ChemicalStackIngredient input, List<ChemicalStack> outputs,
          int duration, long energy) {
        this(input, outputs, duration, energy, 0, List.of());
    }

    public MeknucHighSpeedGasCentrifugeRecipe(ChemicalStackIngredient input, List<ChemicalStack> outputs,
          int duration, long energy, int inputSlot, List<Integer> outputSlots) {
        this.input = Objects.requireNonNull(input, "Input ingredient cannot be null");
        Objects.requireNonNull(outputs, "Outputs cannot be null");
        if (outputs.isEmpty() || outputs.size() > 3) {
            throw new IllegalArgumentException("A high-speed gas centrifuge recipe must have between 1 and 3 outputs");
        }
        Set<Holder<Chemical>> seen = new HashSet<>();
        List<ChemicalStack> outputCopies = new ArrayList<>(outputs.size());
        for (ChemicalStack output : outputs) {
            Objects.requireNonNull(output, "Output cannot be null");
            if (output.isEmpty()) {
                throw new IllegalArgumentException("Output chemical cannot be empty");
            }
            if (!seen.add(output.getChemicalHolder())) {
                throw new IllegalArgumentException("Duplicate output chemical: " + output.getChemicalHolder().getRegisteredName());
            }
            outputCopies.add(output.copy());
        }
        this.outputs = List.copyOf(outputCopies);
        this.duration = Math.max(1, duration);
        this.energy = Math.max(0L, energy);
        this.inputSlot = Math.max(0, Math.min(15, inputSlot));
        List<Integer> slots = new ArrayList<>(outputs.size());
        for (int i = 0; i < outputCopies.size(); i++) {
            int slot = i;
            if (outputSlots != null && outputSlots.size() == outputCopies.size()) {
                Integer configured = outputSlots.get(i);
                if (configured != null) {
                    slot = configured;
                }
            }
            slots.add(Math.max(0, Math.min(15, slot)));
        }
        this.outputSlots = List.copyOf(slots);
    }

    /** 输入槽位绑定（0-15）；默认 0。 */
    public int inputSlot() {
        return inputSlot;
    }

    /** 每个输出按顺序绑定的输出槽位（0-15）；默认 0,1,2… */
    public List<Integer> outputSlots() {
        return outputSlots;
    }

    public List<ChemicalStack> outputs() {
        return outputs;
    }

    /** 配方处理时间（tick）；缺省为 100。 */
    public int duration() {
        return duration;
    }

    /** 配方每 tick 能耗（FE）；缺省为 2000。 */
    public long energy() {
        return energy;
    }

    @Override
    public boolean test(ChemicalStack stack) {
        return input.test(stack);
    }

    @Override
    public ChemicalStackIngredient getInput() {
        return input;
    }

    @Override
    public List<ChemicalStack> getOutputDefinition() {
        return outputs;
    }

    @Override
    public ChemicalStack getOutput(ChemicalStack input) {
        return outputs.get(0).copy();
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
        return MeknucHighSpeedGasCentrifugeRecipes.RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MeknucHighSpeedGasCentrifugeRecipes.RECIPE_TYPE.get();
    }
}
