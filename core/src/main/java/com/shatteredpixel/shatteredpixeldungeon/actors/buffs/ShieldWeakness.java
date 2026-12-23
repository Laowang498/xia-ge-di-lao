/*
 * 稀有怪物：回声蝙蝠（EchoBat）
 *
 * 护盾削弱（ShieldWeakness）：声波命中后施加 6 回合，期间获得的最终护盾效果减半。
 * 只削减「新获得的护盾量」，已有护盾不变；原始写入（setShieldRaw/incShieldRaw）不受影响。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class ShieldWeakness extends FlavourBuff {

	/** 持续回合数 */
	public static final float DURATION = 6f;

	{
		type = buffType.NEGATIVE;
	}

	@Override
	public int icon() {
		return BuffIndicator.WEAKNESS;
	}

	/** 目标带护盾削弱时，把新增护盾量减半（至少保留 1）。 */
	public static int apply( Char target, int amount ) {
		if (amount <= 0 || target == null) return amount;
		if (target.buff( ShieldWeakness.class ) == null) return amount;
		return Math.max( 1, Math.round( amount * 0.5f ) );
	}
}
