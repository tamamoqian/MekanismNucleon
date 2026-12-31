package meknuc.fuelassembly;

import mekanism.common.registration.impl.SoundEventDeferredRegister;
import mekanism.common.registration.impl.SoundEventRegistryObject;
import meknuc.Meknuc;
import net.minecraft.sounds.SoundEvent;

/** 燃料棒组装机运行音效：取自 GTQT 整合包 GregTech 单方块组装机 assembler.ogg。 */
public class MeknucFuelRodAssemblySounds {

    public static final SoundEventDeferredRegister SOUND_EVENTS = new SoundEventDeferredRegister(Meknuc.MOD_ID);

    public static final SoundEventRegistryObject<SoundEvent> RUNNING =
          SOUND_EVENTS.register("tile.machine.fuel_rod_assembly_running");

    private MeknucFuelRodAssemblySounds() {
    }
}
