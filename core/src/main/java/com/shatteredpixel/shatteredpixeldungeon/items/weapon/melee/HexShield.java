/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 六边形木盾：3阶近战武器，攻击未造成伤害时进入格挡状态。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class HexShield extends TrueShield {

	{
		image = ItemSpriteSheet.HEX_SHIELD;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1f;

		tier = 3;
	}

	@Override
	public int min(int lvl) {
		return 3 + lvl;              //每级 +1
	}

	@Override
	public int max(int lvl) {
		return 11 + 2*lvl;            //每级 +2
	}

	@Override
	public int STRReq(int lvl) {
		int req = 14;
		if (masteryPotionBonus) req -= 2;
		return req;
	}

	//格挡值：6 + 每级+2
	@Override
	public int blockValue( int lvl ){
		return 6 + 2*lvl;
	}

	//商店售价：100 + 每级+60，最高400
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.2f );
	}

	@Override
	public String statsInfo(){
		if (isIdentified()){
			return Messages.get( this, "stats_desc", blockValue() );
		} else {
			return Messages.get( this, "typical_stats_desc" );
		}
	}
}
