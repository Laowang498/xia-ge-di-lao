/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 易碎锁链甲：2阶盔甲。
 * +0抵挡1~6, 每级min+1、max+2, 力量需求12。
 * 特性:[耐久]每受到25次实际伤害即损坏（每级耐久上限+3）。
 */
public class FragileMail extends BreakableMail {

	{
		image = ItemSpriteSheet.FRAGILE_MAIL;
	}

	public FragileMail() {
		super( 2 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 6 + 2 * lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return 1 + lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		return applyMasteryPotion( 12 );
	}

	@Override
	public int durabilityMax( int lvl ) {
		//基础耐久25，每级+3；词条"护甲额外耐久"额外 +X
		return 25 + 3 * lvl + affixDurability;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.1f );
	}
}
