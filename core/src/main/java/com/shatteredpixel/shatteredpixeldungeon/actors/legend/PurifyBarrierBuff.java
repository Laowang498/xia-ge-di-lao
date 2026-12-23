/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 净化屏障（传奇天赋"净化"）：持续 20 回合。
 * 激活期间免疫新负面状态附加、状态伤害(DOT)归零（见 Char.add / Char.damage 钩子）。
 */
public class PurifyBarrierBuff extends Buff {

	{
		revivePersists = true;
	}

	public static final float DURATION = 20f;

	private float left = DURATION;

	/** 该角色是否处于净化屏障庇护中。 */
	public static boolean active(Char ch) {
		return ch != null && ch.buff(PurifyBarrierBuff.class) != null;
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive() || target != Dungeon.hero) {
			detach();
			return true;
		}
		left -= TICK;
		if (left <= 0) {
			detach();
			GLog.p("净化：净化屏障消散");
		} else {
			BuffIndicator.refreshHero();
		}
		spend(TICK);
		return true;
	}

	private static final String LEFT = "left";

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

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon(Image icon) {
		//青白色：净化之力
		icon.hardlight(0.75f, 0.95f, 1f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int) Math.ceil(left));
	}

	@Override
	public String toString() {
		return "净化屏障";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "净化之力庇护着你：无法附加新的负面状态，状态伤害无效。\n\n剩余 " + (int) Math.ceil(left) + " 回合。";
	}
}
