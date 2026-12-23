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

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 刺客轻甲：2阶盔甲。
 * +0抵挡0~4, 每级max+1, 最小防御恒为0, 力量需求10。
 * 极其轻便：闪避概率提升15%。
 */
public class AssassinLightArmor extends Armor {

	{
		image = ItemSpriteSheet.ASSASSIN_LIGHT;
	}

	public AssassinLightArmor() {
		super( 2 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 4 + lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return 0;
	}

	@Override
	public int STRReq( int lvl ) {
		return applyMasteryPotion( 10 );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.3f );
	}

	@Override
	public float evasionFactor( Char owner, float evasion ) {
		//闪避概率提升15%
		return super.evasionFactor( owner, evasion ) * 1.15f;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect" );
		return info;
	}
}