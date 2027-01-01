package meknuc.display;

import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import meknuc.Meknuc;

public final class MeknucDisplayTileEntityTypes {

    public static final TileEntityTypeDeferredRegister TILE_ENTITY_TYPES =
          new TileEntityTypeDeferredRegister(Meknuc.MOD_ID);

    public static final TileEntityTypeRegistryObject<MeknucDisplayTile> DISPLAY_SCREEN =
          TILE_ENTITY_TYPES.mekBuilder(MeknucDisplayBlocks.DISPLAY_SCREEN, MeknucDisplayTile::new)
                .clientTicker(TileEntityMekanism::tickClient)
                .serverTicker(TileEntityMekanism::tickServer)
                .build();

    private MeknucDisplayTileEntityTypes() {
    }
}
