package meknuc.client.jei;

import java.util.List;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
import mekanism.api.recipes.ingredients.FluidStackIngredient;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.client.recipe_viewer.jei.MekanismJEI;
import meknuc.Meknuc;
import meknuc.newmachine.MeknucNewMachineRecipe;
import meknuc.newmachine.MeknucNewMachineRecipes;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** JEI：乏燃料处置室通用物品/化学品/流体配方。 */
public class MeknucNewMachineJEICategory extends AbstractRecipeCategory<MeknucNewMachineRecipe> {
    public static final RecipeType<MeknucNewMachineRecipe> RECIPE_TYPE =
          RecipeType.create(Meknuc.MOD_ID, "new_machine", MeknucNewMachineRecipe.class);

    private static final int ITEM_IN_X = 8, ITEM_IN_Y = 8;
    private static final int CHEM_IN_X = 8, CHEM_IN_Y = 50;
    private static final int FLUID_IN_X = 8, FLUID_IN_Y = 70;
    private static final int ITEM_OUT_X = 112, ITEM_OUT_Y = 8;
    private static final int CHEM_OUT_X = 112, CHEM_OUT_Y = 50;
    private static final int FLUID_OUT_X = 112, FLUID_OUT_Y = 70;

    public MeknucNewMachineJEICategory(IGuiHelper helper, IDrawable icon) {
        super(RECIPE_TYPE, Component.translatable("block.meknuc.new_machine"), icon, 176, 116);
    }

    /** 自动从当前 RecipeManager 收集全部 meknuc:new_machine 配方并注册到 JEI。 */
    public static void registerRecipes(IRecipeRegistration registration, RecipeManager manager) {
        List<MeknucNewMachineRecipe> recipes = manager.getAllRecipesFor(MeknucNewMachineRecipes.RECIPE_TYPE.get())
              .stream().map(RecipeHolder::value).toList();
        if (recipes.isEmpty()) {
            Meknuc.LOGGER.warn("No meknuc:new_machine recipes were found, JEI will not show any new machine recipes");
        } else {
            Meknuc.LOGGER.info("Registering {} new machine recipes with JEI", recipes.size());
            registration.addRecipes(RECIPE_TYPE, recipes);
        }
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MeknucNewMachineRecipe recipe, IFocusGroup focusGroup) {
        List<ItemStackIngredient> itemIn = recipe.itemInputs();
        for (int i = 0; i < itemIn.size(); i++) {
            builder.addSlot(RecipeIngredientRole.INPUT, ITEM_IN_X + (i % 2) * 18, ITEM_IN_Y + (i / 2) * 18)
                  .addItemStacks(itemIn.get(i).getRepresentations());
        }
        List<ChemicalStackIngredient> chemIn = recipe.chemicalInputs();
        for (int i = 0; i < chemIn.size(); i++) {
            var slot = builder.addSlot(RecipeIngredientRole.INPUT, CHEM_IN_X + i * 18, CHEM_IN_Y);
            for (ChemicalStack stack : chemIn.get(i).getRepresentations()) {
                slot.addIngredient(MekanismJEI.TYPE_CHEMICAL, stack);
            }
        }
        List<FluidStackIngredient> fluidIn = recipe.fluidInputs();
        for (int i = 0; i < fluidIn.size(); i++) {
            var slot = builder.addSlot(RecipeIngredientRole.INPUT, FLUID_IN_X + i * 18, FLUID_IN_Y);
            for (FluidStack stack : fluidIn.get(i).getRepresentations()) {
                slot.addFluidStack(stack.getFluid(), stack.getAmount());
            }
        }
        List<ItemStack> itemOut = recipe.itemOutputs();
        for (int i = 0; i < itemOut.size(); i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, ITEM_OUT_X + (i % 2) * 18, ITEM_OUT_Y + (i / 2) * 18)
                  .addItemStack(itemOut.get(i));
        }
        List<ChemicalStack> chemOut = recipe.chemicalOutputs();
        for (int i = 0; i < chemOut.size(); i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, CHEM_OUT_X + i * 18, CHEM_OUT_Y)
                  .addIngredient(MekanismJEI.TYPE_CHEMICAL, chemOut.get(i));
        }
        List<FluidStack> fluidOut = recipe.fluidOutputs();
        for (int i = 0; i < fluidOut.size(); i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, FLUID_OUT_X + i * 18, FLUID_OUT_Y)
                  .addFluidStack(fluidOut.get(i).getFluid(), fluidOut.get(i).getAmount());
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MeknucNewMachineRecipe recipe, IFocusGroup focusGroup) {
        builder.addRecipeArrowWidget().setPosition(74, 35);
        builder.addText(List.of(
              Component.literal("处理时间: " + recipe.durationTicks() + " tick"),
              Component.literal("所需能量: " + recipe.energy() + " FE")
        ), 60, 100);
    }
}
