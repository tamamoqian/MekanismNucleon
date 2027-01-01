package meknuc.display;

import net.minecraft.util.Mth;

public final class MeknucDisplayLayout {

    public static final float PIXEL_SCALE = 0.0145F;
    public static final int LINE_HEIGHT = 10;
    public static final float CHARACTER_WIDTH = 6.0F;
    public static final float TEXT_MARGIN = 0.125F;

    public static int rows(int panelHeight) {
        float usable = panelHeight - TEXT_MARGIN * 2.0F;
        return Math.max(1, Mth.floor(usable / (LINE_HEIGHT * PIXEL_SCALE)));
    }

    public static int columns(int panelWidth) {
        float usable = panelWidth - TEXT_MARGIN * 2.0F;
        return Math.max(1, Mth.floor(usable / (CHARACTER_WIDTH * PIXEL_SCALE)));
    }

    private MeknucDisplayLayout() {
    }
}
