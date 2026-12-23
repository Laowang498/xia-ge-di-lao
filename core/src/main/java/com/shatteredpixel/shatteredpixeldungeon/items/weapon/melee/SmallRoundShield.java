/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 圆形小单手盾：2阶近战武器（2026-11-04 新增）。
 * - 基础伤害 2~12；每级 +2 最高，每 3 级额外 +1 最低 +2 最高
 * - 力量需求 12：首次升级 -1，后续每 2 次升级 -1（最少 10）
 * - 格挡：基础 5 点，每级 +2；英雄回合结束未造成近战攻击伤害时触发（见 TrueShield.onHeroTurnEnd）
 * - 反弹附魔专属资格随 TrueShield 继承获得
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class SmallRoundShield extends TrueShield {

	{
		image = ItemSpriteSheet.SMALL_ROUND_SHIELD;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1f;

		tier = 2;
	}

	@Override
	public int min( int lvl ) {
		lvl = Math.max( 0, lvl );
		return 2 + lvl / 3;                     //每 3 级 +1 最低
	}

	@Override
	public int max( int lvl ) {
		lvl = Math.max( 0, lvl );
		return 12 + 2 * lvl + 2 * (lvl / 3);    //每级 +2 最高，每 3 级额外 +2
	}

	@Override
	public int STRReq( int lvl ) {
		int req = 12 - (lvl >= 1 ? 1 : 0)       //首次升级 -1
				- Math.max( 0, (lvl - 1) / 2 ); //后续每 2 次升级 -1
		if (masteryPotionBonus) req -= 2;
		return Math.max( 10, req );
	}

	//格挡值：基础 5，每级 +2
	@Override
	public int blockValue( int lvl ){
		return 5 + 2 * Math.max( 0, lvl );
	}

	//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)
	@Override
	public int value() {
		return Pricing.unified( this, tier, 1.1f );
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
