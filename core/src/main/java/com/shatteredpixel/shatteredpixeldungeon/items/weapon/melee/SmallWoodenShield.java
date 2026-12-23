/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 普通小木盾：1阶近战武器。
 * - 基础伤害 1~8（每级 +1 最低 / +1 最高），力量需求 10（常量）
 * - 特技（2026-11-04 触发逻辑改造）：英雄回合结束时若未造成近战攻击伤害，可获得 3 点格挡（每级 +1），
 *   格挡持续到自己下回合开始，触发即刷新为满值；力量不达标时无法格挡（与真盾牌一致）。
 * - 不继承真盾牌（不带反弹附魔专属资格）；但对"盾牌"类判定（持盾勇士被动/掷盾）有效。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class SmallWoodenShield extends MeleeWeapon implements TurnEndBlockShield {

	{
		image = ItemSpriteSheet.SMALL_WOODEN_SHIELD;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1f;

		tier = 1;
	}

	//武技：原版盾类「护卫」
	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		RoundShield.guardAbility(hero, 5+buffedLvl(), this);
	}

	@Override
	public String abilityInfo() {
		if (levelKnown){
			return Messages.get(this, "ability_desc", 5+buffedLvl());
		} else {
			return Messages.get(this, "typical_ability_desc", 5);
		}
	}

	@Override
	public String upgradeAbilityStat(int level) {
		return Integer.toString(5 + level);
	}

	@Override
	public int min( int lvl ) {
		lvl = Math.max( 0, lvl );
		return 1 + lvl;      //每级 +1 最低
	}

	@Override
	public int max( int lvl ) {
		lvl = Math.max( 0, lvl );
		return 8 + lvl;      //每级 +1 最高
	}

	@Override
	public int STRReq( int lvl ) {
		return 10;           //常量 10，不随等级降低
	}

	//格挡值：基础 3，每级 +1
	public int blockValue(){
		return blockValue( buffedLvl() );
	}

	public static int blockValue( int lvl ){
		return 3 + Math.max( 0, lvl );
	}

	//描述与机制说明：以"格挡值"为参数（未鉴定时不显数字）
	@Override
	public String statsInfo(){
		if (isIdentified()){
			return Messages.get( this, "stats_desc", blockValue() );
		} else {
			return Messages.get( this, "typical_stats_desc" );
		}
	}

	//格挡触发统一走 TrueShield.onHeroTurnEnd（英雄回合结束判定），本类不再持有独立触发入口。
}