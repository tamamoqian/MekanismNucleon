package meknuc.centrifuge;

import mekanism.api.text.ILangEntry;

/**
 * 高速气体离心机的方块描述、GUI 与 JEI 翻译键。
 */
public enum MeknucHighSpeedGasCentrifugeLang implements ILangEntry {
    DESCRIPTION("description.meknuc.high_speed_gas_centrifuge"),
    GUI_TITLE("gui.meknuc.high_speed_gas_centrifuge.title"),
    GUI_STATUS_IDLE("gui.meknuc.high_speed_gas_centrifuge.status.idle"),
    GUI_STATUS_RUNNING("gui.meknuc.high_speed_gas_centrifuge.status.running"),
    GUI_STATUS_NO_RECIPE("gui.meknuc.high_speed_gas_centrifuge.status.no_recipe"),
    GUI_STATUS_OUTPUT_FULL("gui.meknuc.high_speed_gas_centrifuge.status.output_full"),
    GUI_STATUS_NO_ENERGY("gui.meknuc.high_speed_gas_centrifuge.status.no_energy"),
    GUI_INPUT("gui.meknuc.high_speed_gas_centrifuge.input"),
    GUI_OUTPUT_1("gui.meknuc.high_speed_gas_centrifuge.output_1"),
    GUI_OUTPUT_2("gui.meknuc.high_speed_gas_centrifuge.output_2"),
    GUI_OUTPUT_3("gui.meknuc.high_speed_gas_centrifuge.output_3"),
    GUI_PROGRESS("gui.meknuc.high_speed_gas_centrifuge.progress"),
    GUI_ENERGY_RATE("gui.meknuc.high_speed_gas_centrifuge.energy_rate"),
    JEI_TITLE("jei.meknuc.high_speed_gas_centrifuge");

    private final String key;

    MeknucHighSpeedGasCentrifugeLang(String key) {
        this.key = key;
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}
