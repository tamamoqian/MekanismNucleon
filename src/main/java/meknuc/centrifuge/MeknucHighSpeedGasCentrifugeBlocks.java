package meknuc.centrifuge;

import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.item.block.ItemBlockTooltip;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import meknuc.Meknuc;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.material.MapColor;

public final class MeknucHighSpeedGasCentrifugeBlocks {

    public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(Meknuc.MOD_ID);

    public static final BlockRegistryObject<
          BlockTile<TileEntityHighSpeedGasCentrifuge, Machine<TileEntityHighSpeedGasCentrifuge>>,
          ItemBlockTooltip<BlockTile<TileEntityHighSpeedGasCentrifuge, Machine<TileEntityHighSpeedGasCentrifuge>>>
    > HIGH_SPEED_GAS_CENTRIFUGE =
          BLOCKS.register("high_speed_gas_centrifuge",
                () -> new BlockTile<>(MeknucHighSpeedGasCentrifugeBlockTypes.HIGH_SPEED_GAS_CENTRIFUGE,
                      properties -> properties.mapColor(MapColor.METAL)),
                (block, properties) -> new ItemBlockTooltip<>(block, properties));

    public static void addTabBlocks(CreativeModeTab.Output output) {
        output.accept(HIGH_SPEED_GAS_CENTRIFUGE);
    }

    private MeknucHighSpeedGasCentrifugeBlocks() {
    }
}
