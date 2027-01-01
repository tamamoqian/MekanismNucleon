package meknuc.client;

import mekanism.client.ClientRegistrationUtil;
import meknuc.Meknuc;
import meknuc.ballmill.MeknucBallMillContainerTypes;
import meknuc.client.gui.MeknucGuiRTG;
import meknuc.client.gui.MeknucNewMachineGui;
import meknuc.items.MeknucItemFuelRodBase;
import meknuc.items.MeknucItems;
import meknuc.menu.MeknucMenuTypes;
import meknuc.newmachine.MeknucNewMachineContainerTypes;
import meknuc.client.gui.MeknucBallMillGui;
import meknuc.fuelassembly.MeknucFuelRodAssemblyContainerTypes;
import meknuc.client.gui.MeknucFuelRodAssemblyGui;
import meknuc.centrifuge.MeknucHighSpeedGasCentrifugeContainerTypes;
import meknuc.client.gui.MeknucBwrGui;
import meknuc.client.gui.MeknucBwrLogicAdapterGui;
import meknuc.client.gui.MeknucBwrStatsGui;
import meknuc.client.gui.MeknucParticleAcceleratorGui;
import meknuc.client.gui.MeknucFbrGui;
import meknuc.client.gui.MeknucHighSpeedGasCentrifugeGui;
import meknuc.client.gui.MeknucPwrGui;
import meknuc.client.gui.MeknucPwrLogicAdapterGui;
import meknuc.client.gui.MeknucPwrStatsGui;
import meknuc.client.gui.MeknucSpentFuelPoolGui;
import meknuc.client.gui.MeknucWasteStorageGui;
import meknuc.client.render.MeknucDisplayRenderer;
import meknuc.display.MeknucDisplayTileEntityTypes;
import meknuc.particle.MeknucParticleAcceleratorContainerTypes;
import meknuc.proxy.IClientRegister;
import meknuc.reactor.MeknucBwrContainerTypes;
import meknuc.reactor.MeknucFbrContainerTypes;
import meknuc.reactor.MeknucPwrContainerTypes;
import meknuc.reactor.spentpool.MeknucSpentFuelPoolContainerTypes;
import meknuc.wastestorage.MeknucWasteStorageContainerTypes;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = Meknuc.MOD_ID, value = Dist.CLIENT)
public class MeknucClientRegistration {

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(IClientRegister::registerAllClients);
        event.enqueueWork(() -> ItemProperties.register(MeknucItems.FUEL_ROD.get(),
              ResourceLocation.fromNamespaceAndPath(Meknuc.MOD_ID, "rod_variant"),
              (stack, level, entity, seed) -> MeknucItemFuelRodBase.variantValue(stack)));
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        ClientRegistrationUtil.bindTileEntityRenderer(event, MeknucDisplayRenderer::new,
              MeknucDisplayTileEntityTypes.DISPLAY_SCREEN);
    }

    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(MeknucMenuTypes.RTG.get(), MeknucGuiRTG::new);
        ClientRegistrationUtil.registerScreen(event, MeknucPwrContainerTypes.PRESSURIZED_WATER_REACTOR,
              MeknucPwrGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucFbrContainerTypes.FAST_BREEDER_REACTOR,
              MeknucFbrGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucPwrContainerTypes.PRESSURIZED_WATER_REACTOR_STATS,
              MeknucPwrStatsGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucPwrContainerTypes.PRESSURIZED_WATER_REACTOR_LOGIC_ADAPTER,
              MeknucPwrLogicAdapterGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucBwrContainerTypes.BOILING_WATER_REACTOR,
              MeknucBwrGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucBwrContainerTypes.BOILING_WATER_REACTOR_STATS,
              MeknucBwrStatsGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucBwrContainerTypes.BOILING_WATER_REACTOR_LOGIC_ADAPTER,
              MeknucBwrLogicAdapterGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucSpentFuelPoolContainerTypes.SPENT_FUEL_POOL,
              MeknucSpentFuelPoolGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucWasteStorageContainerTypes.WASTE_STORAGE,
              MeknucWasteStorageGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucParticleAcceleratorContainerTypes.PARTICLE_ACCELERATOR,
              MeknucParticleAcceleratorGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucHighSpeedGasCentrifugeContainerTypes.HIGH_SPEED_GAS_CENTRIFUGE,
              MeknucHighSpeedGasCentrifugeGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucBallMillContainerTypes.BALL_MILL,
              MeknucBallMillGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucFuelRodAssemblyContainerTypes.FUEL_ROD_ASSEMBLY_MACHINE,
              MeknucFuelRodAssemblyGui::new);
        ClientRegistrationUtil.registerScreen(event, MeknucNewMachineContainerTypes.NEW_MACHINE,
              MeknucNewMachineGui::new);
    }
}
