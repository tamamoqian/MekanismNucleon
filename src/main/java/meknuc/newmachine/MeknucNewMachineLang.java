package meknuc.newmachine;

import mekanism.api.text.ILangEntry;

public enum MeknucNewMachineLang implements ILangEntry {
    DESCRIPTION("description.meknuc.spent_fuel_disposal_chamber"),
    GUI_TITLE("gui.meknuc.spent_fuel_disposal_chamber.title");

    private final String key;

    MeknucNewMachineLang(String key) {
        this.key = key;
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}
