package meknuc.items;

import meknuc.Config;

/**
 * 铀-235-钚-239混合燃料芯块：放在玩家物品栏内会持续产生辐射（1 mSv/tick）。
 */
public class MeknucItemUranium235Plutonium239FuelPellet extends MeknucItemRadioactive {

    public MeknucItemUranium235Plutonium239FuelPellet(Properties properties) {
        super(properties, Config.URANIUM_235_PLUTONIUM_239_FUEL_PELLET_RADIATION::get);
    }
}
