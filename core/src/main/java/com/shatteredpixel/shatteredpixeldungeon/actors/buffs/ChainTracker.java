/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士天赋：连打（同单位连击计数）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 连打：对同一单位连续命中时每命中伤害 +1/+2，切换目标或 5 回合未命中后重置。
 */
public class ChainTracker extends FlavourBuff {

	{
		type = buffType.POSITIVE;
	}

	public int object;
	public int hits;

	@Override
	public int icon(){
		return BuffIndicator.INVERT_MARK;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 1f, 0.6f, 0.2f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( Math.max( 0, hits - 1 ) );
	}

	@Override
	public String toString(){
		return "连打";
	}

	private static final String OBJECT = "object";
	private static final String HITS = "hits";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( OBJECT, object );
		bundle.put( HITS, hits );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		object = bundle.getInt( OBJECT );
		hits = bundle.getInt( HITS );
	}
}
