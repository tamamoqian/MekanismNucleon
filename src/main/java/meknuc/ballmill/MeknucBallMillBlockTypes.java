package meknuc.ballmill;

import mekanism.api.Upgrade;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.lib.transmitter.TransmissionType;

public final class MeknucBallMillBlockTypes {

    public static final Machine<TileEntityBallMill> BALL_MILL =
          Machine.MachineBuilder.createMachine(
                      () -> MeknucBallMillTileEntityTypes.BALL_MILL,
                      MeknucBallMillLang.DESCRIPTION)
                .withGui(() -> MeknucBallMillContainerTypes.BALL_MILL)
                .withEnergyConfig(() -> TileEntityBallMill.ENERGY_CAPACITY, () -> TileEntityBallMill.BASE_ENERGY_USAGE)
                .withSideConfig(TransmissionType.ITEM, TransmissionType.ENERGY)
                .withSupportedUpgrades(Upgrade.SPEED, Upgrade.ENERGY)
                .build();

    private MeknucBallMillBlockTypes() {
    }
}
