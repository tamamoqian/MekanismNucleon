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
                OUTPUTS_CODEC.fieldOf("outputs").forGetter(MeknucHighSpeedGasCentrifugeRecipe::outputs)
          ).apply(instance, MeknucHighSpeedGasCentrifugeRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucHighSpeedGasCentrifugeRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              ChemicalStackIngredient.STREAM_CODEC.encode(buffer, recipe.input);
              buffer.writeVarInt(recipe.outputs.size());
              for (ChemicalStack output : recipe.outputs) {
                  ChemicalStack.STREAM_CODEC.encode(buffer, output);
              }
          },
          buffer -> {
              ChemicalStackIngredient input = ChemicalStackIngredient.STREAM_CODEC.decode(buffer);
              int outputCount = buffer.readVarInt();
              List<ChemicalStack> outputs = new ArrayList<>(outputCount);
              for (int i = 0; i < outputCount; i++) {
                  outputs.add(ChemicalStack.STREAM_CODEC.decode(buffer));
              }
              return new MeknucHighSpeedGasCentrifugeRecipe(input, outputs);
          }
    );

    private final ChemicalStackIngredient input;
    private final List<ChemicalStack> outputs;

    public MeknucHighSpeedGasCentrifugeRecipe(ChemicalStackIngredient input, List<ChemicalStack> outputs) {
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
    }

    public List<ChemicalStack> outputs() {
        return outputs;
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
