package meknuc.items;

import meknuc.Config;

/**
 * 铀-235-钚-239碳化物燃料芯块：放在玩家物品栏内会持续产生辐射（1 mSv/tick）。
 */
public class MeknucItemUranium235Plutonium239CarbideFuelPellet extends MeknucItemRadioactive {

    public MeknucItemUranium235Plutonium239CarbideFuelPellet(Properties properties) {
        super(properties, Config.URANIUM_235_PLUTONIUM_239_CARBIDE_FUEL_PELLET_RADIATION::get);
    }
}
