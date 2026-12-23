/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 骑士初始护甲：骑士盔甲。
 * 1 阶；抵挡 1~6；力量需求 10；耐久 100/100；每级最低/最高各 +1。
 * 耐久机制沿用 BreakableMail：每承受 1 次物理伤害耐久 -1，归零破碎；维修套件可修满。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class KnightArmor extends BreakableMail {

	{
		// TODO 骑士盔甲专属图标写入 items.png 后改为 ItemSpriteSheet.KNIGHT_ARMOR
		image = ItemSpriteSheet.ARMOR_MAIL;
	}

	public KnightArmor() {
		super( 1 );
	}

	@Override
	public int DRMin( int lvl ) {
		return 1 + Math.max( 0, lvl );
	}

	@Override
	public int DRMax( int lvl ) {
		return 6 + Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		return applyMasteryPotion( 10 );
	}

	/** 耐久上限固定 100，不随等级提升。 */
	@Override
	public int durabilityMax( int lvl ) {
		return 100;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}
}
