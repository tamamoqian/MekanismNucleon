package meknuc.client.jei;

import java.util.List;

import meknuc.Meknuc;
import meknuc.ballmill.MeknucBallMillBlocks;
import meknuc.newmachine.MeknucNewMachineBlocks;
import meknuc.newmachine.MeknucNewMachineRecipe;
import meknuc.newmachine.MeknucNewMachineRecipes;
import meknuc.ballmill.MeknucBallMillRecipe;
import meknuc.ballmill.MeknucBallMillRecipes;
import meknuc.fuelassembly.MeknucFuelRodAssemblyBlocks;
import meknuc.fuelassembly.MeknucFuelRodAssemblyRecipe;
import meknuc.fuelassembly.MeknucFuelRodAssemblyRecipes;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeBlocks;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeRecipe;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeRecipes;
import meknuc.particle.MeknucParticleAcceleratorBlocks;
import meknuc.particle.MeknucParticleAcceleratorRecipe;
import meknuc.particle.MeknucParticleAcceleratorRecipes;
import meknuc.items.MeknucItemFuelRodBase;
import meknuc.items.MeknucRodType;
import meknuc.reactor.MeknucPwrBlocks;
import meknuc.reactor.spentpool.MeknucSpentFuelPoolBlocks;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

@JeiPlugin
public class MeknucJEIPlugin implements IModPlugin {

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(Meknuc.MOD_ID, "jei_plugin");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new MeknucPwrFuelCategory(helper, fuelRodIcon()));
        registration.addRecipeCategories(new MeknucPwrCoolantCategory(helper));
        registration.addRecipeCategories(new MeknucSpentFuelPoolCoolingCategory(helper,
              MeknucItemFuelRodBase.hotStack(MeknucRodType.URANIUM_235_MOX, 1)));
        registration.addRecipeCategories(new MeknucParticleAcceleratorJEICategory(helper,
              helper.createDrawable(ResourceLocation.fromNamespaceAndPath(Meknuc.MOD_ID,
                    "textures/jei/particle_accelerator.png"), 0, 0, 16, 16)));
        registration.addRecipeCategories(new MeknucHighSpeedGasCentrifugeJEICategory(helper,
              MeknucRecipeViewerTypes.HIGH_SPEED_GAS_CENTRIFUGE));
        registration.addRecipeCategories(new MeknucBallMillJEICategory(helper,
              MeknucRecipeViewerTypes.BALL_MILL));
        registration.addRecipeCategories(new MeknucFuelRodAssemblyJEICategory(helper,
              helper.createDrawableItemStack(new ItemStack(MeknucFuelRodAssemblyBlocks.FUEL_ROD_ASSEMBLY_MACHINE.asItem()))));
        registration.addRecipeCategories(new MeknucNewMachineJEICategory(helper,
              helper.createDrawableItemStack(new ItemStack(MeknucNewMachineBlocks.NEW_MACHINE.asItem()))));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        List<MeknucPwrFuelCategory.PwrFuelRecipe> recipes = MeknucPwrFuelCategory.recipes();
        if (recipes.isEmpty()) {
            Meknuc.LOGGER.warn("No pressurized water reactor fuel types were found, JEI will not show any reactor fuel recipes");
        } else {
            Meknuc.LOGGER.info("Registering {} pressurized water reactor fuel recipes with JEI", recipes.size());
            registration.addRecipes(MeknucPwrFuelCategory.RECIPE_TYPE, recipes);
        }
        registration.addRecipes(MeknucPwrCoolantCategory.RECIPE_TYPE, MeknucPwrCoolantCategory.recipes());
        registration.addRecipes(MeknucSpentFuelPoolCoolingCategory.RECIPE_TYPE,
              MeknucSpentFuelPoolCoolingCategory.recipes());
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level != null) {
            List<MeknucParticleAcceleratorRecipe> acceleratorRecipes = minecraft.level.getRecipeManager()
                  .getAllRecipesFor(MeknucParticleAcceleratorRecipes.RECIPE_TYPE.get())
                  .stream().map(RecipeHolder::value).toList();
            if (acceleratorRecipes.isEmpty()) {
                Meknuc.LOGGER.warn("No meknuc:particle_accelerator recipes were found, JEI will not show any particle accelerator recipes");
            } else {
                Meknuc.LOGGER.info("Registering {} particle accelerator recipes with JEI", acceleratorRecipes.size());
                registration.addRecipes(MeknucParticleAcceleratorJEICategory.RECIPE_TYPE, acceleratorRecipes);
            }
            List<RecipeHolder<MeknucHighSpeedGasCentrifugeRecipe>> centrifugeRecipes = minecraft.level.getRecipeManager()
                  .getAllRecipesFor(MeknucHighSpeedGasCentrifugeRecipes.RECIPE_TYPE.get());
            if (centrifugeRecipes.isEmpty()) {
                Meknuc.LOGGER.warn("No meknuc:high_speed_gas_centrifuge recipes were found, JEI will not show any high-speed gas centrifuge recipes");
            } else {
                Meknuc.LOGGER.info("Registering {} high-speed gas centrifuge recipes with JEI", centrifugeRecipes.size());
                registration.addRecipes(MeknucHighSpeedGasCentrifugeJEICategory.RECIPE_TYPE, centrifugeRecipes);
            }
            List<RecipeHolder<MeknucBallMillRecipe>> ballMillRecipes = minecraft.level.getRecipeManager()
                  .getAllRecipesFor(MeknucBallMillRecipes.RECIPE_TYPE.get());
            if (ballMillRecipes.isEmpty()) {
                Meknuc.LOGGER.warn("No meknuc:ball_mill recipes were found, JEI will not show any ball mill recipes");
            } else {
                Meknuc.LOGGER.info("Registering {} ball mill recipes with JEI", ballMillRecipes.size());
                registration.addRecipes(MeknucBallMillJEICategory.RECIPE_TYPE, ballMillRecipes);
            }
            MeknucNewMachineJEICategory.registerRecipes(registration, minecraft.level.getRecipeManager());
            List<MeknucFuelRodAssemblyRecipe> assemblyRecipes = minecraft.level.getRecipeManager()
                  .getAllRecipesFor(MeknucFuelRodAssemblyRecipes.RECIPE_TYPE.get())
                  .stream().map(RecipeHolder::value).toList();
            if (assemblyRecipes.isEmpty()) {
                Meknuc.LOGGER.warn("No meknuc:fuel_rod_assembly recipes were found, JEI will not show any fuel rod assembly recipes");
            } else {
                Meknuc.LOGGER.info("Registering {} fuel rod assembly recipes with JEI", assemblyRecipes.size());
                registration.addRecipes(MeknucFuelRodAssemblyJEICategory.RECIPE_TYPE, assemblyRecipes);
            }
        }
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalysts(MeknucPwrFuelCategory.RECIPE_TYPE,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_CASING,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_FUEL_ASSEMBLY,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_CONTROL_ASSEMBLY,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_LOGIC_ADAPTER,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_PORT);
        registration.addRecipeCatalysts(MeknucPwrCoolantCategory.RECIPE_TYPE,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_CASING,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_PORT,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_LOGIC_ADAPTER,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_FUEL_ASSEMBLY,
              MeknucPwrBlocks.PRESSURIZED_WATER_REACTOR_CONTROL_ASSEMBLY);
        registration.addRecipeCatalysts(MeknucSpentFuelPoolCoolingCategory.RECIPE_TYPE,
              MeknucSpentFuelPoolBlocks.SPENT_FUEL_POOL_RADIATION_RESISTANT_CASING,
              MeknucSpentFuelPoolBlocks.SPENT_FUEL_POOL_PORT,
              MeknucSpentFuelPoolBlocks.SPENT_FUEL_POOL_LOGIC_ADAPTER);
        registration.addRecipeCatalysts(MeknucParticleAcceleratorJEICategory.RECIPE_TYPE,
              MeknucParticleAcceleratorBlocks.PARTICLE_ACCELERATOR_CONTROLLER,
              MeknucParticleAcceleratorBlocks.PARTICLE_ACCELERATOR_PORT,
              MeknucParticleAcceleratorBlocks.PARTICLE_ACCELERATOR_RADIATION_RESISTANT_CASING);
        registration.addRecipeCatalysts(MeknucHighSpeedGasCentrifugeJEICategory.RECIPE_TYPE,
              MeknucHighSpeedGasCentrifugeBlocks.HIGH_SPEED_GAS_CENTRIFUGE);
        registration.addRecipeCatalysts(MeknucBallMillJEICategory.RECIPE_TYPE,
              MeknucBallMillBlocks.BALL_MILL);
        registration.addRecipeCatalysts(MeknucFuelRodAssemblyJEICategory.RECIPE_TYPE,
              MeknucFuelRodAssemblyBlocks.FUEL_ROD_ASSEMBLY_MACHINE);
        registration.addRecipeCatalysts(MeknucNewMachineJEICategory.RECIPE_TYPE,
              MeknucNewMachineBlocks.NEW_MACHINE);
    }

    private static ItemStack fuelRodIcon() {
        return MeknucItemFuelRodBase.freshStack(MeknucRodType.URANIUM_235_MOX, 1);
    }
}
