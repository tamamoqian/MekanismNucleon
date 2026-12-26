package meknuc.newmachine;

import mekanism.api.Upgrade;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.lib.transmitter.TransmissionType;

public final class MeknucNewMachineBlockTypes {
    public static final Machine<TileEntityNewMachine> NEW_MACHINE =
          Machine.MachineBuilder.createMachine(
                      () -> MeknucNewMachineTileEntityTypes.NEW_MACHINE,
                      MeknucNewMachineLang.DESCRIPTION)
                .withGui(() -> MeknucNewMachineContainerTypes.NEW_MACHINE)
                .withEnergyConfig(() -> TileEntityNewMachine.ENERGY_CAPACITY, () -> TileEntityNewMachine.BASE_ENERGY_USAGE)
                .withSideConfig(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.FLUID, TransmissionType.ENERGY)
                .withSupportedUpgrades(Upgrade.SPEED, Upgrade.ENERGY)
                .build();

    private MeknucNewMachineBlockTypes() {
    }
}
