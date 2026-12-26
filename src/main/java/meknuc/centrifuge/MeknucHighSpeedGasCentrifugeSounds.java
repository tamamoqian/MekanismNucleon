package meknuc.centrifuge;

import mekanism.common.registration.impl.SoundEventDeferredRegister;
import mekanism.common.registration.impl.SoundEventRegistryObject;
import net.minecraft.sounds.SoundEvent;

/** 高速气体离心机运行音效。注册为方块环境音（AttributeSound），由 TileEntityMekanism 的机器音效系统循环播放。 */
public class MeknucHighSpeedGasCentrifugeSounds {

    // 必须注册在 mekanism 命名空间下，Mekanism 的 SoundHandler 才会把机器循环音效加入 soundMap，
    // 从而能在机器停止运行/被破坏时正确停止循环音效。
    public static final SoundEventDeferredRegister SOUND_EVENTS = new SoundEventDeferredRegister("mekanism");

    public static final SoundEventRegistryObject<SoundEvent> RUNNING =
          SOUND_EVENTS.register("tile.machine.high_speed_gas_centrifuge_running");

    private MeknucHighSpeedGasCentrifugeSounds() {
    }
}
