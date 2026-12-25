package meknuc.fuelassembly;

import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import meknuc.Meknuc;

public final class MeknucFuelRodAssemblyTileEntityTypes {
    public static final TileEntityTypeDeferredRegister TILE_ENTITY_TYPES = new TileEntityTypeDeferredRegister(Meknuc.MOD_ID);

    public static final TileEntityTypeRegistryObject<TileEntityFuelRodAssembly> FUEL_ROD_ASSEMBLY_MACHINE =
          TILE_ENTITY_TYPES.mekBuilder(MeknucFuelRodAssemblyBlocks.FUEL_ROD_ASSEMBLY_MACHINE,
                      TileEntityFuelRodAssembly::new)
                .clientTicker(TileEntityMekanism::tickClient)
                .serverTicker(TileEntityMekanism::tickServer)
                .build();

    private MeknucFuelRodAssemblyTileEntityTypes() {
    }
}
