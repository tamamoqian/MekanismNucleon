package meknuc.items;

import meknuc.Config;

/**
 * 铀-235-钍混合燃料芯块：放在玩家物品栏内会持续产生辐射（1 μSv/tick）。
 */
public class MeknucItemUranium235ThoriumFuelPellet extends MeknucItemRadioactive {

    public MeknucItemUranium235ThoriumFuelPellet(Properties properties) {
        super(properties, Config.URANIUM_235_THORIUM_FUEL_PELLET_RADIATION::get);
    }
}
