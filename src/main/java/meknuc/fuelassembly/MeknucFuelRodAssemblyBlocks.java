package meknuc.fuelassembly;

import mekanism.common.block.prefab.BlockTile;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.item.block.ItemBlockTooltip;
import mekanism.common.registration.impl.BlockDeferredRegister;
import mekanism.common.registration.impl.BlockRegistryObject;
import meknuc.Meknuc;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.level.material.MapColor;

public final class MeknucFuelRodAssemblyBlocks {
    public static final BlockDeferredRegister BLOCKS = new BlockDeferredRegister(Meknuc.MOD_ID);

    public static final BlockRegistryObject<BlockTile<TileEntityFuelRodAssembly, Machine<TileEntityFuelRodAssembly>>,
          ItemBlockTooltip<BlockTile<TileEntityFuelRodAssembly, Machine<TileEntityFuelRodAssembly>>>> FUEL_ROD_ASSEMBLY_MACHINE =
          BLOCKS.register("fuel_rod_assembly_machine_block",
                () -> new BlockTile<>(MeknucFuelRodAssemblyBlockTypes.FUEL_ROD_ASSEMBLY_MACHINE,
                      properties -> properties.mapColor(MapColor.METAL)),
                (block, properties) -> new ItemBlockTooltip<>(block, properties));

    public static void addTabBlocks(CreativeModeTab.Output output) {
        output.accept(FUEL_ROD_ASSEMBLY_MACHINE);
    }

    private MeknucFuelRodAssemblyBlocks() {
    }
}
