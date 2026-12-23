/*
 * Shattered Pixel Dungeon 天狗剧情扩展（GPL v3）
 * 正义小队·战士【英勇之跃】落地护盾：15点护盾，持续5回合，
 * 5回合未耗尽自动消失；被攻击提前耗尽则自动解除（ShieldBuff吸收机制）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class LeapShieldBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 1;
	}

	/** 剩余持续回合 */
	private int turnsLeft = 5;

	private static final String TURNS_LEFT = "turns_left";

	@Override
	public boolean act() {
		if (--turnsLeft <= 0 || shielding() <= 0) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.LIGHT_SHIELD;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.4f, 0.8f, 1f);
	}

	@Override
	public String desc() {
		return "英勇之跃的余威化为护盾庇护着这个单位（当前护盾：" + shielding()
				+ "），还剩 " + turnsLeft + " 回合。";
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( TURNS_LEFT, turnsLeft );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains( TURNS_LEFT )) {
			turnsLeft = bundle.getInt( TURNS_LEFT );
		}
	}
}