/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 不朽斗篷 / 始祖不朽斗篷：共享计算与战斗挂钩入口（自定义护甲）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VampireBodyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VampireBodyCooldown;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

/**
 * 不朽斗篷 / 始祖不朽斗篷的共享数值与效果入口。
 *
 * <p>设计口径（用户批准）：
 * <ul>
 *   <li>吸血＝原版口径（按实际掉血，走 {@link LifestealFatigue#heal}，受吸血疲劳/重伤限制）；
 *       百分比 = min(50, (当前最大生命 / 30) * 2)，即"每 30 点最大生命提升 2%，最多 50%"。</li>
 *   <li>吸血鬼之躯（始祖斗篷主动技）：3 回合内受到的非魔法伤害与火焰伤害转为治疗（治疗量 = 当次伤害）。</li>
 *   <li>致命伤害自动释放：技能不在冷却、且无自保手段（背包无护身符）时自动开启（参考白银狮子头）。</li>
 *   <li>50 回合未吸血惩罚：见 {@link ImmortalThirstBuff}。</li>
 * </ul>
 */
public final class ImmortalCloakFuncs {

	private ImmortalCloakFuncs(){}

	/** 基础力量需求 */
	public static final int BASE_STR_IMMORTAL = 14;
	public static final int BASE_STR_ANCESTOR = 16;
	/** 力量需求下限 */
	public static final int STR_MIN = 11;

	/** 力量需求：首次升级 -1，之后每 3 级 -1，最低 11 */
	public static int strReq( int base, int lvl ) {
		return Math.max( STR_MIN, base - (lvl > 0 ? 1 : 0) - lvl / 3 );
	}

	/** 防御上下限：0~2 起，每级 +1 最小、+2 最大 */
	public static int drMin( int lvl ) {
		return lvl;
	}

	public static int drMax( int lvl ) {
		return 2 + 2 * lvl;
	}

	/** 不朽斗篷最大生命加成：10 + 每级 5 */
	public static int htBoostImmortal( int lvl ) {
		return 10 + 5 * lvl;
	}

	/** 始祖斗篷最大生命加成：20 + 每级 8 */
	public static int htBoostAncestor( int lvl ) {
		return 20 + 8 * lvl;
	}

	/** 按当前护甲类型返回最大生命加成（供 Hero.updateHT 统一调用） */
	public static int HTBoost( Armor armor ) {
		if (armor == null) return 0;
		if (armor instanceof AncestorImmortalCloak) return htBoostAncestor( armor.buffedLvl() );
		return htBoostImmortal( armor.buffedLvl() );
	}

	/** 装备提供的吸血百分比（含 50% 封顶；不含始祖斗篷的额外治疗加成） */
	public static int lifestealPct( Hero hero ) {
		if (hero == null) return 0;
		return lifestealPctForHT( hero.HT );
	}

	/** 由最大生命值换算吸血百分比：min(50, (HT/30)*2)（升级预览与 info 共用同一口径） */
	public static int lifestealPctForHT( int ht ) {
		if (ht <= 0) return 0;
		return Math.min( 50, (ht / 30) * 2 );
	}

	/** 始祖斗篷的额外治疗加成：生命 < 30% 时 +10%；每级 +2%、至多 +35% */
	public static int ancestorHealBonusPct( Hero hero, int lvl ) {
		if (hero == null) return 0;
		int pct = 0;
		if (hero.HT > 0 && hero.HP * 100 < hero.HT * 30) pct += 10;
		pct += Math.min( 35, 2 * lvl );
		return pct;
	}

	public static boolean wearingImmortal( Hero hero ) {
		return hero != null && hero.belongings != null
				&& hero.belongings.armor instanceof ImmortalCloak;
	}

	public static boolean wearingAncestor( Hero hero ) {
		return hero != null && hero.belongings != null
				&& hero.belongings.armor instanceof AncestorImmortalCloak;
	}

