/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 拳击手天赋"专注"层数追踪。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

/**
 * 专注：每次攻击命中累积 1 层。
 * 命中率加成 = 每层 +10%/+15%/+20%（上限 +80%/+100%/+100%），由 Char.hit 结算。
 * 未命中（Char.hit）或进行其他操作（Hero.act）时清除。
 * +3 满层（5 层）时攻击命中额外附带 1 点真实伤害。
 */
public class FocusTracker extends Buff {

	private int stacks = 0;

	/** 命中后累积 1 层，并按点数封顶。 */
	public void gain( int points ){
		int cap = points == 1 ? 8 : (points == 2 ? 7 : 5);
		stacks = Math.min( cap, stacks + 1 );
		spend( TICK );
	}

	public int stacks(){
		return stacks;
	}

	/** +3 是否已满层（5 层 ×20% = 100%）。 */
	public boolean isFull( int points ){
		return points == 3 && stacks >= 5;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	@Override
	public String toString() {
		return "专注";
	}

	@Override
	public String desc() {
		return "每次攻击命中都会提升你的命中率，直至未命中或进行其他操作。" +
				"\n当前层数：" + stacks;
	}

	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( STACKS, stacks );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		stacks = bundle.getInt( STACKS );
	}
}