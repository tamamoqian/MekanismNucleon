package meknuc.items;

import meknuc.Config;

/**
 * 铀-235氧化物燃料芯块：放在玩家物品栏内会持续产生辐射（1 μSv/tick）。
 */
public class MeknucItemUranium235OxideFuelPellet extends MeknucItemRadioactive {

    public MeknucItemUranium235OxideFuelPellet(Properties properties) {
        super(properties, Config.URANIUM_235_OXIDE_FUEL_PELLET_RADIATION::get);
    }
}
