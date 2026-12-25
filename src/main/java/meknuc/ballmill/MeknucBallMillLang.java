package meknuc.ballmill;

import mekanism.api.text.ILangEntry;

public enum MeknucBallMillLang implements ILangEntry {
    DESCRIPTION("description.meknuc.ball_mill"),
    GUI_TITLE("gui.meknuc.ball_mill.title"),
    GUI_STATUS_IDLE("gui.meknuc.ball_mill.status.idle"),
    GUI_STATUS_RUNNING("gui.meknuc.ball_mill.status.running"),
    GUI_STATUS_NO_RECIPE("gui.meknuc.ball_mill.status.no_recipe"),
    GUI_STATUS_OUTPUT_FULL("gui.meknuc.ball_mill.status.output_full"),
    GUI_STATUS_NO_ENERGY("gui.meknuc.ball_mill.status.no_energy"),
    GUI_PROGRESS("gui.meknuc.ball_mill.progress"),
    JEI_TITLE("jei.meknuc.ball_mill");

    private final String key;

    MeknucBallMillLang(String key) {
        this.key = key;
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}
