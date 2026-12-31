package meknuc.client;

import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import mekanism.common.tile.base.TileEntityMekanism;
import mekanism.common.util.WorldUtils;
import meknuc.Meknuc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.sound.PlaySoundEvent;

@EventBusSubscriber(modid = Meknuc.MOD_ID, value = Dist.CLIENT)
public final class MeknucMachineSoundHandler {

    private static final Long2ObjectMap<SoundInstance> TILE_SOUNDS = new Long2ObjectOpenHashMap<>();

    private MeknucMachineSoundHandler() {
    }

    @SubscribeEvent
    public static void onPlaySound(PlaySoundEvent event) {
        ResourceLocation location = event.getOriginalSound().getLocation();
        if (!Meknuc.MOD_ID.equals(location.getNamespace()) || !event.getName().startsWith("tile.")) {
            return;
        }
        SoundInstance sound = event.getSound();
        if (sound != null) {
            TILE_SOUNDS.put(BlockPos.containing(sound.getX() - 0.5D, sound.getY() - 0.5D, sound.getZ() - 0.5D).asLong(), sound);
        }
    }

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft minecraft = Minecraft.getInstance();
        Level level = minecraft.level;
        if (level == null || TILE_SOUNDS.isEmpty()) {
            return;
        }
        if (level.getGameTime() % 20L != 0L) {
            return;
        }
        Long2ObjectMap<SoundInstance> stopped = null;
        for (Long2ObjectMap.Entry<SoundInstance> entry : TILE_SOUNDS.long2ObjectEntrySet()) {
            BlockPos pos = BlockPos.of(entry.getLongKey());
            SoundInstance sound = entry.getValue();
            boolean keep = minecraft.getSoundManager().isActive(sound);
            if (keep) {
                Object tile = WorldUtils.getTileEntity(level, pos);
                keep = tile instanceof TileEntityMekanism machine && machine.getActive() && !machine.isRemoved();
            }
            if (!keep) {
                if (minecraft.getSoundManager().isActive(sound)) {
                    minecraft.getSoundManager().stop(sound);
                }
                if (stopped == null) {
                    stopped = new Long2ObjectOpenHashMap<>();
                }
                stopped.put(entry.getLongKey(), sound);
            }
        }
        if (stopped != null) {
            for (long key : stopped.keySet()) {
                TILE_SOUNDS.remove(key);
            }
        }
    }
}
