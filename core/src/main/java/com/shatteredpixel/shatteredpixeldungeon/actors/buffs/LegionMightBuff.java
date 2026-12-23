/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵军团「骨爆」天赋常驻附加：
 * 每个召唤骷髅死亡时，友军获得可叠加的战意：
 * - 每层攻击速度 +10%；
 * - 每层攻击力 +1（0~1 取 1，达成"有概率+1"近似）；
 * 层数无上限（同一骷髅死亡多次也算多次）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class LegionMightBuff extends Buff {

	{
		revivePersists = true;
	}

	private int stacks = 0;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public int stacks(){
		return stacks;
	}

	//每次骷髅死亡，叠加一层战意（可无限叠加）
	public void incStacks(){
		stacks++;
	}

	@Override
	public int icon() {
		return BuffIndicator.BLESS;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.8f, 0.5f, 0.2f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(stacks);
	}

	@Override
	public String toString() {
		return "军团战意";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", stacks);
	}

	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(STACKS, stacks);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		stacks = bundle.getInt(STACKS);
	}
}