/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士装甲主动技【挺住】的守护状态。
 * 持续3回合，期间大力士的生命值最低为1（不会因任何伤害致死）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class HunkerDownBuff extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.LIGHT_SHIELD;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.2f, 0.9f, 0.3f);
	}

	@Override
	public String toString() {
		return "挺住";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "你咬紧牙关，稳住身形。期间你的生命值最低为1，不会因任何伤害而死。\n\n剩余回合数：" + dispTurns();
	}
}