package meknuc.newmachine;

import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import meknuc.Meknuc;

public final class MeknucNewMachineContainerTypes {
    public static final ContainerTypeDeferredRegister CONTAINER_TYPES =
          new ContainerTypeDeferredRegister(Meknuc.MOD_ID);
    public static final ContainerTypeRegistryObject<MekanismTileContainer<TileEntityNewMachine>> NEW_MACHINE =
          CONTAINER_TYPES.custom("spent_fuel_disposal_chamber", TileEntityNewMachine.class).offset(0, 10).build();

    private MeknucNewMachineContainerTypes() {
    }
}
