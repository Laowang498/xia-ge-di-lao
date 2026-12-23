/*
 * Shattered Pixel Dungeon
 *
 * 传说天赋·终极刷新：记录"本层是否已重置过装甲主动技冷却"。
 * 冷却：1 楼层——同一楼层内仅可触发 1 次，进入新楼层后自动可用（按楼层戳判定，跨层自动失效）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;

public class UltimateRefreshTracker extends Buff {

	{
		revivePersists = true;
	}

	/** 上次触发时所在的楼层与分支（-1 表示从未触发）。 */
	private int usedDepth = -1;
	private int usedBranch = 0;

	/** 本层是否已经用过重置。 */
	public boolean usedThisFloor() {
		return usedDepth == Dungeon.depth && usedBranch == Dungeon.branch;
	}

	/** 标记本层已使用。 */
	public void markUsed() {
		usedDepth = Dungeon.depth;
		usedBranch = Dungeon.branch;
	}

	/** 无尽循环（2026-11-16）：层号回退后“本层已用”不能沿用到新循环的同一层号。 */
	public void onEndlessLoop() {
		usedDepth = -1;
		usedBranch = 0;
	}

	@Override
	public boolean act() {
		spend(TICK);
		return true;
	}

	private static final String USED_DEPTH  = "used_depth";
	private static final String USED_BRANCH = "used_branch";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(USED_DEPTH, usedDepth);
		bundle.put(USED_BRANCH, usedBranch);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		usedDepth = bundle.contains(USED_DEPTH) ? bundle.getInt(USED_DEPTH) : -1;
		usedBranch = bundle.contains(USED_BRANCH) ? bundle.getInt(USED_BRANCH) : 0;
	}
}
