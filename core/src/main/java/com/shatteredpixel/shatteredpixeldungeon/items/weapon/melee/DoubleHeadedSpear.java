/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 双头槊：2 阶近战武器（2026-11-01 新增）。
 * 基础伤害 2~5、力量需求 12；每级 +1 最小 / +2 最大；
 * 首次升级 -1 力量需求，此后每 2 次升级再 -1（至少 10）。
 *
 * 特性[双头连击]：每次普通近战攻击后额外追加 1 次攻击，
 * 追加攻击造成 100% 伤害，但攻击特效只按 50% 结算（复用 attackProcScale 链路）。
 * 攻击力加成（词条/武力之戒/霸王血铠等 AttackPower 固定值）：两击都只按 40% 结算。
 *
 * 来源：所有可掉落 2 阶武器的位置。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class DoubleHeadedSpear extends NoAbilityWeapon {

	public static final int BASE_MIN = 2;
	public static final int BASE_MAX = 5;
	public static final int BASE_STR = 12;

	//追加攻击的攻击特效系数（伤害仍为 100%）
	public static final float SECOND_HIT_PROC_SCALE = 0.5f;

	//攻击力加成缩放：两击都只吃 40% 攻击力加成（2026-11-03 玩家设定，见 AttackPower.scaleAttackBonus）
	public static final float ATTACK_POWER_SCALE = 0.4f;

	{
		image = ItemSpriteSheet.DOUBLE_HEADED_SPEAR;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.1f;

		tier = 2;
	}

	@Override
	public int min( int lvl ) {
		return BASE_MIN + lvl;
	}

	@Override
	public int max( int lvl ) {
		return BASE_MAX + 2 * lvl;
	}

	//力量需求：12；首次升级 -1，每 2 次升级再 -1（至少 10）
	@Override
	public int STRReq( int lvl ) {
		int req = BASE_STR - (lvl >= 1 ? 1 : 0);
		if (lvl >= 2) req -= lvl / 2;
		if (masteryPotionBonus) req -= 2;
		return Math.max(10, req);
	}

	public static DoubleHeadedSpear equippedDoubleHeadedSpear( Hero hero ) {
		if (hero == null) return null;
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		return wep instanceof DoubleHeadedSpear ? (DoubleHeadedSpear) wep : null;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)
		return Pricing.unified( this, tier, 1.0f );
	}
}
