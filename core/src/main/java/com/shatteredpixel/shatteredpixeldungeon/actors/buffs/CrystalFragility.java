/*
 * 水晶先锋「分子重构」施加的护盾脆弱：每层使新获得的护盾量 -10%。
 * 仅削减新获得的护盾，不影响已有护盾与原始写入（incShieldRaw）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class CrystalFragility extends FlavourBuff {

    private static final String KEY_STACKS = "stacks";

    public int stacks = 1;

    {
        type = buffType.NEGATIVE;
    }

    @Override
    public int icon() {
        return BuffIndicator.WEAKNESS;
    }

    public static void applyStacks(Char target, int stacks, float duration) {
        if (target == null || stacks <= 0) return;
        CrystalFragility buff = Buff.affect(target, CrystalFragility.class, duration);
        buff.stacks = Math.min(5, Math.max(buff.stacks, stacks));
    }

    /** 新获得护盾量按层数削减；至少保留 1 点。 */
    public static int apply(Char target, int amount) {
        if (amount <= 0 || target == null) return amount;
        CrystalFragility buff = target.buff(CrystalFragility.class);
        if (buff == null) return amount;
        float multiplier = Math.max(0f, 1f - 0.1f * buff.stacks);
        return Math.max(1, Math.round(amount * multiplier));
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(KEY_STACKS, stacks);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        stacks = bundle.contains(KEY_STACKS) ? bundle.getInt(KEY_STACKS) : 1;
    }
}
