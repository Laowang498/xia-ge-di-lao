/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * BOSS 破绽免疫：BOSS 在累计被击破 3 次破绽后获得，持续 6 回合。
 * 免疫期间该 BOSS 不再刷新/揭露任何破绽；决斗装甲主动技可移除该状态。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class BossGapImmunity extends FlavourBuff {

	public static final int IMMUNITY_DURATION = 6;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.IMMUNITY;
	}

	@Override
	public void tintIcon(Image icon) {
		//与普通免疫的绿色区分开，用金红色表示“破绽免疫”
		icon.hardlight(1f, 0.45f, 0.25f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, visualcooldown() / IMMUNITY_DURATION);
	}

	@Override
	public String toString() {
		return "破绽免疫";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "该 BOSS 免疫破绽：" + Math.max(0, (int) Math.ceil(visualcooldown())) + " 回合内不会显露任何破绽。使用决斗装甲主动技可立即破除。";
	}
}