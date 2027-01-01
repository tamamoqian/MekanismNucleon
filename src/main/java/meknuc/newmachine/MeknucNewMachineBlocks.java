package meknuc.newmachine;

import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.item.block.ItemBlockTooltip;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import meknuc.Meknuc;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.material.MapColor;

public final class MeknucNewMachineBlocks {
    public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(Meknuc.MOD_ID);

    public static final BlockRegistryObject<
          BlockTile<TileEntityNewMachine, Machine<TileEntityNewMachine>>,
          ItemBlockTooltip<BlockTile<TileEntityNewMachine, Machine<TileEntityNewMachine>>>
    > NEW_MACHINE = BLOCKS.register("spent_fuel_disposal_chamber",
          () -> new BlockTile<>(MeknucNewMachineBlockTypes.NEW_MACHINE,
                properties -> properties.mapColor(MapColor.METAL)),
          (block, properties) -> new ItemBlockTooltip<>(block, properties));

    public static void addTabBlocks(CreativeModeTab.Output output) {
        output.accept(NEW_MACHINE);
    }

    private MeknucNewMachineBlocks() {
    }
}
