/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋：土豆（本层已找到土豆计数，进入新楼层时重置）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

/**
 * 土豆计数：记录本层踩草丛已掉落的土豆数量，上限 3/5 个。
 */
public class PotatoFound extends CounterBuff {

	// 当前计数所属的楼层（仅当楼层真正变化时才清零，防止上下楼反复重置刷土豆）
	private int floorDepth = 0;

	@Override
	public String toString(){
		return "土豆";
	}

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