package meknuc.centrifuge;

import mekanism.common.registration.impl.SoundEventDeferredRegister;
import mekanism.common.registration.impl.SoundEventRegistryObject;
import meknuc.Meknuc;
import net.minecraft.sounds.SoundEvent;

/** 高速气体离心机运行音效。注册为方块环境音（AttributeSound），由 TileEntityMekanism 的机器音效系统循环播放。 */
public class MeknucHighSpeedGasCentrifugeSounds {

    public static final SoundEventDeferredRegister SOUND_EVENTS = new SoundEventDeferredRegister(Meknuc.MOD_ID);

    public static final SoundEventRegistryObject<SoundEvent> RUNNING =
          SOUND_EVENTS.register("tile.machine.high_speed_gas_centrifuge_running");

    private MeknucHighSpeedGasCentrifugeSounds() {
    }
}
