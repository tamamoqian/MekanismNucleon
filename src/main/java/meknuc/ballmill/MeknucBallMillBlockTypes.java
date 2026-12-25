package meknuc.ballmill;

import mekanism.common.content.blocktype.Machine;

public final class MeknucBallMillBlockTypes {

    public static final Machine<TileEntityBallMill> BALL_MILL =
          Machine.MachineBuilder.createMachine(
                      () -> MeknucBallMillTileEntityTypes.BALL_MILL,
                      MeknucBallMillLang.DESCRIPTION)
                .withGui(() -> MeknucBallMillContainerTypes.BALL_MILL)
                .withEnergyConfig(() -> TileEntityBallMill.ENERGY_CAPACITY, () -> TileEntityBallMill.BASE_ENERGY_USAGE)
                .build();

    private MeknucBallMillBlockTypes() {
    }
}
