package meknuc.centrifuge;

import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import meknuc.Meknuc;

public final class MeknucHighSpeedGasCentrifugeContainerTypes {

    public static final ContainerTypeDeferredRegister CONTAINER_TYPES =
          new ContainerTypeDeferredRegister(Meknuc.MOD_ID);

    public static final ContainerTypeRegistryObject<MekanismTileContainer<TileEntityHighSpeedGasCentrifuge>>
          HIGH_SPEED_GAS_CENTRIFUGE =
          CONTAINER_TYPES.custom("high_speed_gas_centrifuge", TileEntityHighSpeedGasCentrifuge.class)
                .offset(0, 28)
                .build();

    private MeknucHighSpeedGasCentrifugeContainerTypes() {
    }
}
