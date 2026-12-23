/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 召唤物存活计时（亡灵军团）：
 * 到期自动消散（target.die(this)，盟友死亡不计击杀/无掉落）。
 * 配合子职业天赋 NC_VIKJA_GROWTH：每存活 10 回合，召唤骷髅生命上限 +5。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class SummonTimer extends Buff {

	public static final float DURATION = 30f;

	{
		type = buffType.POSITIVE;
	}

	private float left = DURATION;

	public void setLeft(float duration){ left = duration; }

	//累积存活回合数（保留以备后续用途）
	private int turnsElapsed = 0;

	@Override
	public boolean act() {
		left -= TICK;
		turnsElapsed++;

		if (left <= 0){
			//到期消散：直接死亡（不计击杀、无掉落）
			target.die(this);
			detach();
			return true;
		}

		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.6f, 0.6f, 0.7f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, left / DURATION);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int)left, (int)DURATION);
	}

	private static final String LEFT   = "left";
	private static final String TURNS  = "turns_elapsed";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
		bundle.put(TURNS, turnsElapsed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat(LEFT);
		turnsElapsed = bundle.getInt(TURNS);
	}
}