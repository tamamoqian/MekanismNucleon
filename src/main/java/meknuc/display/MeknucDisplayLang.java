package meknuc.display;

import mekanism.api.text.ILangEntry;

public enum MeknucDisplayLang implements ILangEntry {
    DESCRIPTION("description.meknuc.display_screen");

    private final String key;

    MeknucDisplayLang(String key) {
        this.key = key;
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}
