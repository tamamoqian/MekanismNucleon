package meknuc.newmachine;

import mekanism.common.registration.impl.TileEntityTypeDeferredRegister;
import mekanism.common.registration.impl.TileEntityTypeRegistryObject;
import mekanism.common.tile.base.TileEntityMekanism;
import meknuc.Meknuc;

public final class MeknucNewMachineTileEntityTypes {
    public static final TileEntityTypeDeferredRegister TILE_ENTITY_TYPES =
          new TileEntityTypeDeferredRegister(Meknuc.MOD_ID);
    public static final TileEntityTypeRegistryObject<TileEntityNewMachine> NEW_MACHINE =
          TILE_ENTITY_TYPES.mekBuilder(MeknucNewMachineBlocks.NEW_MACHINE, TileEntityNewMachine::new)
                .clientTicker(TileEntityMekanism::tickClient)
                .serverTicker(TileEntityMekanism::tickServer)
                .build();

    private MeknucNewMachineTileEntityTypes() {
    }
}
