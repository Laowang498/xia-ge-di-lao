/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 灵魂扰乱：亡灵术士吃下灵魂碎片后获得，持续 200 回合。
 * 持续期间食用灵魂碎片不再恢复饱食度。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class SoulDisturbance extends Buff {

	{
		revivePersists = true;
	}

	private float left = 200f;

	private static final String LEFT = "left";

	@Override
	public boolean act() {
		left--;
		if (left <= 0) {
			detach();
		} else {
			spend(TICK);
		}
		return true;
	}

	public void setLeft(float turns) {
		left = turns;
		spend(TICK);
	}

	@Override
	public int icon() {
		return BuffIndicator.SOUL_DISTURB;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.72f, 0.55f, 0.95f);
	}

	//图标右上角显示剩余回合数（实时倒计时）
	@Override
	public String iconTextDisplay() {
		return Integer.toString((int)Math.ceil(left));
	}

	@Override
	public String toString() {
		return "灵魂扰乱";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int)Math.ceil(left));
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat(LEFT);
	}
}
