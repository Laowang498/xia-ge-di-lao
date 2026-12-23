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
 * 钻石甲：5阶盔甲（我的世界钻石胸甲）。
 * +0抵挡4~8, 每级max+2、每3级min+1, 力量需求18。
 * 特性:[耐久]每受到105次实际伤害即损坏（每级耐久上限+5）。
 */
public class DiamondArmor extends BreakableMail {

	{
		image = ItemSpriteSheet.DIAMOND_ARMOR;
	}

	public DiamondArmor() {
		super( 5 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 8 + 2 * lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return 4 + lvl / 3;
	}

	@Override
	public int STRReq( int lvl ) {
		//18；首次升级-1，此后每2级-1，最低10；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 18 : Math.max( 10, 17 - lvl / 2 ) );
	}

	@Override
	public int durabilityMax( int lvl ) {
		//基础耐久105（2026-11-03 基础耐久 +40），每级+5；词条"护甲额外耐久"额外 +X
		return 105 + 5 * lvl + affixDurability;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.2f );
	}
}
