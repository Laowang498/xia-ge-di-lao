/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 拳击手天赋·眼疾手快（SM_FAST_HANDS）攻速叠层：
 * 空手/拳套类攻击命中叠加 3/4/5% 攻速（按天赋等级），持续 8 回合（再次命中刷新时长），至多 100%。
 * 攻速加成仅作用于空手/拳套类攻击（见 Hero.attackDelay / StrongmanTalentFuncs.isFistAttack）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

public class FastHandsSpeedTracker extends FlavourBuff {

	{
		revivePersists = true;
	}

	private int stacks = 0;

	/** 每层攻速百分比（3/4/5，按天赋等级传入）。 */
	private int perStack = 3;

	/** 叠加 1 层并刷新持续时长（由 Buff.prolong 处理 8 回合刷新）。层数封顶 = floor(100/每层)。 */
	public void gainStack( int perPercent ) {
		perStack = perPercent;
		int maxStacks = Math.max( 1, (int)Math.floor( 100f / perPercent ) );
		if (stacks < maxStacks) {
			stacks++;
		}
	}

	public int stacks() {
		return stacks;
	}

	/** 攻速倍率（1.0 = 无加成；至多 2.0 = +100%）。 */
	public float speedMultiplier() {
		return 1f + stacks * perStack / 100f;
	}

	@Override
	public String toString() {
		return "眼疾手快";
	}

	@Override
	public String desc() {
		return "眼疾手快的攻速叠加：当前 " + stacks + " 层（每层 +" + perStack + "% 攻速，至多 +100%）。\n"
				+ "攻速加成仅对空手/拳套类攻击生效。";
	}

	private static final String STACKS    = "stacks";
	private static final String PER_STACK = "per_stack";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( STACKS, stacks );
		bundle.put( PER_STACK, perStack );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		stacks = bundle.contains( STACKS ) ? bundle.getInt( STACKS ) : 0;
		perStack = bundle.contains( PER_STACK ) ? bundle.getInt( PER_STACK ) : 3;
	}
}
