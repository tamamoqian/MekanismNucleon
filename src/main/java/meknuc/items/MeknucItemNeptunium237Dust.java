package meknuc.items;

import meknuc.Config;

/**
 * 镎-237 粉：放在玩家物品栏内会持续产生辐射。
 */
public class MeknucItemNeptunium237Dust extends MeknucItemRadioactive {

    public MeknucItemNeptunium237Dust(Properties properties) {
        super(properties, Config.NEPTUNIUM_237_DUST_RADIATION::get);
    }
}
