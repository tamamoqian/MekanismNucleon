package meknuc.newmachine;

import mekanism.api.text.ILangEntry;

public enum MeknucNewMachineLang implements ILangEntry {
    DESCRIPTION("description.meknuc.new_machine"),
    GUI_TITLE("gui.meknuc.new_machine.title");

    private final String key;

    MeknucNewMachineLang(String key) {
        this.key = key;
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}
