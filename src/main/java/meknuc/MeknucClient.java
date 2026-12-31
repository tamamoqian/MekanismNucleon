package meknuc;

import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = Meknuc.MOD_ID, value = Dist.CLIENT)
public class MeknucClient {

    /** 方块实体被移除（破坏/区块卸载）时停止其循环机器音效。只在客户端调用。 */
    public static void stopTileSound(BlockPos pos) {
        mekanism.client.sound.SoundHandler.stopTileSound(pos);
    }

    @SubscribeEvent
    static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            net.neoforged.fml.ModLoadingContext.get().registerExtensionPoint(
                    net.neoforged.neoforge.client.gui.IConfigScreenFactory.class,
                    () -> (modContainer, parent) -> new net.neoforged.neoforge.client.gui.ConfigurationScreen(modContainer, parent)
            );
        });
    }
}
