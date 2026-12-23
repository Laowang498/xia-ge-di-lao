package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

/** 死亡洞窟机器人使用的无倒计时护盾。 */
public class DeathCaveShieldBuff extends ShieldBuff {

    {
        type = buffType.POSITIVE;
        shieldUsePriority = 0;
    }

    @Override
    public int icon() {
        return BuffIndicator.ARMOR;
    }

    @Override
    public String iconTextDisplay() {
        return Integer.toString(shielding());
    }

    @Override
    public String desc() {
        return "护盾：" + shielding();
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
    }
}
