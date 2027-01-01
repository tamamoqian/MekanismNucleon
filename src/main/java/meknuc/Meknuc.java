package meknuc;

import meknuc.blocks.MeknucBlock;
import meknuc.blocks.MeknucBlockTileEntityTypes;
import meknuc.blocks.MeknucFbrBlocks;
import meknuc.blocks.MeknucWasteStorageBlocks;
import meknuc.fuelassembly.MeknucFuelRodAssemblyBlocks;
import meknuc.fuelassembly.MeknucFuelRodAssemblyContainerTypes;
import meknuc.fuelassembly.MeknucFuelRodAssemblyRecipes;
import meknuc.fuelassembly.MeknucFuelRodAssemblyTileEntityTypes;
import meknuc.chemicals.MeknucChemicals;
import meknuc.ballmill.MeknucBallMillBlocks;
import meknuc.ballmill.MeknucBallMillContainerTypes;
import meknuc.ballmill.MeknucBallMillRecipes;
import meknuc.ballmill.MeknucBallMillTileEntityTypes;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeBlocks;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeContainerTypes;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeRecipes;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeTileEntityTypes;
import meknuc.display.MeknucDisplayBlocks;
import meknuc.display.MeknucDisplayTileEntityTypes;
import meknuc.items.MeknucItems;
import meknuc.newmachine.MeknucNewMachineBlocks;
import meknuc.newmachine.MeknucNewMachineContainerTypes;
import meknuc.newmachine.MeknucNewMachineRecipes;
import meknuc.newmachine.MeknucNewMachineTileEntityTypes;
import meknuc.menu.MeknucMenuTypes;
import meknuc.modules.MeknucModules;
import meknuc.modules.MeknucSuitModuleEvents;
import meknuc.particle.MeknucParticleAcceleratorBlocks;
import meknuc.particle.MeknucParticleAcceleratorContainerTypes;
import meknuc.particle.MeknucParticleAcceleratorMultiblock;
import meknuc.particle.MeknucParticleAcceleratorRecipes;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeSounds;
import meknuc.fuelassembly.MeknucFuelRodAssemblySounds;
import meknuc.particle.MeknucParticleAcceleratorSounds;
import meknuc.particle.MeknucParticleAcceleratorTileEntityTypes;
import meknuc.radiation.MeknucRadiationEvents;
import meknuc.reactor.MeknucBwrBlocks;
import meknuc.reactor.MeknucBwrContainerTypes;
import meknuc.reactor.MeknucBwrMultiblock;
import meknuc.reactor.MeknucBwrTileEntityTypes;
import meknuc.reactor.MeknucFbrContainerTypes;
import meknuc.reactor.MeknucFbrMultiblock;
import meknuc.reactor.MeknucFbrTestStructure;
import meknuc.reactor.MeknucFbrTileEntityTypes;
import meknuc.reactor.MeknucPwrBlocks;
import meknuc.reactor.MeknucPwrContainerTypes;
import meknuc.reactor.MeknucPwrMultiblock;
import meknuc.reactor.MeknucPwrSounds;
import meknuc.reactor.MeknucPwrTileEntityTypes;
import meknuc.reactor.MeknucReactorComponents;
import meknuc.reactor.MeknucReactorLogicPacket;
import meknuc.reactor.MeknucReactorOpenGuiPacket;
import meknuc.reactor.htgr.MeknucHtgrBlocks;
import meknuc.reactor.htgr.MeknucHtgrTileEntityTypes;
import meknuc.reactor.hwr.MeknucHwrBlocks;
import meknuc.reactor.hwr.MeknucHwrTileEntityTypes;
import meknuc.reactor.molten.MeknucMoltenSaltReactorBlocks;
import meknuc.reactor.molten.MeknucMoltenSaltReactorTileEntityTypes;
import meknuc.reactor.spentpool.MeknucSpentFuelPoolBlocks;
import meknuc.reactor.spentpool.MeknucSpentFuelPoolContainerTypes;
import meknuc.reactor.spentpool.MeknucSpentFuelPoolMultiblock;
import meknuc.reactor.spentpool.MeknucSpentFuelPoolSounds;
import meknuc.reactor.spentpool.MeknucSpentFuelPoolTileEntityTypes;
import meknuc.turbine.MeknucTurbineBlocks;
import meknuc.turbine.MeknucTurbineMultiblock;
import meknuc.turbine.MeknucTurbineTileEntityTypes;
import meknuc.wastestorage.MeknucWasteStorageContainerTypes;
import meknuc.wastestorage.MeknucWasteStorageMultiblock;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartingEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Meknuc.MOD_ID)
public class Meknuc {
    public static final String MOD_ID = "meknuc";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MEKNUC_TAB = CREATIVE_MODE_TABS.register("meknuc_tab", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.meknuc"))
            .withTabsBefore(CreativeModeTabs.COMBAT)
            .icon(() -> MeknucItems.BERYLLIUM_INGOT.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                MeknucItems.addTabItems(output);
                MeknucModules.addTabItems(output);
                MeknucBlock.addTabBlocks(output);
                MeknucPwrBlocks.addTabBlocks(output);
                MeknucBwrBlocks.addTabBlocks(output);
                MeknucHwrBlocks.addTabBlocks(output);
                MeknucSpentFuelPoolBlocks.addTabBlocks(output);
                MeknucFbrBlocks.addTabBlocks(output);
                MeknucHtgrBlocks.addTabBlocks(output);
                MeknucParticleAcceleratorBlocks.addTabBlocks(output);
                MeknucMoltenSaltReactorBlocks.addTabBlocks(output);
                MeknucWasteStorageBlocks.addTabBlocks(output);
                MeknucTurbineBlocks.addTabBlocks(output);
                MeknucHighSpeedGasCentrifugeBlocks.addTabBlocks(output);
                MeknucBallMillBlocks.addTabBlocks(output);
                MeknucFuelRodAssemblyBlocks.addTabBlocks(output);
                MeknucNewMachineBlocks.addTabBlocks(output);
                MeknucDisplayBlocks.addTabBlocks(output);
            }).build());

    public Meknuc(IEventBus modEventBus, ModContainer modContainer) {
        modEventBus.addListener(this::registerPayloads);

        MeknucPwrMultiblock.initialize();
        MeknucBwrMultiblock.initialize();
        MeknucFbrMultiblock.initialize();
        MeknucSpentFuelPoolMultiblock.initialize();
        MeknucWasteStorageMultiblock.initialize();
        MeknucParticleAcceleratorMultiblock.initialize();
        MeknucTurbineMultiblock.initialize();
        MeknucBlock.BLOCKS.register(modEventBus);
        MeknucHwrBlocks.BLOCKS.register(modEventBus);
        MeknucSpentFuelPoolBlocks.BLOCKS.register(modEventBus);
        MeknucFbrBlocks.BLOCKS.register(modEventBus);
        MeknucHtgrBlocks.BLOCKS.register(modEventBus);
        MeknucParticleAcceleratorBlocks.BLOCKS.register(modEventBus);
        MeknucMoltenSaltReactorBlocks.BLOCKS.register(modEventBus);
        MeknucWasteStorageBlocks.BLOCKS.register(modEventBus);
        MeknucTurbineBlocks.BLOCKS.register(modEventBus);
        MeknucItems.ITEMS.register(modEventBus);
        MeknucItems.DATA_COMPONENTS.register(modEventBus);
        MeknucReactorComponents.DATA_COMPONENTS.register(modEventBus);
        MeknucModules.MODULES.register(modEventBus);
        MeknucPwrBlocks.BLOCKS.register(modEventBus);
        MeknucBwrBlocks.BLOCKS.register(modEventBus);
        MeknucChemicals.CHEMICALS.register(modEventBus);
        MeknucPwrTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucPwrContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucFbrContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucBwrTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucFbrTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucBwrContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucBlockTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucHwrTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucHtgrTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucMoltenSaltReactorTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucSpentFuelPoolTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucParticleAcceleratorTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucTurbineTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucHighSpeedGasCentrifugeBlocks.BLOCKS.register(modEventBus);
        MeknucHighSpeedGasCentrifugeTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucHighSpeedGasCentrifugeContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucHighSpeedGasCentrifugeRecipes.RECIPE_TYPES.register(modEventBus);
        MeknucHighSpeedGasCentrifugeRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        MeknucBallMillBlocks.BLOCKS.register(modEventBus);
        MeknucBallMillTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucBallMillContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucBallMillRecipes.RECIPE_TYPES.register(modEventBus);
        MeknucBallMillRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        MeknucFuelRodAssemblyBlocks.BLOCKS.register(modEventBus);
        MeknucFuelRodAssemblyTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucFuelRodAssemblyContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucFuelRodAssemblyRecipes.RECIPE_TYPES.register(modEventBus);
        MeknucFuelRodAssemblyRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        MeknucNewMachineBlocks.BLOCKS.register(modEventBus);
        MeknucNewMachineTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucNewMachineContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucNewMachineRecipes.RECIPE_TYPES.register(modEventBus);
        MeknucNewMachineRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        MeknucDisplayBlocks.BLOCKS.register(modEventBus);
        MeknucDisplayTileEntityTypes.TILE_ENTITY_TYPES.register(modEventBus);
        MeknucMenuTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucSpentFuelPoolContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucWasteStorageContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucSpentFuelPoolSounds.SOUND_EVENTS.register(modEventBus);
        MeknucPwrSounds.SOUND_EVENTS.register(modEventBus);
        MeknucParticleAcceleratorSounds.SOUND_EVENTS.register(modEventBus);
        MeknucHighSpeedGasCentrifugeSounds.SOUND_EVENTS.register(modEventBus);
        MeknucFuelRodAssemblySounds.SOUND_EVENTS.register(modEventBus);
        MeknucParticleAcceleratorContainerTypes.CONTAINER_TYPES.register(modEventBus);
        MeknucParticleAcceleratorRecipes.RECIPE_TYPES.register(modEventBus);
        MeknucParticleAcceleratorRecipes.RECIPE_SERIALIZERS.register(modEventBus);
        CREATIVE_MODE_TABS.register(modEventBus);

        NeoForge.EVENT_BUS.register(this);
        NeoForge.EVENT_BUS.register(MeknucFbrTestStructure.class);
        NeoForge.EVENT_BUS.register(new MeknucSuitModuleEvents());
        NeoForge.EVENT_BUS.register(new MeknucRadiationEvents());
        MeknucModules.sendIMC();

        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
    }

    private void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("2");
        registrar.playToServer(MeknucReactorLogicPacket.TYPE, MeknucReactorLogicPacket.STREAM_CODEC,
              MeknucReactorLogicPacket::handle);
        registrar.playToServer(MeknucReactorOpenGuiPacket.TYPE, MeknucReactorOpenGuiPacket.STREAM_CODEC,
              MeknucReactorOpenGuiPacket::handle);
    }

    @SubscribeEvent
    public void onServerStarting(ServerStartingEvent event) {
        initializeFtbUltimineCompat(event.getServer());
    }

    /**
     * FTB Ultimine 只在 Architectury 的 SERVER_BEFORE_START 事件中初始化 cachedDataMap。
     * 该事件在部分 NeoForge/Architectury 组合下可能没有送达，导致玩家 tick 时 NPE。
     * 在 NeoForge 的 ServerStartingEvent 中补做一次初始化，不影响正常已初始化的情况。
     */
    private static void initializeFtbUltimineCompat(net.minecraft.server.MinecraftServer server) {
        try {
            Class<?> clazz = Class.forName("dev.ftb.mods.ftbultimine.FTBUltimine");
            Object instance = clazz.getMethod("getInstance").invoke(null);
            if (instance == null) return;
            java.lang.reflect.Field mapField = clazz.getDeclaredField("cachedDataMap");
            mapField.setAccessible(true);
            if (mapField.get(instance) == null) {
                java.lang.reflect.Method start = clazz.getDeclaredMethod("serverStarting", net.minecraft.server.MinecraftServer.class);
                start.setAccessible(true);
                start.invoke(instance, server);
                LOGGER.info("Initialized FTB Ultimine server data through Meknuc compatibility hook");
            }
        } catch (ClassNotFoundException ignored) {
            // FTB Ultimine 未安装
        } catch (Throwable throwable) {
            LOGGER.warn("Could not initialize FTB Ultimine compatibility hook", throwable);
        }
    }
}
