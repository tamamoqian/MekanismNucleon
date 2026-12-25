package meknuc.fuelassembly;

import mekanism.common.inventory.container.tile.MekanismTileContainer;
import mekanism.common.registration.impl.ContainerTypeDeferredRegister;
import mekanism.common.registration.impl.ContainerTypeRegistryObject;
import meknuc.Meknuc;

public final class MeknucFuelRodAssemblyContainerTypes {
    public static final ContainerTypeDeferredRegister CONTAINER_TYPES = new ContainerTypeDeferredRegister(Meknuc.MOD_ID);
    public static final ContainerTypeRegistryObject<MekanismTileContainer<TileEntityFuelRodAssembly>> FUEL_ROD_ASSEMBLY_MACHINE =
          CONTAINER_TYPES.register("fuel_rod_assembly_machine", TileEntityFuelRodAssembly.class);

    private MeknucFuelRodAssemblyContainerTypes() {
    }
}
