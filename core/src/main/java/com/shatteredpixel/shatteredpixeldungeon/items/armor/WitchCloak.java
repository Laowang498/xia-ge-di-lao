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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 魔女斗篷：5阶盔甲。
 * +0抵挡0~7, 每级max+1, 力量需求16。
 * 特性:[魔女庇护]额外抵挡魔法伤害2~9（每级min+1、max+2），与秘法护甲/反魔法符文叠加。
 */
public class WitchCloak extends Armor {

	{
		image = ItemSpriteSheet.WITCH_CLOAK;
	}

	public WitchCloak() {
		super( 5 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 7 + lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return 0;
	}

	@Override
	public int STRReq( int lvl ) {
		return applyMasteryPotion( 16 );
	}

	/** 魔法抵挡下限：2 + 每级1 */
	public static int magicDRMin( int lvl ) {
		return 2 + lvl;
	}

	/** 魔法抵挡上限：9 + 每级2 */
	public static int magicDRMax( int lvl ) {
		return 9 + 2 * lvl;
	}

	/** 受魔法伤害时的额外抵挡值（随机），仅在穿戴该斗篷时生效 */
	public static int drRoll( Char ch ) {
		if (ch instanceof Hero){
			Hero hero = (Hero) ch;
			if (hero.belongings != null && hero.belongings.armor instanceof WitchCloak){
				int lvl = ((WitchCloak) hero.belongings.armor).buffedLvl();
				return Random.NormalIntRange( magicDRMin( lvl ), magicDRMax( lvl ) );
			}
		}
		return 0;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.3f );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				magicDRMin( buffedLvl() ), magicDRMax( buffedLvl() ) );
		return info;
	}
}
