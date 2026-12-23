/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 矮人魔导师·召唤物归属标记（MagisterSummonMark）：
 * 隐藏 buff（无图标），挂在被矮人魔导师召唤出的元素身上，
 * 记录召唤者 ownerId —— 用于让召唤者跨存档识别"自己的召唤物"，
 * 从而在"召唤"与"激素给予"两个技能间切换、以及检测召唤物死亡。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class MagisterSummonMark extends Buff {

	{
		announced = false;
	}

	private long ownerId = 0L;

	public void setOwner( long id ) {
		ownerId = id;
	}

	public long ownerId() {
		return ownerId;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	private static final String OWNER = "owner";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( OWNER, ownerId );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		ownerId = bundle.getLong( OWNER );
	}
}