package meknuc.particle;

import mekanism.common.lib.multiblock.MultiblockCache;
import mekanism.common.lib.multiblock.MultiblockCache.RejectContents;
import mekanism.common.util.NBTUtils;
import meknuc.Meknuc;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup.Provider;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;

/**
 * 粒子加速器的多方块缓存：除默认的能量 / 化学品 / 物品外，
 * 还保存自动检测到的配方、工作模式、进度与状态，拆装结构时不会丢失。
 */
public class MeknucParticleAcceleratorCache extends MultiblockCache<MeknucParticleAcceleratorMultiblockData> {

    private static final String[] LEGACY_RECIPE_IDS = {
          "uranium_233_to_uranium_235",
          "uranium_238_to_plutonium_239",
          "enriched_carbon_to_diamond",
          "plutonium_239_to_americium_241",
          "lead_to_polonium_210",
          "thorium_to_ruthenium",
          "tin_to_iron",
          "polonium_to_antimatter_pellet",
          "hydrogen_to_hot_proton_plasma",
          "uranium_238_to_hot_neutron_plasma"
    };

    private String activeRecipe = "";
    private int mode = MeknucParticleAcceleratorRecipes.MODE_ACCELERATION;
    private int progressTicks;
    private int recipeDuration;
    private double activeEnergyPerTick;
    private int status;

    @Override
    public void merge(MultiblockCache<MeknucParticleAcceleratorMultiblockData> mergeCache, RejectContents rejectContents) {
        super.merge(mergeCache, rejectContents);
        MeknucParticleAcceleratorCache other = (MeknucParticleAcceleratorCache) mergeCache;
        if (activeRecipe.isEmpty()) {
            activeRecipe = other.activeRecipe;
        }
        if (mode == MeknucParticleAcceleratorRecipes.MODE_ACCELERATION) {
            mode = other.mode;
        }
        progressTicks = Math.max(progressTicks, other.progressTicks);
        recipeDuration = Math.max(recipeDuration, other.recipeDuration);
        activeEnergyPerTick = Math.max(activeEnergyPerTick, other.activeEnergyPerTick);
        if (status == MeknucParticleAcceleratorConstants.STATUS_IDLE) {
            status = other.status;
        }
    }

    @Override
    public void apply(Provider provider, MeknucParticleAcceleratorMultiblockData data) {
        if (getChemicalTanks(null).size() != data.getChemicalTanks((Direction) null).size()) {
            getChemicalTanks(null).clear();
        }
        if (getInventorySlots(null).size() != data.getInventorySlots((Direction) null).size()) {
            getInventorySlots(null).clear();
        }
        super.apply(provider, data);
        data.restoreState(activeRecipe.isEmpty() ? null : ResourceLocation.tryParse(activeRecipe),
              progressTicks, recipeDuration, activeEnergyPerTick, status, mode);
    }

    @Override
    public void sync(MeknucParticleAcceleratorMultiblockData data) {
        if (getChemicalTanks(null).size() != data.getChemicalTanks((Direction) null).size()) {
            getChemicalTanks(null).clear();
        }
        if (getInventorySlots(null).size() != data.getInventorySlots((Direction) null).size()) {
            getInventorySlots(null).clear();
        }
        super.sync(data);
        activeRecipe = data.getActiveRecipeId() == null ? "" : data.getActiveRecipeId().toString();
        mode = data.getMode();
        progressTicks = data.getProgressTicks();
        recipeDuration = data.getRecipeDuration();
        activeEnergyPerTick = data.getActiveEnergyPerTick();
        status = data.getStatus();
    }

    @Override
    public void load(Provider provider, CompoundTag nbtTags) {
        super.load(provider, nbtTags);
        if (nbtTags.contains("active_recipe_id")) {
            activeRecipe = nbtTags.getString("active_recipe_id");
        } else {
            int legacyIndex = nbtTags.contains("active_recipe")
                  ? nbtTags.getInt("active_recipe") : nbtTags.getInt("selected_recipe");
            if (legacyIndex >= 0 && legacyIndex < LEGACY_RECIPE_IDS.length) {
                activeRecipe = Meknuc.MOD_ID + ":particle_accelerator/" + LEGACY_RECIPE_IDS[legacyIndex];
            }
        }
        NBTUtils.setIntIfPresent(nbtTags, "mode", value -> mode = value);
        NBTUtils.setIntIfPresent(nbtTags, "progress_ticks", value -> progressTicks = value);
        NBTUtils.setIntIfPresent(nbtTags, "recipe_duration", value -> recipeDuration = value);
        NBTUtils.setDoubleIfPresent(nbtTags, "active_energy_per_tick", value -> activeEnergyPerTick = value);
        NBTUtils.setIntIfPresent(nbtTags, "status", value -> status = value);
    }

    @Override
    public void save(Provider provider, CompoundTag nbtTags) {
        super.save(provider, nbtTags);
        nbtTags.putString("active_recipe_id", activeRecipe);
        nbtTags.putInt("mode", mode);
        nbtTags.putInt("progress_ticks", progressTicks);
        nbtTags.putInt("recipe_duration", recipeDuration);
        nbtTags.putDouble("active_energy_per_tick", activeEnergyPerTick);
        nbtTags.putInt("status", status);
    }
}