	/**
	 * 是否处于饥饿状态（用户口径 2026-10-19）：饥饿时「吸血鬼之躯」无法生效
	 * —— 口径与既有「饥饿/吸血疲劳禁止吸血」（{@link LifestealFatigue#blocked}）完全一致。
	 */
	public static boolean isStarving( Hero hero ) {
		if (hero == null) return false;
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger h =
				hero.buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger.class );
		return h != null && h.isHungry();
	}

	/** 是否携带（装备或背包）不朽斗篷（伯爵出现条件用） */
	public static boolean carryingImmortalCloak( Hero hero ) {
		if (hero == null || hero.belongings == null) return false;
		if (hero.belongings.armor instanceof ImmortalCloak
				|| hero.belongings.armor instanceof AncestorImmortalCloak) return true;
		return hero.belongings.getItem( ImmortalCloak.class ) != null;
	}

	/**
	 * 英雄攻击命中后的护甲吸血。
	 * 由 {@code Char.attack} 在既有词条吸血之后调用；hpLost = 本次造成的实际掉血。
	 */
	public static void onHeroAttackDealt( Hero hero, int hpLost ) {
		if (hero == null || hpLost <= 0 || !hero.isAlive()) return;
		if (hero.belongings == null) return;

		boolean ancestor = hero.belongings.armor instanceof AncestorImmortalCloak;
		boolean immortal = hero.belongings.armor instanceof ImmortalCloak;
		if (!ancestor && !immortal) return;

		int lvl = hero.belongings.armor.buffedLvl();
		int pct = lifestealPct( hero );
		if (ancestor) pct += ancestorHealBonusPct( hero, lvl );
		if (pct <= 0) return;

		int amount = Math.round( hpLost * (pct / 100f) );
		if (amount <= 0) return;

		int healed = LifestealFatigue.heal( hero, amount );
		if (healed <= 0) return;

		if (hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "+" + healed );
		}
		//始祖斗篷：吸血回复量用于缩短"吸血鬼之躯"冷却（每 20 点减 1 回合，余数累计），并清零"未吸血计时"
		if (ancestor) {
			VampireBodyCooldown.addLifestealHeal( hero, healed );
			ImmortalThirstBuff.reset( hero );
		}
	}

	/** 火焰伤害来源判定（与 BossAffixFuncs.damageType 同口径，另含火焰陷阱） */
	public static boolean isFireSource( Object src ) {
		return src instanceof Burning
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.BurningTrap;
	}

	/** 吸血鬼之躯可转化的伤害：非魔法伤害 或 火焰伤害 */
	public static boolean convertible( Object src ) {
		boolean magic = src != null && AntiMagic.RESISTS.contains( src.getClass() );
		return !magic || isFireSource( src );
	}

	/**
	 * 伤害转治疗（技能生效期间）。返回处理后的伤害（已转为治疗则返回 0）。
	 * 由 {@code Char.damage} 在扣血之前调用。
	 */
	public static int convertDamageToHeal( Hero hero, int dmg, Object src ) {
		if (hero == null || dmg <= 0) return dmg;
		if (!wearingAncestor( hero )) return dmg;
		if (hero.buff( VampireBodyBuff.class ) == null) return dmg;
		if (!convertible( src )) return dmg;
		//饥饿时"吸血鬼之躯"无法生效（用户口径 2026-10-19）：本回合伤害照常结算
		if (isStarving( hero )) return dmg;

		hero.heal( dmg );
		if (hero.sprite != null) {
			hero.sprite.showStatus( CharSprite.POSITIVE, "+" + dmg );
		}
		//技能转化的回血同样视为"有血可饮"：清零不朽之渴计时（但不参与技能冷却缩减——那是"吸血"专属）
		ImmortalThirstBuff.reset( hero );
		return 0;
	}

	/**
	 * 致命伤害自动释放「吸血鬼之躯」（参考白银狮子头口径）：
	 * 技能不在冷却 + 无自保手段（背包无护身符）时自动开启，并把本次致命伤害转为治疗。
	 */
	public static int triggerFatal( Hero hero, int dmg, Object src ) {
		if (hero == null || dmg < hero.HP) return dmg;
		if (!wearingAncestor( hero )) return dmg;
		//饥饿时无法生效（用户口径 2026-10-19）：连同"致命自动释放"一并拦下，照常承受致死伤害
		if (isStarving( hero )) return dmg;
		//冷却中：不能自动触发（照常承受致死伤害）
		if (hero.buff( VampireBodyCooldown.class ) != null) return dmg;
		//有复活手段（护身符）：交给它，不消耗技能
		if (hero.belongings != null && hero.belongings.getItem( Ankh.class ) != null) return dmg;
		if (Dungeon.hero == null) return dmg;

		AncestorImmortalCloak.activateVampireBody( hero );
		GLog.w( Messages.get( AncestorImmortalCloak.class, "auto_body" ) );

		if (convertible( src )) {
			hero.heal( dmg );
			if (hero.sprite != null) {
				hero.sprite.showStatus( CharSprite.POSITIVE, "+" + dmg );
			}
			ImmortalThirstBuff.reset( hero );
			return 0;
		}
		return dmg;
	}
}
