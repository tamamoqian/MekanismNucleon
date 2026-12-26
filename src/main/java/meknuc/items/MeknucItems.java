package meknuc.items;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import meknuc.items.MeknucItemAmericium241Dust;
import meknuc.items.MeknucItemBase;
import meknuc.items.MeknucItemBerylliumClump;
import meknuc.items.MeknucItemBerylliumCrystal;
import meknuc.items.MeknucItemBerylliumDust;
import meknuc.items.MeknucItemBerylliumShard;
import meknuc.items.MeknucItemBoronClump;
import meknuc.items.MeknucItemBoronCrystal;
import meknuc.items.MeknucItemBoronDust;
import meknuc.items.MeknucItemBoronShard;
import meknuc.items.MeknucItemChromiumClump;
import meknuc.items.MeknucItemChromiumCrystal;
import meknuc.items.MeknucItemChromiumDust;
import meknuc.items.MeknucItemChromiumIngot;
import meknuc.items.MeknucItemChromiumShard;
import meknuc.items.MeknucItemCorrosionResistantAlloyIngot;
import meknuc.items.MeknucItemDepletedHotThoriumOxideParticleFuel;
import meknuc.items.MeknucItemDepletedHotUranium235ParticleFuel;
import meknuc.items.MeknucItemDepletedThoriumOxideParticleFuel;
import meknuc.items.MeknucItemDepletedUranium235ParticleFuel;
import meknuc.items.MeknucItemDepletedUraniumAlloyIngot;
import meknuc.items.MeknucItemDirtyBerylliumDust;
import meknuc.items.MeknucItemDirtyBoronDust;
import meknuc.items.MeknucItemDirtyChromiumDust;
import meknuc.items.MeknucItemDirtyThoriumDust;
import meknuc.items.MeknucItemDirtyZirconiumDust;
import meknuc.items.MeknucItemEmptyFuelUnit;
import meknuc.items.MeknucItemEnrichedBeryllium;
import meknuc.items.MeknucItemEnrichedBoron;
import meknuc.items.MeknucItemEnrichedChromium;
import meknuc.items.MeknucItemEnrichedLead;
import meknuc.items.MeknucItemEnrichedUranium;
import meknuc.items.MeknucItemEnrichedUranium238;
import meknuc.items.MeknucItemEnrichedZirconium;
import meknuc.items.MeknucItemFuelRodAssemblyMachine;
import meknuc.items.MeknucItemFuelRodBakingMachine;
import meknuc.items.MeknucItemFuelRodBase;
import meknuc.items.MeknucItemGraphiteIngot;
import meknuc.items.MeknucItemHighStrengthAlloyDust;
import meknuc.items.MeknucItemHighStrengthAlloyIngot;
import meknuc.items.MeknucItemIngotBeryllium;
import meknuc.items.MeknucItemIngotBoron;
import meknuc.items.MeknucItemIngotChrome;
import meknuc.items.MeknucItemIngotThorium;
import meknuc.items.MeknucItemIngotZircon;
import meknuc.items.MeknucItemLeadBasedAlloyIngot;
import meknuc.items.MeknucItemNeptunium237Dust;
import meknuc.items.MeknucItemNeutroniumIngot;
import meknuc.items.MeknucItemOreBeryllium;
import meknuc.items.MeknucItemOreBoron;
import meknuc.items.MeknucItemOreChrome;
import meknuc.items.MeknucItemOreThorium;
import meknuc.items.MeknucItemOreZircon;
import meknuc.items.MeknucItemPlutonium239Dust;
import meknuc.items.MeknucItemPolonium210Dust;
import meknuc.items.MeknucItemPlutonium239FuelPellet;
import meknuc.items.MeknucItemRadiationControlCircuit;
import meknuc.items.MeknucItemUranium235FuelPellet;
import meknuc.items.MeknucItemUranium235OxideFuelPellet;
import meknuc.items.MeknucItemUranium235Plutonium239CarbideFuelPellet;
import meknuc.items.MeknucItemUranium235Plutonium239FuelPellet;
import meknuc.items.MeknucItemUranium235ThoriumFuelPellet;
import meknuc.items.MeknucItemRadiationResistantHighStrengthAlloyIngot;
import meknuc.items.MeknucItemRutheniumDust;
import meknuc.items.MeknucItemStainlessSteelDust;
import meknuc.items.MeknucItemStainlessSteelIngot;
import meknuc.items.MeknucItemThoriumClump;
import meknuc.items.MeknucItemThoriumCrystal;
import meknuc.items.MeknucItemThoriumDust;
import meknuc.items.MeknucItemThoriumOxideParticleFuel;
import meknuc.items.MeknucItemThoriumShard;
import meknuc.items.MeknucItemUranium233Dust;
import meknuc.items.MeknucItemUranium235Dust;
import meknuc.items.MeknucItemUranium235ParticleFuel;
import meknuc.items.MeknucItemUranium238Dust;
import meknuc.items.MeknucItemUnsinteredThoriumOxideParticleFuel;
import meknuc.items.MeknucItemUnsinteredUranium235ParticleFuel;
import meknuc.items.MeknucItemZircaloyIngot;
import meknuc.items.MeknucItemZirconiumClump;
import meknuc.items.MeknucItemZirconiumCrystal;
import meknuc.items.MeknucItemZirconiumDust;
import meknuc.items.MeknucItemZirconiumIngot;
import meknuc.items.MeknucItemZirconiumShard;
import meknuc.Meknuc;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class MeknucItems {

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Meknuc.MOD_ID);
    private static final List<Supplier<ItemStack>> TAB_ITEMS = new ArrayList<>();

    public static final DeferredRegister<DataComponentType<?>> DATA_COMPONENTS = DeferredRegister.create(Registries.DATA_COMPONENT_TYPE, Meknuc.MOD_ID);
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RADIATION =
            DATA_COMPONENTS.register("radiation",     () -> DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<String>> ROD_TYPE =
            DATA_COMPONENTS.register("rod_type", () -> DataComponentType.<String>builder().persistent(Codec.STRING).networkSynchronized(ByteBufCodecs.STRING_UTF8).build());
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<Boolean>> ROD_HOT =
            DATA_COMPONENTS.register("rod_hot", () -> DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build());
    /** 旧版共享燃料棒物品：保留以兼容旧存档/旧配方中已有的组件形式燃料棒，不再放进创造物品栏。 */
    public static final DeferredItem<MeknucItemFuelRodBase> FUEL_ROD = registerNoTab("fuel_rod", () -> new MeknucItemFuelRodBase(new Item.Properties().stacksTo(16)));

    /** 每种燃料棒类型、状态均为独立物品，不再依赖组件的燃料棒物品形式。 */
    public static final Map<MeknucRodType, DeferredItem<MeknucItemFuelRodBase>> FRESH_FUEL_RODS = new EnumMap<>(MeknucRodType.class);
    public static final Map<MeknucRodType, DeferredItem<MeknucItemFuelRodBase>> DEPLETED_FUEL_RODS = new EnumMap<>(MeknucRodType.class);
    public static final Map<MeknucRodType, DeferredItem<MeknucItemFuelRodBase>> HOT_FUEL_RODS = new EnumMap<>(MeknucRodType.class);
    public static final Map<MeknucRodType, DeferredItem<MeknucItemFuelRodBase>> UNSINTERED_FUEL_RODS = new EnumMap<>(MeknucRodType.class);

    static {
        for (MeknucRodType type : MeknucRodType.VALUES) {
            String id = type.id();
            FRESH_FUEL_RODS.put(type, registerNoTab(id, () -> new MeknucItemFuelRodBase(
                  new Item.Properties().stacksTo(16), type, MeknucItemFuelRodBase.State.FRESH)));
            DEPLETED_FUEL_RODS.put(type, registerNoTab(id + "_depleted", () -> new MeknucItemFuelRodBase(
                  new Item.Properties().stacksTo(16), type, MeknucItemFuelRodBase.State.DEPLETED)));
            HOT_FUEL_RODS.put(type, registerNoTab("depleted_hot_" + id, () -> new MeknucItemFuelRodBase(
                  new Item.Properties().stacksTo(16), type, MeknucItemFuelRodBase.State.HOT)));
            UNSINTERED_FUEL_RODS.put(type, registerNoTab("unsintered_" + id, () -> new MeknucItemFuelRodBase(
                  new Item.Properties().stacksTo(16), type, MeknucItemFuelRodBase.State.UNSINTERED)));
        }
    }
    public static final DeferredItem<MeknucItemOreZircon> ZIRCON_ORE_ITEM = register("zircon_ore_item", () -> new MeknucItemOreZircon(new Item.Properties()));
    public static final DeferredItem<MeknucItemIngotZircon> ZIRCON_INGOT = register("zircon_ingot", () -> new MeknucItemIngotZircon(new Item.Properties()));
    public static final DeferredItem<MeknucItemOreThorium> THORIUM_ORE_ITEM = register("thorium_ore_item", () -> new MeknucItemOreThorium(new Item.Properties()));
    public static final DeferredItem<MeknucItemIngotThorium> THORIUM_INGOT = register("thorium_ingot", () -> new MeknucItemIngotThorium(new Item.Properties()));
    public static final DeferredItem<MeknucItemOreBeryllium> BERYLLIUM_ORE_ITEM = register("beryllium_ore_item", () -> new MeknucItemOreBeryllium(new Item.Properties()));
    public static final DeferredItem<MeknucItemIngotBeryllium> BERYLLIUM_INGOT = register("beryllium_ingot", () -> new MeknucItemIngotBeryllium(new Item.Properties()));
    public static final DeferredItem<MeknucItemOreBoron> BORON_ORE_ITEM = register("boron_ore_item", () -> new MeknucItemOreBoron(new Item.Properties()));
    public static final DeferredItem<MeknucItemIngotBoron> BORON_INGOT = register("boron_ingot", () -> new MeknucItemIngotBoron(new Item.Properties()));
    public static final DeferredItem<MeknucItemOreChrome> CHROME_ORE_ITEM = register("chrome_ore_item", () -> new MeknucItemOreChrome(new Item.Properties()));
    public static final DeferredItem<MeknucItemIngotChrome> CHROME_INGOT = register("chrome_ingot", () -> new MeknucItemIngotChrome(new Item.Properties()));
    public static final DeferredItem<MeknucItemEmptyFuelUnit> EMPTY_FUEL_UNIT = register("empty_fuel_unit", () -> new MeknucItemEmptyFuelUnit(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium235ParticleFuel> URANIUM_235_PARTICLE_FUEL = register("uranium_235_particle_fuel", () -> new MeknucItemUranium235ParticleFuel(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MeknucItemUnsinteredUranium235ParticleFuel> UNSINTERED_URANIUM_235_PARTICLE_FUEL = register("unsintered_uranium_235_particle_fuel", () -> new MeknucItemUnsinteredUranium235ParticleFuel(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MeknucItemDepletedUranium235ParticleFuel> DEPLETED_URANIUM_235_PARTICLE_FUEL = register("depleted_uranium_235_particle_fuel", () -> new MeknucItemDepletedUranium235ParticleFuel(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MeknucItemDepletedHotUranium235ParticleFuel> DEPLETED_HOT_URANIUM_235_PARTICLE_FUEL = register("depleted_hot_uranium_235_particle_fuel", () -> new MeknucItemDepletedHotUranium235ParticleFuel(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MeknucItemThoriumOxideParticleFuel> THORIUM_OXIDE_PARTICLE_FUEL = register("thorium_oxide_particle_fuel", () -> new MeknucItemThoriumOxideParticleFuel(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MeknucItemUnsinteredThoriumOxideParticleFuel> UNSINTERED_THORIUM_OXIDE_PARTICLE_FUEL = register("unsintered_thorium_oxide_particle_fuel", () -> new MeknucItemUnsinteredThoriumOxideParticleFuel(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MeknucItemDepletedThoriumOxideParticleFuel> DEPLETED_THORIUM_OXIDE_PARTICLE_FUEL = register("depleted_thorium_oxide_particle_fuel", () -> new MeknucItemDepletedThoriumOxideParticleFuel(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MeknucItemDepletedHotThoriumOxideParticleFuel> DEPLETED_HOT_THORIUM_OXIDE_PARTICLE_FUEL = register("depleted_hot_thorium_oxide_particle_fuel", () -> new MeknucItemDepletedHotThoriumOxideParticleFuel(new Item.Properties().stacksTo(16)));
    public static final DeferredItem<MeknucItemAmericium241Dust> AMERICIUM_241_DUST = register("americium_241_dust",
            () -> new MeknucItemAmericium241Dust(new Item.Properties()));
    public static final DeferredItem<MeknucItemBerylliumClump> BERYLLIUM_CLUMP = register("beryllium_clump",
            () -> new MeknucItemBerylliumClump(new Item.Properties()));
    public static final DeferredItem<MeknucItemBerylliumCrystal> BERYLLIUM_CRYSTAL = register("beryllium_crystal",
            () -> new MeknucItemBerylliumCrystal(new Item.Properties()));
    public static final DeferredItem<MeknucItemBerylliumDust> BERYLLIUM_DUST = register("beryllium_dust",
            () -> new MeknucItemBerylliumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemBerylliumShard> BERYLLIUM_SHARD = register("beryllium_shard",
            () -> new MeknucItemBerylliumShard(new Item.Properties()));
    public static final DeferredItem<MeknucItemBoronClump> BORON_CLUMP = register("boron_clump",
            () -> new MeknucItemBoronClump(new Item.Properties()));
    public static final DeferredItem<MeknucItemBoronCrystal> BORON_CRYSTAL = register("boron_crystal",
            () -> new MeknucItemBoronCrystal(new Item.Properties()));
    public static final DeferredItem<MeknucItemBoronDust> BORON_DUST = register("boron_dust",
            () -> new MeknucItemBoronDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemBoronShard> BORON_SHARD = register("boron_shard",
            () -> new MeknucItemBoronShard(new Item.Properties()));
    public static final DeferredItem<MeknucItemChromiumClump> CHROMIUM_CLUMP = register("chromium_clump",
            () -> new MeknucItemChromiumClump(new Item.Properties()));
    public static final DeferredItem<MeknucItemChromiumCrystal> CHROMIUM_CRYSTAL = register("chromium_crystal",
            () -> new MeknucItemChromiumCrystal(new Item.Properties()));
    public static final DeferredItem<MeknucItemChromiumDust> CHROMIUM_DUST = register("chromium_dust",
            () -> new MeknucItemChromiumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemChromiumIngot> CHROMIUM_INGOT = register("chromium_ingot",
            () -> new MeknucItemChromiumIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemChromiumShard> CHROMIUM_SHARD = register("chromium_shard",
            () -> new MeknucItemChromiumShard(new Item.Properties()));
    public static final DeferredItem<MeknucItemCorrosionResistantAlloyIngot> CORROSION_RESISTANT_ALLOY_INGOT = register("corrosion_resistant_alloy_ingot",
            () -> new MeknucItemCorrosionResistantAlloyIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemDepletedUraniumAlloyIngot> DEPLETED_URANIUM_ALLOY_INGOT = register("depleted_uranium_alloy_ingot",
            () -> new MeknucItemDepletedUraniumAlloyIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemDirtyBerylliumDust> DIRTY_BERYLLIUM_DUST = register("dirty_beryllium_dust",
            () -> new MeknucItemDirtyBerylliumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemDirtyBoronDust> DIRTY_BORON_DUST = register("dirty_boron_dust",
            () -> new MeknucItemDirtyBoronDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemDirtyChromiumDust> DIRTY_CHROMIUM_DUST = register("dirty_chromium_dust",
            () -> new MeknucItemDirtyChromiumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemDirtyThoriumDust> DIRTY_THORIUM_DUST = register("dirty_thorium_dust",
            () -> new MeknucItemDirtyThoriumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemDirtyZirconiumDust> DIRTY_ZIRCONIUM_DUST = register("dirty_zirconium_dust",
            () -> new MeknucItemDirtyZirconiumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemEnrichedBeryllium> ENRICHED_BERYLLIUM = register("enriched_beryllium",
            () -> new MeknucItemEnrichedBeryllium(new Item.Properties()));
    public static final DeferredItem<MeknucItemEnrichedBoron> ENRICHED_BORON = register("enriched_boron",
            () -> new MeknucItemEnrichedBoron(new Item.Properties()));
    public static final DeferredItem<MeknucItemEnrichedChromium> ENRICHED_CHROMIUM = register("enriched_chromium",
            () -> new MeknucItemEnrichedChromium(new Item.Properties()));
    public static final DeferredItem<MeknucItemEnrichedZirconium> ENRICHED_ZIRCONIUM = register("enriched_zirconium",
            () -> new MeknucItemEnrichedZirconium(new Item.Properties()));

    public static final DeferredItem<MeknucItemEnrichedLead> ENRICHED_LEAD = register("enriched_lead",
            () -> new MeknucItemEnrichedLead(new Item.Properties()));

    public static final DeferredItem<MeknucItemEnrichedUranium> ENRICHED_URANIUM = register("enriched_uranium",
            () -> new MeknucItemEnrichedUranium(new Item.Properties()));
    public static final DeferredItem<MeknucItemEnrichedUranium238> ENRICHED_URANIUM_238 = register("enriched_uranium_238",
            () -> new MeknucItemEnrichedUranium238(new Item.Properties()));
    public static final DeferredItem<MeknucItemFuelRodAssemblyMachine> FUEL_ROD_ASSEMBLY_MACHINE = register("fuel_rod_assembly_machine",
            () -> new MeknucItemFuelRodAssemblyMachine(new Item.Properties()));
    public static final DeferredItem<MeknucItemFuelRodBakingMachine> FUEL_ROD_BAKING_MACHINE = register("fuel_rod_baking_machine",
            () -> new MeknucItemFuelRodBakingMachine(new Item.Properties()));
    public static final DeferredItem<MeknucItemGraphiteIngot> GRAPHITE_INGOT = register("graphite_ingot",
            () -> new MeknucItemGraphiteIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemHighStrengthAlloyDust> HIGH_STRENGTH_ALLOY_DUST = register("high_strength_alloy_dust",
            () -> new MeknucItemHighStrengthAlloyDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemHighStrengthAlloyIngot> HIGH_STRENGTH_ALLOY_INGOT = register("high_strength_alloy_ingot",
            () -> new MeknucItemHighStrengthAlloyIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemLeadBasedAlloyIngot> LEAD_BASED_ALLOY_INGOT = register("lead_based_alloy_ingot",
            () -> new MeknucItemLeadBasedAlloyIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemNeutroniumIngot> NEUTRONIUM_INGOT = register("neutronium_ingot",
            () -> new MeknucItemNeutroniumIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemPlutonium239Dust> PLUTONIUM_239_DUST = register("plutonium_239_dust",
            () -> new MeknucItemPlutonium239Dust(new Item.Properties()));
    public static final DeferredItem<MeknucItemPolonium210Dust> POLONIUM_210_DUST = register("polonium_210_dust",
            () -> new MeknucItemPolonium210Dust(new Item.Properties()));
    public static final DeferredItem<MeknucItemNeptunium237Dust> NEPTUNIUM_237_DUST = register("neptunium_237_dust",
            () -> new MeknucItemNeptunium237Dust(new Item.Properties()));
    public static final DeferredItem<MeknucItemPlutonium239FuelPellet> PLUTONIUM_239_FUEL_PELLET = register("plutonium_239_fuel_pellet",
            () -> new MeknucItemPlutonium239FuelPellet(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium235FuelPellet> URANIUM_235_FUEL_PELLET = register("uranium_235_fuel_pellet",
            () -> new MeknucItemUranium235FuelPellet(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium235OxideFuelPellet> URANIUM_235_OXIDE_FUEL_PELLET = register("uranium_235_oxide_fuel_pellet",
            () -> new MeknucItemUranium235OxideFuelPellet(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium235Plutonium239FuelPellet> URANIUM_235_PLUTONIUM_239_FUEL_PELLET = register("uranium_235_plutonium_239_fuel_pellet",
            () -> new MeknucItemUranium235Plutonium239FuelPellet(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium235Plutonium239CarbideFuelPellet> URANIUM_235_PLUTONIUM_239_CARBIDE_FUEL_PELLET = register("uranium_235_plutonium_239_carbide_fuel_pellet",
            () -> new MeknucItemUranium235Plutonium239CarbideFuelPellet(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium235ThoriumFuelPellet> URANIUM_235_THORIUM_FUEL_PELLET = register("uranium_235_thorium_fuel_pellet",
            () -> new MeknucItemUranium235ThoriumFuelPellet(new Item.Properties()));
    public static final DeferredItem<MeknucItemRadiationControlCircuit> RADIATION_CONTROL_CIRCUIT = register("radiation_control_circuit",
            () -> new MeknucItemRadiationControlCircuit(new Item.Properties()));
    public static final DeferredItem<MeknucItemRadiationResistantHighStrengthAlloyIngot> RADIATION_RESISTANT_HIGH_STRENGTH_ALLOY_INGOT = register("radiation_resistant_high_strength_alloy_ingot",
            () -> new MeknucItemRadiationResistantHighStrengthAlloyIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemRutheniumDust> RUTHENIUM_DUST = register("ruthenium_dust",
            () -> new MeknucItemRutheniumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemStainlessSteelDust> STAINLESS_STEEL_DUST = register("stainless_steel_dust",
            () -> new MeknucItemStainlessSteelDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemStainlessSteelIngot> STAINLESS_STEEL_INGOT = register("stainless_steel_ingot",
            () -> new MeknucItemStainlessSteelIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemThoriumClump> THORIUM_CLUMP = register("thorium_clump",
            () -> new MeknucItemThoriumClump(new Item.Properties()));
    public static final DeferredItem<MeknucItemThoriumCrystal> THORIUM_CRYSTAL = register("thorium_crystal",
            () -> new MeknucItemThoriumCrystal(new Item.Properties()));
    public static final DeferredItem<MeknucItemThoriumDust> THORIUM_DUST = register("thorium_dust",
            () -> new MeknucItemThoriumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemThoriumShard> THORIUM_SHARD = register("thorium_shard",
            () -> new MeknucItemThoriumShard(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium233Dust> URANIUM_233_DUST = register("uranium_233_dust",
            () -> new MeknucItemUranium233Dust(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium235Dust> URANIUM_235_DUST = register("uranium_235_dust",
            () -> new MeknucItemUranium235Dust(new Item.Properties()));
    public static final DeferredItem<MeknucItemUranium238Dust> URANIUM_238_DUST = register("uranium_238_dust",
            () -> new MeknucItemUranium238Dust(new Item.Properties()));
    public static final DeferredItem<MeknucItemZircaloyIngot> ZIRCALOY_INGOT = register("zircaloy_ingot",
            () -> new MeknucItemZircaloyIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemZirconiumClump> ZIRCONIUM_CLUMP = register("zirconium_clump",
            () -> new MeknucItemZirconiumClump(new Item.Properties()));
    public static final DeferredItem<MeknucItemZirconiumCrystal> ZIRCONIUM_CRYSTAL = register("zirconium_crystal",
            () -> new MeknucItemZirconiumCrystal(new Item.Properties()));
    public static final DeferredItem<MeknucItemZirconiumDust> ZIRCONIUM_DUST = register("zirconium_dust",
            () -> new MeknucItemZirconiumDust(new Item.Properties()));
    public static final DeferredItem<MeknucItemZirconiumIngot> ZIRCONIUM_INGOT = register("zirconium_ingot",
            () -> new MeknucItemZirconiumIngot(new Item.Properties()));
    public static final DeferredItem<MeknucItemZirconiumShard> ZIRCONIUM_SHARD = register("zirconium_shard",
            () -> new MeknucItemZirconiumShard(new Item.Properties()));

    private static <T extends MeknucItemBase> DeferredItem<T> register(String name, Supplier<T> supplier) {
        return register(name, supplier, true);
    }

    private static <T extends MeknucItemBase> DeferredItem<T> registerNoTab(String name, Supplier<T> supplier) {
        return register(name, supplier, false);
    }

    private static <T extends MeknucItemBase> DeferredItem<T> register(String name, Supplier<T> supplier, boolean addToTab) {
        DeferredItem<T> deferred = ITEMS.register(name, supplier);
        if (addToTab) {
            TAB_ITEMS.add(() -> deferred.get().getDefaultInstance());
        }
        return deferred;
    }

    public static void addTabItems(CreativeModeTab.Output output) {
        TAB_ITEMS.forEach(supplier -> output.accept(supplier.get()));
        MeknucItemFuelRodBase.appendTabVariants(output);
    }
}
