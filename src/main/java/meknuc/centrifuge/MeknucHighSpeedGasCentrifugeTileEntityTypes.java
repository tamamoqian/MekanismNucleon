package meknuc.centrifuge;

import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import meknuc.Meknuc;

public final class MeknucHighSpeedGasCentrifugeTileEntityTypes {

    public static final TileEntityTypeDeferredRegister TILE_ENTITY_TYPES =
          new TileEntityTypeDeferredRegister(Meknuc.MOD_ID);

    public static final TileEntityTypeRegistryObject<TileEntityHighSpeedGasCentrifuge> HIGH_SPEED_GAS_CENTRIFUGE =
          TILE_ENTITY_TYPES.mekBuilder(MeknucHighSpeedGasCentrifugeBlocks.HIGH_SPEED_GAS_CENTRIFUGE,
                      TileEntityHighSpeedGasCentrifuge::new)
                .clientTicker(TileEntityMekanism::tickClient)
                .serverTicker(TileEntityMekanism::tickServer)
                .build();

    private MeknucHighSpeedGasCentrifugeTileEntityTypes() {
    }
}
