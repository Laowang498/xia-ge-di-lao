/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨像之盾：5阶近战武器（2026-11-04 新增）。
 * - 基础伤害 8~25；每级 +4 最高，每 3 级额外 +1 最低 +5 最高
 * - 力量需求 18：首次升级 -1，后续每 2 次升级 -1（最少 10）
 * - 格挡：基础 10 点，每级 +5；英雄回合结束未造成近战攻击伤害时触发（见 TrueShield.onHeroTurnEnd）
 * - 反弹附魔专属资格随 TrueShield 继承获得
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class ColossusShield extends TrueShield {

	{
		image = ItemSpriteSheet.COLOSSUS_SHIELD;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 0.8f;

		tier = 5;
	}

	@Override
	public int min( int lvl ) {
		lvl = Math.max( 0, lvl );
		return 8 + lvl / 3;                     //每 3 级 +1 最低
	}

	@Override
	public int max( int lvl ) {
		lvl = Math.max( 0, lvl );
		return 25 + 4 * lvl + 5 * (lvl / 3);    //每级 +4 最高，每 3 级额外 +5
	}

	@Override
	public int STRReq( int lvl ) {
		int req = 18 - (lvl >= 1 ? 1 : 0)       //首次升级 -1
				- Math.max( 0, (lvl - 1) / 2 ); //后续每 2 次升级 -1
		if (masteryPotionBonus) req -= 2;
		return Math.max( 10, req );
	}

	//格挡值：基础 10，每级 +5
	@Override
	public int blockValue( int lvl ){
		return 10 + 5 * Math.max( 0, lvl );
	}

	//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)
	@Override
	public int value() {
		return Pricing.unified( this, tier, 1.4f );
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
