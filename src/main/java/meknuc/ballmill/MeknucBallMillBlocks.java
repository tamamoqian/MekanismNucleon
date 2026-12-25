package meknuc.ballmill;

import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.item.block.ItemBlockTooltip;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import meknuc.Meknuc;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.material.MapColor;

public final class MeknucBallMillBlocks {

    public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(Meknuc.MOD_ID);

    public static final BlockRegistryObject<
          BlockTile<TileEntityBallMill, Machine<TileEntityBallMill>>,
          ItemBlockTooltip<BlockTile<TileEntityBallMill, Machine<TileEntityBallMill>>>
    > BALL_MILL =
          BLOCKS.register("ball_mill",
                () -> new BlockTile<>(MeknucBallMillBlockTypes.BALL_MILL,
                      properties -> properties.mapColor(MapColor.METAL)),
                (block, properties) -> new ItemBlockTooltip<>(block, properties));

    public static void addTabBlocks(CreativeModeTab.Output output) {
        output.accept(BALL_MILL);
    }

    private MeknucBallMillBlocks() {
    }
}
