package meknuc.display;

import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.BlockTypeTile;
import mekanism.common.item.block.ItemBlockTooltip;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import meknuc.Meknuc;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.material.MapColor;

public final class MeknucDisplayBlocks {

    public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(Meknuc.MOD_ID);

    public static final BlockRegistryObject<
          BlockTile<MeknucDisplayTile, BlockTypeTile<MeknucDisplayTile>>,
          ItemBlockTooltip<BlockTile<MeknucDisplayTile, BlockTypeTile<MeknucDisplayTile>>>
    > DISPLAY_SCREEN =
          BLOCKS.register("display_screen",
                () -> new BlockTile<>(MeknucDisplayBlockTypes.DISPLAY_SCREEN,
                      properties -> properties.mapColor(MapColor.COLOR_BLACK)),
                (block, properties) -> new ItemBlockTooltip<>(block, properties));

    public static void addTabBlocks(CreativeModeTab.Output output) {
        output.accept(DISPLAY_SCREEN);
    }

    private MeknucDisplayBlocks() {
    }
}
