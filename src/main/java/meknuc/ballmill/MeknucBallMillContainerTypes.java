package meknuc.ballmill;

import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import meknuc.Meknuc;

public final class MeknucBallMillContainerTypes {

    public static final ContainerTypeDeferredRegister CONTAINER_TYPES =
          new ContainerTypeDeferredRegister(Meknuc.MOD_ID);

    public static final ContainerTypeRegistryObject<MekanismTileContainer<TileEntityBallMill>> BALL_MILL =
          CONTAINER_TYPES.register("ball_mill", TileEntityBallMill.class);

    private MeknucBallMillContainerTypes() {
    }
}
