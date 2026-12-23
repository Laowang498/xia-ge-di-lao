/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 女巫诅咒充能冷却：死于诅咒或黑暗权杖远程攻击的"充能恢复+命中强化"整体被
 * 冷却门控（+1=16回合 / +2=8回合 / +3=6回合），冷却结束前击杀不再触发。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class WitchCurseCooldown extends FlavourBuff {

	{
		revivePersists = true;
	}

	{
		type = buffType.NEUTRAL;
	}

	@Override
	public int icon() {
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.45f, 0.1f, 0.75f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, visualcooldown() / 16f);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int)cooldown());
	}
}