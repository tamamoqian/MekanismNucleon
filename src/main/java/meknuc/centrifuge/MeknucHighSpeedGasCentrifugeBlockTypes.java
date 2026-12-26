package meknuc.centrifuge;

import mekanism.api.Upgrade;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.lib.transmitter.TransmissionType;

public final class MeknucHighSpeedGasCentrifugeBlockTypes {

    public static final Machine<TileEntityHighSpeedGasCentrifuge> HIGH_SPEED_GAS_CENTRIFUGE =
          Machine.MachineBuilder.createMachine(
                      () -> MeknucHighSpeedGasCentrifugeTileEntityTypes.HIGH_SPEED_GAS_CENTRIFUGE,
                      MeknucHighSpeedGasCentrifugeLang.DESCRIPTION)
                .withGui(() -> MeknucHighSpeedGasCentrifugeContainerTypes.HIGH_SPEED_GAS_CENTRIFUGE)
                .withEnergyConfig(() -> TileEntityHighSpeedGasCentrifuge.ENERGY_CAPACITY,
                      () -> TileEntityHighSpeedGasCentrifuge.BASE_ENERGY_USAGE)
                .withSound(MeknucHighSpeedGasCentrifugeSounds.RUNNING)
                .withSideConfig(TransmissionType.ITEM, TransmissionType.CHEMICAL, TransmissionType.ENERGY)
                .withSupportedUpgrades(Upgrade.SPEED, Upgrade.ENERGY)
                .build();

    private MeknucHighSpeedGasCentrifugeBlockTypes() {
    }
}
