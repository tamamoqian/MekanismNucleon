package meknuc.client.jei;

import com.mojang.serialization.Codec;
import java.util.List;
import mekanism.api.recipes.ingredients.ItemStackIngredient;
import mekanism.client.gui.element.bar.GuiVerticalPowerBar;
import mekanism.client.gui.element.progress.ProgressType;
import mekanism.client.gui.element.slot.GuiSlot;
import mekanism.client.gui.element.slot.SlotType;
import mekanism.client.recipe_viewer.RecipeViewerUtils;
import mekanism.client.recipe_viewer.jei.BaseRecipeCategory;
import mekanism.common.inventory.container.slot.SlotOverlay;
import meknuc.Meknuc;
import meknuc.fuelassembly.MeknucFuelRodAssemblyLang;
import meknuc.fuelassembly.MeknucFuelRodAssemblyRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.ICodecHelper;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.IRecipeManager;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public class MeknucFuelRodAssemblyJEICategory extends BaseRecipeCategory<MeknucFuelRodAssemblyRecipe> {

    public static final RecipeType<MeknucFuelRodAssemblyRecipe> RECIPE_TYPE = RecipeType.create(
          Meknuc.MOD_ID, "fuel_rod_assembly", MeknucFuelRodAssemblyRecipe.class);

    private static final int WIDTH = 144;
    private static final int HEIGHT = 54;
    private static final int INPUT_X = 1;
    private static final int TOP_INPUT_Y = 1;
    private static final int MIDDLE_INPUT_Y = 19;
    private static final int BOTTOM_INPUT_Y = 37;
    private static final int SIDE_INPUT_X = 27;
    private static final int PROGRESS_X = 52;
    private static final int PROGRESS_Y = 22;
    private static final int OUTPUT_X = 87;
    private static final int OUTPUT_Y = 19;
    private static final int POWER_SLOT_X = 27;
    private static final int POWER_SLOT_Y = 37;
    private static final int ENERGY_BAR_X = 136;
    private static final int ENERGY_BAR_Y = 1;

    private final GuiSlot topMaterialSlot;
    private final GuiSlot middleEmptyFuelSlot;
    private final GuiSlot bottomMaterialSlot;
    private final GuiSlot sideMaterialSlot;
    private final GuiSlot outputSlot;

    public MeknucFuelRodAssemblyJEICategory(IGuiHelper helper, IDrawable icon) {
        super(helper, RECIPE_TYPE, MeknucFuelRodAssemblyLang.JEI_TITLE.translate(), icon, 0, 0, WIDTH, HEIGHT);
        this.topMaterialSlot = addSlot(SlotType.INPUT, INPUT_X, TOP_INPUT_Y);
        this.middleEmptyFuelSlot = addSlot(SlotType.INPUT, INPUT_X, MIDDLE_INPUT_Y);
        this.bottomMaterialSlot = addSlot(SlotType.INPUT, INPUT_X, BOTTOM_INPUT_Y);
        this.sideMaterialSlot = addSlot(SlotType.INPUT, SIDE_INPUT_X, MIDDLE_INPUT_Y);
        this.outputSlot = addSlot(SlotType.OUTPUT, OUTPUT_X, OUTPUT_Y);
        addSlot(SlotType.POWER, POWER_SLOT_X, POWER_SLOT_Y).with(SlotOverlay.POWER);
        addElement(new GuiVerticalPowerBar(this, RecipeViewerUtils.FULL_BAR, ENERGY_BAR_X, ENERGY_BAR_Y));
        addSimpleProgress(ProgressType.BAR, PROGRESS_X, PROGRESS_Y);
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MeknucFuelRodAssemblyRecipe recipe, IFocusGroup focusGroup) {
        List<ItemStackIngredient> materials = recipe.materials();
        if (!materials.isEmpty()) {
            initItem(builder, RecipeIngredientRole.INPUT, topMaterialSlot, materials.get(0).getRepresentations());
        }
        if (materials.size() > 1) {
            initItem(builder, RecipeIngredientRole.INPUT, bottomMaterialSlot, materials.get(1).getRepresentations());
        }
        if (materials.size() > 2) {
            initItem(builder, RecipeIngredientRole.INPUT, sideMaterialSlot, materials.get(2).getRepresentations());
        }
        initItem(builder, RecipeIngredientRole.INPUT, middleEmptyFuelSlot, recipe.emptyFuel().getRepresentations());
        initItem(builder, RecipeIngredientRole.OUTPUT, outputSlot, List.of(recipe.output()));
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MeknucFuelRodAssemblyRecipe recipe,
          IFocusGroup focusGroup) {
        super.createRecipeExtras(builder, recipe, focusGroup);
    }

    @Nullable
    @Override
    public ResourceLocation getRegistryName(MeknucFuelRodAssemblyRecipe recipe) {
        return null;
    }

    @Override
    public Codec<MeknucFuelRodAssemblyRecipe> getCodec(ICodecHelper codecHelper, IRecipeManager recipeManager) {
        return null;
    }
}
