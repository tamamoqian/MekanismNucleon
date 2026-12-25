package meknuc.ballmill;

import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import meknuc.Meknuc;

public final class MeknucBallMillTileEntityTypes {

    public static final TileEntityTypeDeferredRegister TILE_ENTITY_TYPES =
          new TileEntityTypeDeferredRegister(Meknuc.MOD_ID);

    public static final TileEntityTypeRegistryObject<TileEntityBallMill> BALL_MILL =
          TILE_ENTITY_TYPES.mekBuilder(MeknucBallMillBlocks.BALL_MILL, TileEntityBallMill::new)
                .clientTicker(TileEntityMekanism::tickClient)
                .serverTicker(TileEntityMekanism::tickServer)
                .build();

    private MeknucBallMillTileEntityTypes() {
    }
}
