/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 灵魂碎片计数（乌鸦视野/灵魂吞噬天赋的每层掉落计数，进新楼层清零）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

public class SoulShardFound extends CounterBuff {

	{
		revivePersists = true;
	}

	// 当前计数所属的楼层（仅当楼层真正变化时才清零，防止上下楼反复重置刷碎片）
	private int floorDepth = 0;

	/** 进入新楼层：仅当楼层真正变化时才清零本层计数。 */
	public void resetForFloor(int depth){
		if (floorDepth != depth) {
			countDown( count() );
			floorDepth = depth;
		}
	}

	private static final String FLOOR_DEPTH = "floor_depth";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FLOOR_DEPTH, floorDepth);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		floorDepth = bundle.contains( FLOOR_DEPTH ) ? bundle.getInt(FLOOR_DEPTH) : 0;
	}
}