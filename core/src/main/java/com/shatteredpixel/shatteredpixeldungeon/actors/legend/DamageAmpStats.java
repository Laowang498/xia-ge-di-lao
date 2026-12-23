/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 全局伤害增幅属性统一入口（DamageAmpStats）：
 * - 集中定义「对敌全局伤害增幅」的全部来源与数值，避免各处硬编码；
 * - 目前已接入的传奇天赋来源：
 *     回归基本功 BACK_TO_BASICS  常驻 +35%
 *     坚毅不倒   UNYIELDING      持有坚毅 Buff 时 +15%（仅近战物理结算处除外需注意）
 *     愤怒       WRATH           战士专属，每损失 10% 生命 +5%
 *     机关师专精 SUBCLASS_BODY   建筑学博士 -25% / 机甲驾驶员 -35% 本体对敌伤害（非机甲形态）
 * - 三者相乘得到总倍率；新来源（词条/装备等）以后统一加在这里，供信息栏与战斗结算调用。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.UnyieldingBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;

public final class DamageAmpStats {

	private DamageAmpStats(){
		//工具类：禁止实例化
	}

	/** 回归基本功：常驻 +35% 伤害增幅（未持有返回 0）。 */
	public static float backToBasicsBonus( Hero hero ){
		if (hero == null) return 0f;
		return Dungeon.hasLegendTalent( LegendTalent.BACK_TO_BASICS ) ? 0.35f : 0f;
	}

	/**
	 * 坚毅不倒：持有「坚毅不倒」Buff **且当前血量低于 15%** 时 +15% 伤害增幅（否则 0）。
	 * <p>
	 * 血量门槛与 Buff 自身的移除条件一致（{@link UnyieldingBuff#act()} 在 HP ≥ 15% 时移除）：
	 * 大伤害把血量降到 10% 以下时该伤害降为 1，若此时玩家仍在 15% 以上，本次增益不应生效
	 * （凛系"直到血量高于 15%"）；Buff 的移除要等下一回合 tick，光靠 Buff 存在与否会有一回合空窗。
	 */
	public static float unyieldingBonus( Hero hero ){
		if (hero == null) return 0f;
		if (!Dungeon.hasLegendTalent( LegendTalent.UNYIELDING )) return 0f;
		if (hero.buff( UnyieldingBuff.class ) == null) return 0f;
		return hero.HP < hero.HT * 0.15f ? 0.15f : 0f;
	}

	/** 愤怒（战士专属）：每损失 10% 生命 +5% 伤害增幅（否则 0）。 */
	public static float wrathBonus( Hero hero ){
		if (hero == null || hero.heroClass != HeroClass.WARRIOR) return 0f;
		if (!Dungeon.hasLegendTalent( LegendTalent.WRATH )) return 0f;
		int lostPct = (int)((hero.HT - hero.HP) * 100f / Math.max( 1, hero.HT ));
		int tiers = lostPct / 10;
		return tiers <= 0 ? 0f : 0.05f * tiers;
	}

	/**
	 * 词条·愤怒（65，防具技能词条）：每损失 5% 生命 → 全来源对敌伤害 +值%（与传奇天赋·愤怒同款"按损失血量分档"）。
	 * 与 WRATH 的区别：不限定职业/天赋，只要护甲（或神器位）上有该词条即生效；两者可叠加（各自独立乘区）。
	 */
	public static float affixAngerBonus( Hero hero ){
		if (hero == null) return 0f;
		int value = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.angerPercent();
		if (value <= 0) return 0f;
		int lostPct = (int)((hero.HT - hero.HP) * 100f / Math.max( 1, hero.HT ));
		int tiers = lostPct / 5;
		return tiers <= 0 ? 0f : (value / 100f) * tiers;
	}

	/**
	 * 狂暴战士（战士专精）：每损失 5% 生命 +2% 伤害增幅。
	 * 与「词条·愤怒」属于同一系（按损失血量分档）→ 二者**取较大值**，不叠加（见 {@link #damageAmpMultiplier}）。
	 */
	public static float rageWarriorBonus( Hero hero ){
		if (hero == null || hero.subClass != HeroSubClass.RAGE_WARRIOR) return 0f;
		int lostPct = (int)((hero.HT - hero.HP) * 100f / Math.max( 1, hero.HT ));
		int tiers = lostPct / 5;
		return tiers <= 0 ? 0f : 0.02f * tiers;
	}

	/**
	 * 机关师专精代价：本体对敌伤害下调比例（建筑学博士 25% / 机甲驾驶员 35%；非机甲形态，无专精返回 0）。
	 * 2026-11-28 用户口径：挂在「伤害增幅」同一接口上，覆盖英雄本体造成的全部伤害来源（近战/投掷/法杖/技能）。
	 */
	public static float subclassBodyPenalty( Hero hero ){
		if (hero == null || hero.subClass == null) return 0f;
		//机甲形态不削（用户口径：只削本体，变身后不受影响）
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MorphForm.isMecha( hero )) return 0f;
		if (hero.subClass == HeroSubClass.ENGINEER_ARCHITECT) return 0.25f;
		if (hero.subClass == HeroSubClass.ENGINEER_MECHANIC) return 0.35f;
		return 0f;
	}

	/** 全局伤害增幅总倍率（回归基本功 × 坚毅不倒 × 传奇愤怒 × max(狂暴战士被动, 词条愤怒) × 奇变偶不变 × 机关师专精代价；无任何来源返回 1）。 */
	public static float damageAmpMultiplier( Hero hero ){
		if (hero == null) return 1f;
		//狂暴战士被动与"愤怒词条"同系，取较大值不叠加
		float angerFactor = Math.max( rageWarriorBonus( hero ), affixAngerBonus( hero ) );
		return (1f + backToBasicsBonus( hero ))
				* (1f + unyieldingBonus( hero ))
				* (1f + wrathBonus( hero ))
				* (1f + angerFactor )
				//奇变偶不变（饰品）：战斗奇数回合减幅、偶数回合增幅
				* com.shatteredpixel.shatteredpixeldungeon.items.trinkets.OddEvenTracker.damageFactor( hero )
				//机关师专精：本体伤害代价（乘区末尾，面板显示与实际结算同源）
				* (1f - subclassBodyPenalty( hero ));
	}

	/** 全局伤害增幅百分比整数（信息栏显示用，如 94 表示 +94%）。 */
	public static int damageAmpPercent( Hero hero ){
		return Math.round( (damageAmpMultiplier( hero ) - 1f) * 100f );
	}
}