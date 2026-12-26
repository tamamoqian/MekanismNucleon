package meknuc.centrifuge;

import mekanism.common.content.blocktype.Machine;

public final class MeknucHighSpeedGasCentrifugeBlockTypes {

    public static final Machine<TileEntityHighSpeedGasCentrifuge> HIGH_SPEED_GAS_CENTRIFUGE =
          Machine.MachineBuilder.createMachine(
                      () -> MeknucHighSpeedGasCentrifugeTileEntityTypes.HIGH_SPEED_GAS_CENTRIFUGE,
                      MeknucHighSpeedGasCentrifugeLang.DESCRIPTION)
                .withGui(() -> MeknucHighSpeedGasCentrifugeContainerTypes.HIGH_SPEED_GAS_CENTRIFUGE)
                .withEnergyConfig(() -> TileEntityHighSpeedGasCentrifuge.ENERGY_CAPACITY,
                      () -> TileEntityHighSpeedGasCentrifuge.BASE_ENERGY_USAGE)
                .withSound(MeknucHighSpeedGasCentrifugeSounds.RUNNING)
                .build();

    private MeknucHighSpeedGasCentrifugeBlockTypes() {
    }
}
