package meknuc.display;

import mekanism.common.block.attribute.AttributeStateFacing;
import mekanism.common.content.blocktype.BlockTypeTile;

public final class MeknucDisplayBlockTypes {

    public static final BlockTypeTile<MeknucDisplayTile> DISPLAY_SCREEN =
          BlockTypeTile.BlockTileBuilder.createBlock(
                      () -> MeknucDisplayTileEntityTypes.DISPLAY_SCREEN,
                      MeknucDisplayLang.DESCRIPTION)
                .with(new AttributeStateFacing())
                .withLight(7)
                .build();

    private MeknucDisplayBlockTypes() {
    }
}
