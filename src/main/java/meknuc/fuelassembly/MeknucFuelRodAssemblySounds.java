package meknuc.fuelassembly;

import mekanism.common.registration.impl.SoundEventDeferredRegister;
import mekanism.common.registration.impl.SoundEventRegistryObject;
import net.minecraft.sounds.SoundEvent;

/** 燃料棒组装机运行音效：取自 GTQT 整合包 GregTech 单方块组装机 assembler.ogg。 */
public class MeknucFuelRodAssemblySounds {

    // 注册在 mekanism 命名空间，Mekanism SoundHandler 才会追踪并在停机/被破坏时停止
    public static final SoundEventDeferredRegister SOUND_EVENTS = new SoundEventDeferredRegister("mekanism");

    public static final SoundEventRegistryObject<SoundEvent> RUNNING =
          SOUND_EVENTS.register("tile.machine.fuel_rod_assembly_running");

    private MeknucFuelRodAssemblySounds() {
    }
}
