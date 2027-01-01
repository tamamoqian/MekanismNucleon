package meknuc.centrifuge;

import mekanism.api.Upgrade;
import mekanism.common.block.attribute.AttributeHasBounding;
import mekanism.common.content.blocktype.Machine;
import mekanism.common.lib.transmitter.TransmissionType;
import mekanism.common.util.VoxelShapeUtils;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.VoxelShape;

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
                .withCustomShape(createShapes())
                .with(AttributeHasBounding.ABOVE_ONLY)
                .build();

    private static VoxelShape[] createShapes() {
        VoxelShape shape = VoxelShapeUtils.combine(
              Block.box(0.0D, 0.0D, 0.0D, 16.0D, 2.0D, 4.0D),
              Block.box(12.0D, 0.0D, 4.0D, 16.0D, 2.0D, 12.0D),
              Block.box(0.0D, 0.0D, 12.0D, 16.0D, 2.0D, 16.0D),
              Block.box(0.0D, 0.0D, 4.0D, 4.0D, 2.0D, 12.0D),
              Block.box(1.0D, 2.0D, 14.0D, 2.0D, 3.0D, 15.0D),
              Block.box(1.0D, 2.0D, 1.0D, 2.0D, 3.0D, 2.0D),
              Block.box(14.0D, 2.0D, 1.0D, 15.0D, 3.0D, 2.0D),
              Block.box(14.0D, 2.0D, 14.0D, 15.0D, 3.0D, 15.0D),
              Block.box(3.0D, 2.0D, 3.0D, 13.0D, 16.0D, 13.0D),
              Block.box(2.0D, 3.0D, 2.0D, 14.0D, 4.0D, 14.0D),
              Block.box(2.0D, 5.0D, 2.0D, 14.0D, 6.0D, 14.0D),
              Block.box(2.0D, 7.0D, 2.0D, 14.0D, 8.0D, 14.0D),
              Block.box(2.0D, 9.0D, 2.0D, 14.0D, 10.0D, 14.0D),
              Block.box(0.0D, 4.0D, 4.0D, 1.0D, 12.0D, 12.0D),
              Block.box(1.0D, 5.0D, 5.0D, 3.0D, 11.0D, 11.0D),
              Block.box(15.0D, 4.0D, 4.0D, 16.0D, 12.0D, 12.0D),
              Block.box(13.0D, 5.0D, 5.0D, 15.0D, 11.0D, 11.0D),
              Block.box(4.0D, 4.0D, 0.0D, 12.0D, 12.0D, 1.0D),
              Block.box(5.0D, 5.0D, 1.0D, 11.0D, 11.0D, 3.0D),
              Block.box(4.0D, 4.0D, 15.0D, 12.0D, 12.0D, 16.0D),
              Block.box(5.0D, 5.0D, 13.0D, 11.0D, 11.0D, 15.0D),
              Block.box(2.0D, 10.0D, 10.0D, 3.0D, 14.0D, 11.0D),
              Block.box(8.0D, 15.0D, 7.0D, 9.0D, 17.0D, 8.0D),
              Block.box(6.0D, 17.0D, 7.0D, 9.0D, 18.0D, 8.0D),
              Block.box(6.0D, 18.0D, 7.0D, 7.0D, 25.0D, 8.0D),
              Block.box(4.0D, 16.0D, 4.0D, 12.0D, 27.0D, 12.0D),
              Block.box(3.0D, 16.0D, 3.0D, 6.0D, 27.0D, 6.0D),
              Block.box(10.0D, 16.0D, 3.0D, 13.0D, 27.0D, 6.0D),
              Block.box(3.0D, 16.0D, 10.0D, 6.0D, 27.0D, 13.0D),
              Block.box(10.0D, 16.0D, 10.0D, 13.0D, 27.0D, 13.0D),
              Block.box(3.0D, 27.0D, 3.0D, 13.0D, 30.0D, 13.0D),
              Block.box(4.0D, 30.0D, 4.0D, 6.0D, 32.0D, 6.0D),
              Block.box(5.0D, 30.0D, 10.0D, 6.0D, 32.0D, 11.0D),
              Block.box(6.0D, 30.0D, 6.0D, 10.0D, 31.0D, 10.0D));
        VoxelShape[] shapes = new VoxelShape[4];
        VoxelShapeUtils.setShape(shape, shapes);
        return shapes;
    }

    private MeknucHighSpeedGasCentrifugeBlockTypes() {
    }
}
