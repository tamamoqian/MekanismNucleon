package meknuc.fuelassembly;

import mekanism.api.text.ILangEntry;

public enum MeknucFuelRodAssemblyLang implements ILangEntry {
    DESCRIPTION("description.meknuc.fuel_rod_assembly_machine"),
    GUI_TITLE("gui.meknuc.fuel_rod_assembly_machine.title"),
    GUI_STATUS_IDLE("gui.meknuc.fuel_rod_assembly_machine.status.idle"),
    GUI_STATUS_RUNNING("gui.meknuc.fuel_rod_assembly_machine.status.running"),
    GUI_STATUS_NO_RECIPE("gui.meknuc.fuel_rod_assembly_machine.status.no_recipe"),
    GUI_STATUS_OUTPUT_FULL("gui.meknuc.fuel_rod_assembly_machine.status.output_full"),
    GUI_STATUS_NO_ENERGY("gui.meknuc.fuel_rod_assembly_machine.status.no_energy"),
    GUI_EMPTY_FUEL("gui.meknuc.fuel_rod_assembly_machine.empty_fuel"),
    GUI_MATERIAL("gui.meknuc.fuel_rod_assembly_machine.material"),
    GUI_OUTPUT("gui.meknuc.fuel_rod_assembly_machine.output"),
    GUI_PROGRESS("gui.meknuc.fuel_rod_assembly_machine.progress"),
    JEI_TITLE("jei.meknuc.fuel_rod_assembly_machine");

    private final String key;

    MeknucFuelRodAssemblyLang(String key) {
        this.key = key;
    }

    @Override
    public String getTranslationKey() {
        return key;
    }
}
