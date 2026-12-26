package meknuc.fuelassembly;

import mekanism.api.Upgrade;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.lib.transmitter.TransmissionType;

public final class MeknucFuelRodAssemblyBlockTypes {
    public static final Machine<TileEntityFuelRodAssembly> FUEL_ROD_ASSEMBLY_MACHINE =
          Machine.MachineBuilder.createMachine(() -> MeknucFuelRodAssemblyTileEntityTypes.FUEL_ROD_ASSEMBLY_MACHINE,
                      MeknucFuelRodAssemblyLang.DESCRIPTION)
                .withGui(() -> MeknucFuelRodAssemblyContainerTypes.FUEL_ROD_ASSEMBLY_MACHINE)
                .withEnergyConfig(() -> TileEntityFuelRodAssembly.ENERGY_CAPACITY,
                      () -> TileEntityFuelRodAssembly.BASE_ENERGY_USAGE)
                .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
                .withSound(MeknucFuelRodAssemblySounds.RUNNING)
                .withSupportedUpgrades(Upgrade.SPEED, Upgrade.ENERGY)
                .build();

    private MeknucFuelRodAssemblyBlockTypes() {
    }
}
