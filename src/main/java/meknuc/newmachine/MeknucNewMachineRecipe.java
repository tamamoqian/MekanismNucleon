package meknuc.newmachine;

import java.util.List;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.MekanismRecipe;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.NotNull;

/** 乏燃料处置室通用配方：任意物品/化学品/流体输入 -> 任意物品/化学品/流体输出。 */
public final class MeknucNewMachineRecipe extends MekanismRecipe<RecipeInput> {
    public static final MapCodec<MeknucNewMachineRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
          ItemStackIngredient.CODEC.listOf().optionalFieldOf("item_inputs", List.of())
                .forGetter(MeknucNewMachineRecipe::itemInputs),
          ChemicalStackIngredient.CODEC.listOf().optionalFieldOf("chemical_inputs", List.of())
                .forGetter(MeknucNewMachineRecipe::chemicalInputs),
          FluidStackIngredient.CODEC.listOf().optionalFieldOf("fluid_inputs", List.of())
                .forGetter(MeknucNewMachineRecipe::fluidInputs),
          ItemStack.CODEC.listOf().optionalFieldOf("item_outputs", List.of())
                .forGetter(MeknucNewMachineRecipe::itemOutputs),
          ChemicalStack.CODEC.listOf().optionalFieldOf("chemical_outputs", List.of())
                .forGetter(MeknucNewMachineRecipe::chemicalOutputs),
          FluidStack.CODEC.listOf().optionalFieldOf("fluid_outputs", List.of())
                .forGetter(MeknucNewMachineRecipe::fluidOutputs),
          Codec.intRange(1, Integer.MAX_VALUE).optionalFieldOf("duration", 200)
                .forGetter(MeknucNewMachineRecipe::durationTicks),
          Codec.LONG.optionalFieldOf("energy", 1000L).forGetter(MeknucNewMachineRecipe::energy)
    ).apply(instance, MeknucNewMachineRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, MeknucNewMachineRecipe> STREAM_CODEC = StreamCodec.of(
          (buffer, recipe) -> {
              writeList(buffer, recipe.itemInputs, ItemStackIngredient.STREAM_CODEC);
              writeList(buffer, recipe.chemicalInputs, ChemicalStackIngredient.STREAM_CODEC);
              writeList(buffer, recipe.fluidInputs, FluidStackIngredient.STREAM_CODEC);
              writeList(buffer, recipe.itemOutputs, ItemStack.STREAM_CODEC);
              writeList(buffer, recipe.chemicalOutputs, ChemicalStack.STREAM_CODEC);
              writeList(buffer, recipe.fluidOutputs, FluidStack.STREAM_CODEC);
              buffer.writeVarInt(recipe.durationTicks);
              buffer.writeVarLong(recipe.energy);
          },
          buffer -> new MeknucNewMachineRecipe(
                readList(buffer, ItemStackIngredient.STREAM_CODEC),
                readList(buffer, ChemicalStackIngredient.STREAM_CODEC),
                readList(buffer, FluidStackIngredient.STREAM_CODEC),
                readList(buffer, ItemStack.STREAM_CODEC),
                readList(buffer, ChemicalStack.STREAM_CODEC),
                readList(buffer, FluidStack.STREAM_CODEC),
                buffer.readVarInt(), buffer.readVarLong()));

    private static <T> void writeList(RegistryFriendlyByteBuf buffer, List<T> list, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
        buffer.writeVarInt(list.size());
        for (T value : list) codec.encode(buffer, value);
    }

    private static <T> List<T> readList(RegistryFriendlyByteBuf buffer, StreamCodec<RegistryFriendlyByteBuf, T> codec) {
        int size = buffer.readVarInt();
        java.util.ArrayList<T> out = new java.util.ArrayList<>(size);
        for (int i = 0; i < size; i++) out.add(codec.decode(buffer));
        return out;
    }

    private final List<ItemStackIngredient> itemInputs;
    private final List<ChemicalStackIngredient> chemicalInputs;
    private final List<FluidStackIngredient> fluidInputs;
    private final List<ItemStack> itemOutputs;
    private final List<ChemicalStack> chemicalOutputs;
    private final List<FluidStack> fluidOutputs;
    private final int durationTicks;
    private final long energy;

    public MeknucNewMachineRecipe(List<ItemStackIngredient> itemInputs, List<ChemicalStackIngredient> chemicalInputs,
          List<FluidStackIngredient> fluidInputs, List<ItemStack> itemOutputs, List<ChemicalStack> chemicalOutputs,
          List<FluidStack> fluidOutputs, int durationTicks, long energy) {
        this.itemInputs = List.copyOf(itemInputs);
        this.chemicalInputs = List.copyOf(chemicalInputs);
        this.fluidInputs = List.copyOf(fluidInputs);
        this.itemOutputs = itemOutputs.stream().map(ItemStack::copy).toList();
        this.chemicalOutputs = chemicalOutputs.stream().map(ChemicalStack::copy).toList();
        this.fluidOutputs = fluidOutputs.stream().map(FluidStack::copy).toList();
        this.durationTicks = Math.max(1, durationTicks);
        this.energy = Math.max(0L, energy);
    }

    public List<ItemStackIngredient> itemInputs() { return itemInputs; }
    public List<ChemicalStackIngredient> chemicalInputs() { return chemicalInputs; }
    public List<FluidStackIngredient> fluidInputs() { return fluidInputs; }
    public List<ItemStack> itemOutputs() { return itemOutputs.stream().map(ItemStack::copy).toList(); }
    public List<ChemicalStack> chemicalOutputs() { return chemicalOutputs.stream().map(ChemicalStack::copy).toList(); }
    public List<FluidStack> fluidOutputs() { return fluidOutputs.stream().map(FluidStack::copy).toList(); }
    public int durationTicks() { return durationTicks; }
    public long energy() { return energy; }

    @Override
    public @NotNull ItemStack getResultItem(@NotNull HolderLookup.Provider provider) {
        return itemOutputs.isEmpty() ? ItemStack.EMPTY : itemOutputs.get(0).copy();
    }

    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public boolean isIncomplete() {
        for (ItemStackIngredient ingredient : itemInputs) if (ingredient.hasNoMatchingInstances()) return true;
        for (ChemicalStackIngredient ingredient : chemicalInputs) if (ingredient.hasNoMatchingInstances()) return true;
        for (FluidStackIngredient ingredient : fluidInputs) if (ingredient.hasNoMatchingInstances()) return true;
        return false;
    }

    @Override
    public void logMissingTags() {
        for (ItemStackIngredient ingredient : itemInputs) ingredient.logMissingTags();
        for (ChemicalStackIngredient ingredient : chemicalInputs) ingredient.logMissingTags();
        for (FluidStackIngredient ingredient : fluidInputs) ingredient.logMissingTags();
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return MeknucNewMachineRecipes.RECIPE_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return MeknucNewMachineRecipes.RECIPE_TYPE.get();
    }
}
