/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 悟心之拳·空无之拳：同一敌人在 10 回合内累计被近战攻击 12 次（BOSS 100 次）直接死亡。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.watabou.utils.Bundle;

public class VoidFistHits extends Buff {

	public int hits = 0;
	public int startTurn = -1;
	public int startDepth = -1;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.NONE;
	}

	/** 记录一次近战命中；返回 true 表示达到处决阈值。 */
	public static boolean noteMeleeHit( Char enemy ) {
		if (enemy == null || !enemy.isAlive()) return false;
		int now = (int) Actor.now();
		VoidFistHits h = Buff.affect( enemy, VoidFistHits.class );
		if (h.startDepth != Dungeon.depth || h.startTurn < 0 || now - h.startTurn > 10) {
			h.hits = 0;
			h.startTurn = now;
			h.startDepth = Dungeon.depth;
		}
		h.hits++;
		int need = Char.hasProp( enemy, Char.Property.BOSS ) ? 100 : 12;
		if (h.hits >= need) {
			h.detach();
			return true;
		}
		return false;
	}

	private static final String HITS = "void_fist_hits";
	private static final String START = "void_fist_start";
	private static final String DEPTH = "void_fist_depth";

	@Override public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HITS, hits );
		bundle.put( START, startTurn );
		bundle.put( DEPTH, startDepth );
	}
	@Override public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		hits = bundle.getInt( HITS );
		startTurn = bundle.getInt( START );
		startDepth = bundle.getInt( DEPTH );
	}
}
