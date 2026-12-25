package meknuc.fuelassembly;

import mekanism.common.content.blocktype.Machine;

public final class MeknucFuelRodAssemblyBlockTypes {
    public static final Machine<TileEntityFuelRodAssembly> FUEL_ROD_ASSEMBLY_MACHINE =
          Machine.MachineBuilder.createMachine(() -> MeknucFuelRodAssemblyTileEntityTypes.FUEL_ROD_ASSEMBLY_MACHINE,
                      MeknucFuelRodAssemblyLang.DESCRIPTION)
                .withGui(() -> MeknucFuelRodAssemblyContainerTypes.FUEL_ROD_ASSEMBLY_MACHINE)
                .withEnergyConfig(() -> TileEntityFuelRodAssembly.ENERGY_CAPACITY,
                      () -> TileEntityFuelRodAssembly.BASE_ENERGY_USAGE)
                .build();

    private MeknucFuelRodAssemblyBlockTypes() {
    }
}
