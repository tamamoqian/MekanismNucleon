package meknuc.chemicals;

import mekanism.api.chemical.Chemical;
import mekanism.api.chemical.ChemicalBuilder;
import mekanism.common.registration.impl.ChemicalDeferredRegister;
import mekanism.common.registration.impl.DeferredChemical;
import mekanism.common.util.ChemicalUtil;
import meknuc.Meknuc;
import net.minecraft.resources.ResourceLocation;

public class MeknucChemicals {

    public static final ChemicalDeferredRegister CHEMICALS = new ChemicalDeferredRegister(Meknuc.MOD_ID);

    private static final ResourceLocation WATER_TEXTURE = ResourceLocation.fromNamespaceAndPath("mekanism", "liquid/liquid");
    private static final ResourceLocation STEAM_TEXTURE = ResourceLocation.fromNamespaceAndPath("mekanism", "liquid/steam");

    private static final int SUBCRITICAL_HEAVY_WATER_COLOR = 0xFF0D1455;

    public static final DeferredChemical<Chemical> SUBCRITICAL_HEAVY_WATER = CHEMICALS.register("subcritical_heavy_water",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.STEAM_TEXTURE)
                    .tint(SUBCRITICAL_HEAVY_WATER_COLOR), SUBCRITICAL_HEAVY_WATER_COLOR));

    public static final DeferredChemical<Chemical> BORATED_LIGHT_WATER = CHEMICALS.register("borated_light_water",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF3E7FA8), 0xFF3E7FA8));

    public static final DeferredChemical<Chemical> PRESSURIZED_BORATED_LIGHT_WATER = CHEMICALS.register("pressurized_borated_light_water",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF2A5F86), 0xFF2A5F86));

    public static final DeferredChemical<Chemical> AMERICIUM_241 = CHEMICALS.register("americium_241",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF435974), 0xFF435974));

    public static final DeferredChemical<Chemical> TECHNETIUM_99 = CHEMICALS.register("technetium_99",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF99A2A8), 0xFF99A2A8));

    public static final DeferredChemical<Chemical> STRONTIUM_90 = CHEMICALS.register("strontium_90",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF706641), 0xFF706641));

    public static final DeferredChemical<Chemical> NITRIC_ACID = CHEMICALS.register("nitric_acid",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFFE6DE9E), 0xFFE6DE9E));

    /** 乏铀-235燃料废液：颜色取自铀-235燃料芯块材质。 */
    public static final DeferredChemical<Chemical> DEPLETED_URANIUM_235_FUEL_WASTE_LIQUID =
          CHEMICALS.register("depleted_uranium_235_fuel_waste_liquid",
                () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                      .tint(0xFF228C47), 0xFF228C47));

    /** 乏铀-235钍燃料废液：颜色取自铀-235钍混合燃料芯块材质。 */
    public static final DeferredChemical<Chemical> DEPLETED_URANIUM_235_THORIUM_FUEL_WASTE_LIQUID =
          CHEMICALS.register("depleted_uranium_235_thorium_fuel_waste_liquid",
                () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                      .tint(0xFF187639), 0xFF187639));

    /** 乏铀-235钚-239燃料废液：颜色取自铀-235钚-239混合燃料芯块材质。 */
    public static final DeferredChemical<Chemical> DEPLETED_URANIUM_235_PLUTONIUM_239_FUEL_WASTE_LIQUID =
          CHEMICALS.register("depleted_uranium_235_plutonium_239_fuel_waste_liquid",
                () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                      .tint(0xFF438F54), 0xFF438F54));

    /** 乏钍-铀-钚燃料废液：颜色取钍/铀/钚相关燃料材质平均色。 */
    public static final DeferredChemical<Chemical> DEPLETED_THORIUM_URANIUM_PLUTONIUM_FUEL_WASTE_LIQUID =
          CHEMICALS.register("depleted_thorium_uranium_plutonium_fuel_waste_liquid",
                () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                      .tint(0xFF447842), 0xFF447842));

    /** 裂变剩余物：独立放射性化学品。 */
    public static final DeferredChemical<Chemical> FISSION_RESIDUE = CHEMICALS.register("fission_residue",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                .tint(0xFF3C4B3A), 0xFF3C4B3A));

    /** 铯-137：深红色放射性化学品。 */
    public static final DeferredChemical<Chemical> CESIUM_137 = CHEMICALS.register("cesium_137",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                .tint(0xFF8B0000), 0xFF8B0000));

    /** 钍-232：颜色取自钍粉材质平均色。 */
    public static final DeferredChemical<Chemical> THORIUM_232 = CHEMICALS.register("thorium_232",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                .tint(0xFF3B763D), 0xFF3B763D));

    /** 铀-233：颜色取自铀-233粉材质平均色。 */
    public static final DeferredChemical<Chemical> URANIUM_233 = CHEMICALS.register("uranium_233",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                .tint(0xFF44A45D), 0xFF44A45D));

    /** 镎-237：深蓝色放射性化学品。 */
    public static final DeferredChemical<Chemical> NEPTUNIUM_237 = CHEMICALS.register("neptunium_237",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                .tint(0xFF0B1D5E), 0xFF0B1D5E));

    public static final DeferredChemical<Chemical> ASTATINE_210 = CHEMICALS.register("astatine_210",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF5B3281), 0xFF5B3281));

    public static final DeferredChemical<Chemical> BOILING_FLUORIDE_SALT_URANIUM_235_FISSION_FUEL = CHEMICALS.register("boiling_fluoride_salt_uranium_235_fission_fuel",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF717060), 0xFF717060));

    public static final DeferredChemical<Chemical> BOILING_FLUORIDE_SALT_URANIUM_233_FISSION_FUEL = CHEMICALS.register("boiling_fluoride_salt_uranium_233_fission_fuel",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF797866), 0xFF797866));

    public static final DeferredChemical<Chemical> LIQUID_FLUORIDE_SALT_URANIUM_235_FISSION_FUEL = CHEMICALS.register("liquid_fluoride_salt_uranium_235_fission_fuel",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF5E5C4F), 0xFF5E5C4F));

    public static final DeferredChemical<Chemical> LIQUID_FLUORIDE_SALT_URANIUM_233_FISSION_FUEL = CHEMICALS.register("liquid_fluoride_salt_uranium_233_fission_fuel",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF6A6859), 0xFF6A6859));

    public static final DeferredChemical<Chemical> DEPLETED_LIQUID_FLUORIDE_SALT_URANIUM_233_FISSION_FUEL = CHEMICALS.register("depleted_liquid_fluoride_salt_uranium_233_fission_fuel",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF424137), 0xFF424137));

    public static final DeferredChemical<Chemical> DEPLETED_LIQUID_FLUORIDE_SALT_URANIUM_235_FISSION_FUEL = CHEMICALS.register("depleted_liquid_fluoride_salt_uranium_235_fission_fuel",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF49483D), 0xFF49483D));

    public static final DeferredChemical<Chemical> URANYL_NITRATE_FISSION_RESIDUE_MIXTURE = CHEMICALS.register("uranyl_nitrate_fission_residue_mixture",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF3C4B3A), 0xFF3C4B3A));

    public static final DeferredChemical<Chemical> THORIUM_URANIUM_NITRATE_FISSION_RESIDUE_MIXTURE = CHEMICALS.register("thorium_uranium_nitrate_fission_residue_mixture",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF232D22), 0xFF232D22));

    public static final DeferredChemical<Chemical> URANIUM_PLUTONIUM_NITRATE_FISSION_RESIDUE_MIXTURE = CHEMICALS.register("uranium_plutonium_nitrate_fission_residue_mixture",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF334F4E), 0xFF334F4E));

    public static final DeferredChemical<Chemical> THORIUM_URANIUM_PLUTONIUM_NITRATE_FISSION_RESIDUE_MIXTURE = CHEMICALS.register("thorium_uranium_plutonium_nitrate_fission_residue_mixture",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF294140), 0xFF294140));

    public static final DeferredChemical<Chemical> THORIUM_NITRATE_FISSION_RESIDUE_BREEDER_URANIUM_PLUTONIUM_MIXTURE = CHEMICALS.register("thorium_nitrate_fission_residue_breeder_uranium_plutonium_mixture",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF0A0E0E), 0xFF0A0E0E));

    public static final DeferredChemical<Chemical> NEUTRON_BEAM = CHEMICALS.register("neutron_beam",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF4D6C6C), 0xFF4D6C6C));

    /** 热质子等离子体：粒子加速模式使用的质子束（红色配色）。 */
    public static final DeferredChemical<Chemical> HOT_PROTON_PLASMA = CHEMICALS.register("hot_proton_plasma",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFFFF2D2D), 0xFFFF2D2D));

    /** 热中子等离子体：粒子加速模式使用的中子束（黑色配色）。 */
    public static final DeferredChemical<Chemical> HOT_NEUTRON_PLASMA = CHEMICALS.register("hot_neutron_plasma",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF111111), 0xFF111111));

    public static final DeferredChemical<Chemical> BORON = CHEMICALS.registerInfuse("boron", 0xFFA4A3A9);

    public static final DeferredChemical<Chemical> BERYLLIUM = CHEMICALS.registerInfuse("beryllium", 0xFF6EA125);

    public static final DeferredChemical<Chemical> CHROMIUM = CHEMICALS.registerInfuse("chromium", 0xFFBC9F55);

    public static final DeferredChemical<Chemical> ZIRCONIUM = CHEMICALS.registerInfuse("zirconium", 0xFF824680);

    public static final DeferredChemical<Chemical> LEAD = CHEMICALS.registerInfuse("lead", 0xFF798988);

    public static final DeferredChemical<Chemical> URANIUM = CHEMICALS.registerInfuse("uranium", 0xFF97C597);

    public static final DeferredChemical<Chemical> URANIUM_238 = CHEMICALS.registerInfuse("uranium_238", 0xFF25AE57);

    /** 铀-235浓缩气：气态化学品，颜色取自铀-235粉材质平均色。 */
    public static final DeferredChemical<Chemical> URANIUM_235_CONCENTRATED_GAS = CHEMICALS.register("uranium_235_concentrated_gas",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF27904D), 0xFF27904D));

    /** 铀-238浓缩气：气态化学品，颜色取自铀-238粉材质平均色。 */
    public static final DeferredChemical<Chemical> URANIUM_238_CONCENTRATED_GAS = CHEMICALS.register("uranium_238_concentrated_gas",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF24783C), 0xFF24783C));


    public static final DeferredChemical<Chemical> DIRTY_BERYLLIUM = CHEMICALS.register("dirty_beryllium",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF6EA125), 0xFF6EA125));

    public static final DeferredChemical<Chemical> CLEAN_BERYLLIUM = CHEMICALS.register("clean_beryllium",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFFA1C271), 0xFFA1C271));

    public static final DeferredChemical<Chemical> DIRTY_BORON = CHEMICALS.register("dirty_boron",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFFA4A3A9), 0xFFA4A3A9));

    public static final DeferredChemical<Chemical> CLEAN_BORON = CHEMICALS.register("clean_boron",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFFC4C3C7), 0xFFC4C3C7));

    public static final DeferredChemical<Chemical> DIRTY_CHROMIUM = CHEMICALS.register("dirty_chromium",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFFBC9F55), 0xFFBC9F55));

    public static final DeferredChemical<Chemical> CLEAN_CHROMIUM = CHEMICALS.register("clean_chromium",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFFD3C191), 0xFFD3C191));

    public static final DeferredChemical<Chemical> DIRTY_THORIUM = CHEMICALS.register("dirty_thorium",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF395D52), 0xFF395D52));

    public static final DeferredChemical<Chemical> CLEAN_THORIUM = CHEMICALS.register("clean_thorium",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF7E968F), 0xFF7E968F));

    public static final DeferredChemical<Chemical> DIRTY_ZIRCONIUM = CHEMICALS.register("dirty_zirconium",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFF824680), 0xFF824680));

    public static final DeferredChemical<Chemical> CLEAN_ZIRCONIUM = CHEMICALS.register("clean_zirconium",
          () -> ChemicalUtil.chemical(ChemicalBuilder.builder(MeknucChemicals.WATER_TEXTURE)
                    .tint(0xFFAE87AC), 0xFFAE87AC));



    private MeknucChemicals() {
    }
}
