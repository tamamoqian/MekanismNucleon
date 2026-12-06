package meknuc.particle;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.MekanismRecipe;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

public class MeknucParticleAcceleratorRecipe extends MekanismRecipe<RecipeInput> {

    private static final Codec<Integer> MODE_CODEC = Codec.STRING.comapFlatMap(
          name -> switch (name) {
              case "acceleration" -> DataResult.success(MeknucParticleAcceleratorRecipes.MODE_ACCELERATION);
              case "collection" -> DataResult.success(MeknucParticleAcceleratorRecipes.MODE_COLLECTION);
              default -> DataResult.error(() -> "Unknown particle accelerator mode: " + name);
          },
          mode -> mode == MeknucParticleAcceleratorRecipes.MODE_COLLECTION ? "collection" : "acceleration");

    private static final Codec<ItemStack> ITEM_STACK_CODEC = RecordCodecBuilder.create(instance -> instance.group(
          BuiltInRegistries.ITEM.byNameCodec().fieldOf("id").forGetter(ItemStack::getItem),
          Codec.intRange(1, Integer.MAX_VALUE).fieldOf("count").forGetter(ItemStack::getCount)
    ).apply(instance, ItemStack::new));

    private static final Codec<ChemicalStack> CHEMICAL_STACK_CODEC = ChemicalStack.CODEC;
    private static final Codec<Long> NON_NEGATIVE_LONG = Codec.LONG.validate(value -> value >= 0L
          ? DataResult.success(value) : DataResult.error(() -> "Value must not be negative"));

    public static final MapCodec<MeknucParticleAcceleratorRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
          MODE_CODEC.fieldOf("mode").forGetter(MeknucParticleAcceleratorRecipe::mode),
          ITEM_STACK_CODEC.optionalFieldOf("input", ItemStack.EMPTY).forGetter(MeknucParticleAcceleratorRecipe::input),
          CHEMICAL_STACK_CODEC.listOf().optionalFieldOf("chemical_inputs", List.of())
                .forGetter(MeknucParticleAcceleratorRecipe::chemicalInputs),
          ITEM_STACK_CODEC.optionalFieldOf("output", ItemStack.EMPTY).forGetter(MeknucParticleAcceleratorRecipe::output),
          CHEMICAL_STACK_CODEC.optionalFieldOf("chemical_output").forGetter(recipe -> recipe.chemicalOutput().isEmpty()
                ? Optional.empty() : Optional.of(recipe.chemicalOutput())),
          Codec.intRange(1, Integer.MAX_VALUE).fieldOf("duration").forGetter(MeknucParticleAcceleratorRecipe::durationTicks),
          NON_NEGATIVE_LONG.fieldOf("energy_per_tick").forGetter(MeknucParticleAcceleratorRecipe::energyPerTick)
    ).apply(instance, MeknucParticleAcceleratorRecipe::create));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucParticleAcceleratorRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              buffer.writeVarInt(recipe.mode);
              ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.input);
              buffer.writeVarInt(recipe.chemicalInputs.size());
              for (ChemicalStack chemicalInput : recipe.chemicalInputs) {
                  ChemicalStack.OPTIONAL_STREAM_CODEC.encode(buffer, chemicalInput);
              }
              ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.output);
              ChemicalStack.OPTIONAL_STREAM_CODEC.encode(buffer, recipe.chemicalOutput);
              buffer.writeVarInt(recipe.durationTicks);
              buffer.writeVarLong(recipe.energyPerTick);
          },
          buffer -> {
              int mode = buffer.readVarInt();
              ItemStack input = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
              int chemicalCount = buffer.readVarInt();
              List<ChemicalStack> chemicalInputs = new ArrayList<>(chemicalCount);
              for (int i = 0; i < chemicalCount; i++) {
                  chemicalInputs.add(ChemicalStack.OPTIONAL_STREAM_CODEC.decode(buffer));
              }
              ItemStack output = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
              ChemicalStack chemicalOutput = ChemicalStack.OPTIONAL_STREAM_CODEC.decode(buffer);
              int durationTicks = buffer.readVarInt();
              long energyPerTick = buffer.readVarLong();
              return new MeknucParticleAcceleratorRecipe(mode, input, chemicalInputs, output, chemicalOutput, durationTicks,
                    energyPerTick);
          }
    );

    private final int mode;
    private final ItemStack input;
    private final List<ChemicalStack> chemicalInputs;
    private final ItemStack output;
    private final ChemicalStack chemicalOutput;
    private final int durationTicks;
    private final long energyPerTick;

    public MeknucParticleAcceleratorRecipe(int mode, ItemStack input, List<ChemicalStack> chemicalInputs, ItemStack output,
          ChemicalStack chemicalOutput, int durationTicks, long energyPerTick) {
        this.mode = mode;
        this.input = input;
        this.chemicalInputs = List.copyOf(chemicalInputs);
        this.output = output;
        this.chemicalOutput = chemicalOutput;
        this.durationTicks = durationTicks;
        this.energyPerTick = energyPerTick;
    }

    private static MeknucParticleAcceleratorRecipe create(int mode, ItemStack input, List<ChemicalStack> chemicalInputs,
          ItemStack output, Optional<ChemicalStack> chemicalOutput, int durationTicks, long energyPerTick) {
        return new MeknucParticleAcceleratorRecipe(mode, input, chemicalInputs, output,
              chemicalOutput.orElse(ChemicalStack.EMPTY), durationTicks, energyPerTick);
    }

    public int mode() {
        return mode;
    }

    public ItemStack input() {
        return input;
    }

    public List<ChemicalStack> chemicalInputs() {
        return chemicalInputs;
    }

    public ItemStack output() {
        return output;
    }

    public ChemicalStack chemicalOutput() {
        return chemicalOutput;
    }

    public int durationTicks() {
        return durationTicks;
    }

    public long energyPerTick() {
        return energyPerTick;
    }

    public boolean hasItemInput() {
        return !input.isEmpty();
    }

    public int inputCount() {
        return input.getCount();
    }

    public ItemStack inputDisplay() {
        return input.copy();
    }

    public ItemStack outputDisplay() {
        return output.copy();
    }

    public boolean hasItemOutput() {
        return !output.isEmpty();
    }

    public boolean hasChemicalOutput() {
        return !chemicalOutput.isEmpty();
    }

    public ChemicalStack chemicalOutputStack() {
        return chemicalOutput.copy();
    }

    public String inputName() {
        return input.getHoverName().getString();
    }

    public String outputName() {
        if (hasChemicalOutput()) {
            return chemicalOutput.getChemical().getTextComponent().getString() + " " + chemicalOutput.getAmount() + " mB";
        }
        return output.getHoverName().getString();
    }

    public String inputShort() {
        if (hasItemInput()) {
            return inputName();
        }
        return chemicalInputs.isEmpty() ? "-" : chemicalInputs.get(0).getChemical().getTextComponent().getString();
    }

    public String outputShort() {
        if (hasChemicalOutput()) {
            return chemicalOutput.getChemical().getTextComponent().getString();
        }
        return output.getHoverName().getString();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public boolean isIncomplete() {
        return false;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MeknucParticleAcceleratorRecipes.RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MeknucParticleAcceleratorRecipes.RECIPE_TYPE.get();
    }
}
