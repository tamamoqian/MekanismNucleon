package meknuc.items;

import meknuc.Config;

/**
 * 钚-239燃料芯块：放在玩家物品栏内会持续产生辐射（23 mSv/tick）。
 */
public class MeknucItemPlutonium239FuelPellet extends MeknucItemRadioactive {

    public MeknucItemPlutonium239FuelPellet(Properties properties) {
        super(properties, Config.PLUTONIUM_239_FUEL_PELLET_RADIATION::get);
    }
}
