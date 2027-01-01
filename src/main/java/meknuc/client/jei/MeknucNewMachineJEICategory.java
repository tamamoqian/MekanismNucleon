package meknuc.client.jei;

import java.util.List;
import mekanism.api.chemical.ChemicalStack;
import mekanism.api.recipes.ingredients.ChemicalStackIngredient;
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

/** JEI：乏燃料处置室通用物品/化学品配方。 */
public class MeknucNewMachineJEICategory extends AbstractRecipeCategory<MeknucNewMachineRecipe> {
    public static final RecipeType<MeknucNewMachineRecipe> RECIPE_TYPE =
          RecipeType.create(Meknuc.MOD_ID, "spent_fuel_disposal_chamber", MeknucNewMachineRecipe.class);

    private static final int ITEM_IN_X = 4, ITEM_IN_Y = 4;
    private static final int CHEM_IN_X = 4, CHEM_IN_Y = 24;
    private static final int ITEM_OUT_X = 64, ITEM_OUT_Y = 4;
    private static final int CHEM_OUT_X = 64, CHEM_OUT_Y = 24;

    public MeknucNewMachineJEICategory(IGuiHelper helper, IDrawable icon) {
        super(RECIPE_TYPE, Component.translatable("block.meknuc.spent_fuel_disposal_chamber"), icon, 120, 70);
    }

    /** 自动从当前 RecipeManager 收集全部 meknuc:spent_fuel_disposal_chamber 配方并注册到 JEI。 */
    public static void registerRecipes(IRecipeRegistration registration, RecipeManager manager) {
        List<MeknucNewMachineRecipe> recipes = manager.getAllRecipesFor(MeknucNewMachineRecipes.RECIPE_TYPE.get())
              .stream().map(RecipeHolder::value).toList();
        if (recipes.isEmpty()) {
            Meknuc.LOGGER.warn("No meknuc:spent_fuel_disposal_chamber recipes were found, JEI will not show any new machine recipes");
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
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MeknucNewMachineRecipe recipe, IFocusGroup focusGroup) {
        builder.addRecipeArrowWidget().setPosition(34, 8);
        builder.addText(List.of(
              Component.literal("处理时间: " + recipe.durationTicks() + " tick"),
              Component.literal("所需能量: " + recipe.energy() + " FE")
        ), 4, 44);
    }
}
