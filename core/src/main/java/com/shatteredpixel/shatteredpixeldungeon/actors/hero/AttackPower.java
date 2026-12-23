/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 统一「攻击力属性」：把**所有**影响玩家攻击力的来源收敛到一处，分「固定值」与「百分比」两类，
 * 供 ①伤害结算 ②装备描述/属性面板 共同使用，避免各处零散特判导致「描述 ≠ 实际」。
 *
 * 口径（2026-10-15 玩家设定）：
 *  - 词条『攻击力增幅』= 固定值；『投掷伤害加成』= 固定值（仅投掷）；爪类武器折算见 AffixStats（仅武器位）。
 *  - 怪物形态（如蝇群变身 -15%）= 百分比。
 *  - 「需要清楚所有调用攻击力的东西」：武力之戒·武装、拳击手空手被动、霸王血铠近战、攻速充能、
 *    鼠守卫·矛类专精，全部并入本类；结算公式逐条照抄原实现，**数值口径零变化**。
 *  - 消耗型临时增益（PhysicalEmpower 这类"下 N 次攻击"）**不并入**本类：既不计入描述（避免每次开窗就掉层），
 *    也由调用方以 ephemeralFlat 传入结算。
 *  - 描述/面板一律**按变化事件计算**（本类 version 计数器 + 严禁进逐帧 update 路径）。
 *
 * 注：本类只管**物理攻击力**（近战/投掷/空手）。法杖的法术伤害走 AffixStats.magicMultiplier，由法杖描述侧另行合计。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArtifactRecharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Recharging;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfForce;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.DoubleHeadedSpear;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SpecialRangedWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Random;

public final class AttackPower {

	private AttackPower(){
		//工具类：禁止实例化
	}

	/** 攻击作用域：决定哪些来源生效（近战 / 投掷 / 空手）。 */
	public enum Scope {
		MELEE, THROWN, UNARMED
	}

	//======================================================================
	// 版本号：描述/面板缓存用（只在"变化事件"里 invalidate，绝不做逐帧计算）
	//======================================================================

	private static long version = 1L;

	/** 攻击力相关状态发生变化时调用（装备增删、词条增删、天赋升级、形态切换、Buff 增减、换层）。 */
	public static void invalidate(){
		version++;
	}

	public static long version(){
		return version;
	}

	/** 由武器推导作用域：投掷武器 / 特殊远程武器 → THROWN；空手 → UNARMED；其余 → MELEE。 */
	public static Scope scopeOf( Item weapon, boolean fightingUnarmed ){
		if (weapon instanceof MissileWeapon || weapon instanceof SpecialRangedWeapon) return Scope.THROWN;
		if (fightingUnarmed && !(weapon instanceof KindOfWeapon)) return Scope.UNARMED;
		return Scope.MELEE;
	}

	//======================================================================
	// 固定值（乘区之前）
	//======================================================================

	/**
	 * 固定值合计（**乘区之前**的那批）。
	 * 逐项口径与 Hero.damageRoll 原实现一致：
	 *  · 词条·攻击力增幅：武器位 + 护甲位（爪类折算在 AffixStats 内，仅武器位）——**所有作用域**都加；
	 *  · 投掷伤害加成：仅 `MissileWeapon` 本体；
	 *  · 武力之戒·武装加伤 + 霸王血铠近战加伤：仅**近战主段**（`mainSegment`，与"攻击特效只在主段结算"口径一致、
	 *    且 `MissileWeapon` 不吃）；
	 *  · 拳击手空手被动（4~20 + 等级×0.6）：仅**空手**。
	 */
	public static int flatBonus( Hero hero, Item weapon, Scope scope, boolean mainSegment ){
		if (hero == null) return 0;
		int flat = 0;

		//词条·攻击力增幅（原实现在武装/空手两个分支里都会加）
		flat += AffixStats.attackBonus( weapon );

		//投掷伤害加成：投掷物本体（THROWN 作用域），以及**女猎手之弓**（SpiritBow/EnhancedSpiritBow）。
		//弓的射击虽然走投掷链，但作用域仍保持 MELEE（不改 scopeOf）——否则会连带削掉武力之戒·武装/霸王血铠
		//这类"近战主段"加成，属于用户没要求的暗削；故这里只单独补上投掷伤害加成一项。
		if ((scope == Scope.THROWN && (weapon instanceof MissileWeapon || weapon instanceof SpecialRangedWeapon))
				|| weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow){
			flat += AffixStats.throwDamageBonus( weapon );
		}

		//猎人皮甲（2026-11-18）：投掷物伤害 +1 ~ 2+floor(lvl/2)
		if (scope == Scope.THROWN && (weapon instanceof MissileWeapon || weapon instanceof SpecialRangedWeapon)){
			Armor armor = hero.belongings != null ? hero.belongings.armor : null;
			if (armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor){
				flat += com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor
						.throwDamageBonus( armor.buffedLvl() );
			}
		}

		if (scope == Scope.MELEE && mainSegment && !(weapon instanceof MissileWeapon)){
			flat += RingOfForce.armedDamageBonus( hero );
			Armor armor = hero.belongings != null ? hero.belongings.armor : null;
			if (armor instanceof BloodTyrantArmor){
				flat += BloodTyrantArmor.meleeBonus( hero, armor.buffedLvl() );
			}
			//蛮族皮甲（2026-11-18）：近战主段伤害 +floor(lvl/2) ~ 2+lvl
			if (armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor){
				flat += com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor
						.meleeDamageBonus( armor.buffedLvl() );
			}
		}

		if (scope == Scope.UNARMED
				&& hero.heroClass == HeroClass.STRONGMAN
				&& hero.subClass == HeroSubClass.BOXER){
			flat += Random.NormalIntRange( 4, 20 ) + Math.round( hero.lvl * 0.6f );
		}

		return scaleAttackBonus( weapon, flat );
	}

	/**
	 * 攻击力加成缩放：双头槊（2阶）两击都只吃 40% 攻击力加成（2026-11-03 玩家设定）。
	 * 只缩放 AttackPower 汇总的固定加成（词条·攻击力增幅 / 武力之戒·武装 / 霸王血铠 / 矛类专精），
	 * 武器本体伤害、乘区与消耗型临时增益不受影响。
	 * 描述合计（totalFrom）同样经过本方法，保证「描述 = 实际」。
	 */
	private static int scaleAttackBonus( Item weapon, int bonus ){
		if (weapon instanceof DoubleHeadedSpear){
			return Math.round( bonus * DoubleHeadedSpear.ATTACK_POWER_SCALE );
		}
		return bonus;
	}

	/** 区间版 scaleAttackBonus：明细面板按实际生效值显示（描述 = 实际）。 */
	private static int[] scaleRange( Item weapon, int[] r ){
		if (weapon instanceof DoubleHeadedSpear){
			return new int[]{
				Math.round( r[0] * DoubleHeadedSpear.ATTACK_POWER_SCALE ),
				Math.round( r[1] * DoubleHeadedSpear.ATTACK_POWER_SCALE ) };
		}
		return r;
	}

	/**
	 * 固定值合计（**乘区之后**的那批）：鼠守卫·矛类专精（名字含"矛"的武器额外伤害）。
	 * 原实现把它放在形态乘区之后，故独立成一档，保证数值零变化。
	 */
	public static int postFlatBonus( Hero hero, Item weapon, Scope scope ){
		if (hero == null) return 0;
		//用**本次攻击的实际武器**判定（竹矛等投掷矛在描述/延迟结算时 attackingWeapon() 会回落到主剑）
		return scaleAttackBonus( weapon, MobTalentFuncs.spearFlatBonus( hero, weapon ) );
	}

	//======================================================================
	// 百分比 / 乘区
	//======================================================================

	/**
	 * 真正的乘区：变怪物形态攻击力百分比（蝇群 -20% / 超巨型史莱姆 -25% 等）。
	 * 原实现对**所有作用域**（含投掷、空手）都乘，故此处不加作用域门槛。
	 */
	public static float formMultiplier( Hero hero ){
		if (hero == null) return 1f;
		return MobFormHooks.meleeDamageMultiplier( hero );
	}

	/**
	 * 攻速充能加成（天赋 WEAPON_RECHARGING + 充能 Buff）。
	 * ⚠ 原式为 `dmg = round(dmg*1.025 + 0.025*天赋点)` —— 第二项是**加在乘区外的常数**，
	 * 因此不能折进 formMultiplier，必须保留为独立一步（否则数值会变）。
	 */
	public static int applyRecharging( Hero hero, int dmg ){
		if (hero == null) return dmg;
		if (hero.heroClass != HeroClass.DUELIST
				&& hero.hasTalent( Talent.WEAPON_RECHARGING )
				&& (hero.buff( Recharging.class ) != null || hero.buff( ArtifactRecharge.class ) != null)){
			return Math.round( dmg * 1.025f + 0.025f * hero.pointsInTalent( Talent.WEAPON_RECHARGING ) );
		}
		return dmg;
	}

	//======================================================================
	// 统一结算
	//======================================================================

	/**
	 * 结算入口：`基础掷点 + 固定值 → 攻速充能步 → ×形态百分比 → + 乘区后的固定值 → 钳制 ≥1`。
	 *
	 * @param ephemeralFlat 消耗型临时增益（如 PhysicalEmpower.dmgBoost），仅结算时传入，不计入描述
	 */
	public static int apply( int base, Hero hero, Item weapon, Scope scope, boolean mainSegment, int ephemeralFlat ){
		int dmg = base + flatBonus( hero, weapon, scope, mainSegment ) + ephemeralFlat;
		dmg = applyRecharging( hero, dmg );
		float form = formMultiplier( hero );
		if (form != 1f){
			dmg = Math.round( dmg * form );
		}
		//传奇天赋·亮剑：攻击力提升（仅武器攻击：近战/投掷/弓；空手不吃）
		if (scope != Scope.UNARMED){
			float brightSword = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BrightSwordMark
					.damageMultiplier( hero );
			if (brightSword != 1f){
				dmg = Math.round( dmg * brightSword );
			}
		}
		//狙击守卫 −25% / 开拓者机器人 −10%：仅真正近战/空手；弓射击虽走 MELEE 作用域但不算近战
		if (scope != Scope.THROWN
				&& !(weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow)){
			float meleeOnly = MobFormHooks.meleeOnlyDamageMultiplier( hero );
			if (meleeOnly != 1f){
				dmg = Math.round( dmg * meleeOnly );
			}
		}
		//投掷作用域专属乘区（2026-10-19 冰霜史莱姆形态：你造成的投掷物伤害 −15%；其余 = 1f）
		if (scope == Scope.THROWN){
			float thrown = MobFormHooks.thrownDamageMultiplier( hero );
			if (thrown != 1f){
				dmg = Math.round( dmg * thrown );
			}
		}
		dmg += postFlatBonus( hero, weapon, scope );
		//词条挑战·负数模式：最终伤害钳制 ≥1（攻击力/投掷/空手可为负）
		if (dmg < 1) dmg = 1;
		return dmg;
	}

	//======================================================================
	// 非英雄单位（怪物 / 召唤物）：面板与结算同源
	//======================================================================

	/**
	 * 召唤物攻击增幅（倍率）：非召唤单位返回 1f。
	 * 结算（`Char.attack`）与信息面板（`WndInfoMob.rollRange`）都走这里 ⇒ 面板不再与实际脱节。
	 */
	public static float summonMultiplier( Char ch ){
		if (ch == null || !SummonRingFuncs.isSummon( ch )) return 1f;
		return SummonRing.attackAmplification();
	}

	/** 召唤物平攻击加成（石巨人玩偶）；非召唤单位返回 0。 */
	public static int summonFlatAttack( Char ch ){
		if (ch == null || !SummonRingFuncs.isSummon( ch )) return 0;
		return com.shatteredpixel.shatteredpixeldungeon.items.trinkets.StoneGolemDoll.summonAttackBonus();
	}

	/** 结算用：把召唤物增幅作用到伤害上（口径与 `SummonRingFuncs.applyAttackBonus` 完全一致）。 */
	public static float applySummonBonus( Char ch, float dmg ){
		return SummonRingFuncs.applyAttackBonus( ch, dmg );
	}

	/** 怪物词条（mobaffix）攻击区间固定加成：`maxEnd=true` 取最大端口径、否则取最小端。 */
	public static int mobAffixFlat( Mob mob, boolean maxEnd ){
		if (mob == null) return 0;
		return maxEnd ? MobAffixFuncs.attackBonusMax( mob ) : MobAffixFuncs.attackBonusMin( mob );
	}

	//======================================================================
	// 描述用（按变化事件计算；不消耗随机数、不触发副作用）
	//======================================================================

	/** 取值区间的小回调（避免 lambda 与项目其它风格混用）。 */
	private interface Roll {
		int get();
	}

	/** 用 Random 区间捕获机制取一段随机来源的 [min,max]（不消耗随机数、不影响随机流）。 */
	private static int[] capture( Roll roll ){
		Random.beginRangeCapture();
		int[] r = null;
		try {
			roll.get();
		} finally {
			//begin/end 必须成对：无论是否异常都恰好收尾一次
			r = Random.endRangeCapture();
		}
		return r;
	}

	/**
	 * 描述用伤害区间（**不含消耗型临时增益**，如"下 N 次攻击"的物理强化）：
	 * 基础掷点区间 + 固定值（按端捕获）+ 攻速充能步 + 形态百分比 + 乘区后固定值 → 钳制 ≥1。
	 * 返回 null 表示该物品/角色不支持区间计算（调用方自行回退）。
	 */
	public static int[] range( Item weapon, Hero hero, Scope scope ){
		if (hero == null || !(weapon instanceof KindOfWeapon)) return null;

		final KindOfWeapon kw = (KindOfWeapon) weapon;

		//① 基础掷点区间
		int[] base = capture( () -> kw.damageRoll( hero ) );
		if (base == null){
			//基础掷点不是随机来源（固定值武器）→ 退化为单点
			int v = kw.damageRoll( hero );
			base = new int[]{ v, v };
		}
		return totalFrom( weapon, hero, scope, base[0], base[1] );
	}

	/**
	 * 描述用合计（**由调用方给定基础区间**）。
	 * ⚠ 武器侧请务必传「augment 折算后」的基础区间（与 `stats_known` 显示口径一致）：
	 * 因为区间捕获 `recordRange` 记的是 `NormalIntRange` 的**原始**上下限，
	 * 而 `Weapon.damageRoll` 里的 `augment.damageFactor` 是**掷点之后**才乘的、捕获看不到，直接取 `range()` 会漏掉 augment。
	 */
	public static int[] totalFrom( Item weapon, Hero hero, Scope scope, int baseMin, int baseMax ){
		if (hero == null) return null;
		//电磁枪（2026-11-02）：链伤害只吃 50% 攻击力增幅（口径同 Hero.damageRoll），描述按折算后显示
		if (weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ChainGun){
			int bonus = AffixStats.attackBonus(weapon);
			return new int[]{ Math.max(1, baseMin + bonus), Math.max(1, baseMax + bonus) };
		}
		//② 乘区前固定值区间（含随机来源：武力之戒/霸王血铠/矛类按端累加）
		int[] flat = probe( () -> flatBonus( hero, weapon, scope, true ) );
		//③ 乘区后固定值区间
		int[] post = probe( () -> postFlatBonus( hero, weapon, scope ) );

		return new int[]{
				endValue( weapon, baseMin, flat[0], post[0], hero, scope ),
				endValue( weapon, baseMax, flat[1], post[1], hero, scope )
		};
	}

	/** 单端合成：+固定值 → 攻速充能步 → ×形态 → ×投掷乘区 → +乘区后固定值 → 钳制 ≥1。 */
	private static int endValue( Item weapon, int base, int flat, int post, Hero hero, Scope scope ){
		int dmg = base + flat;
		dmg = applyRecharging( hero, dmg );
		float form = formMultiplier( hero );
		if (form != 1f) dmg = Math.round( dmg * form );
		//传奇天赋·亮剑：攻击力提升（仅武器攻击：近战/投掷/弓；空手不吃）
		if (scope != Scope.UNARMED){
			float brightSword = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BrightSwordMark
					.damageMultiplier( hero );
			if (brightSword != 1f) dmg = Math.round( dmg * brightSword );
		}
		//狙击守卫：近战伤害 −25%（仅真正近战/空手；弓射击不算近战）
		if (scope != Scope.THROWN
				&& !(weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow)){
			float meleeOnly = MobFormHooks.meleeOnlyDamageMultiplier( hero );
			if (meleeOnly != 1f) dmg = Math.round( dmg * meleeOnly );
		}
		if (scope == Scope.THROWN){
			float thrown = MobFormHooks.thrownDamageMultiplier( hero );
			if (thrown != 1f) dmg = Math.round( dmg * thrown );
		}
		dmg += post;
		if (dmg < 1) dmg = 1;
		return dmg;
	}

	/**
	 * 取某来源的 [min,max]：**不消耗随机数**。
	 * 若该来源本身不含随机数（捕获返回 null），则再次直接调用取值——此时不存在消耗随机流的问题。
	 */
	private static int[] probe( Roll roll ){
		int[] r = capture( roll );
		if (r != null) return r;
		int v = roll.get();
		return new int[]{ v, v };
	}

	/** 区间文本：两端相同时显示单值，不同时显示 `min~max`。 */
	private static String rangeText( int[] r ){
		return r[0] == r[1] ? String.valueOf( r[0] ) : r[0] + "~" + r[1];
	}

	/**
	 * 加成明细串（供描述括注，如「词条攻击力 +3 / 怪物形态 ×0.85」；无加成时返回空串）。
	 * 全程走 probe/capture ⇒ **绝不消耗随机数**，可安全地在描述构建时反复调用。
	 */
	public static String detail( Item weapon, Hero hero, Scope scope ){
		if (hero == null) return "";
		StringBuilder sb = new StringBuilder();

		//传奇天赋·亮剑：攻击力倍率（仅武器攻击：近战/投掷/弓）
		if (scope != Scope.UNARMED){
			float brightSword = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BrightSwordMark
					.damageMultiplier( hero );
			if (brightSword != 1f){
				append( sb, "亮剑 ×" + Math.round( brightSword * 100 ) + "%" );
			}
		}

		int[] affix = scaleRange( weapon, probe( () -> AffixStats.attackBonus( weapon ) ) );
		if (affix[0] != 0 || affix[1] != 0){
			append( sb, Messages.get( AttackPower.class, "detail_attack_affix", rangeText( affix ) ) );
		}

		//投掷伤害加成（含女猎手之弓 / 特殊远程武器，与 flatBonus 同一条件）
		if ((scope == Scope.THROWN && (weapon instanceof MissileWeapon || weapon instanceof SpecialRangedWeapon))
				|| weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow){
			int[] th = scaleRange( weapon, probe( () -> AffixStats.throwDamageBonus( weapon ) ) );
			if (th[0] != 0 || th[1] != 0){
				append( sb, Messages.get( AttackPower.class, "detail_throw", rangeText( th ) ) );
			}
		}

		//猎人皮甲：投掷物伤害加成（仅投掷物本体）
		if (scope == Scope.THROWN && (weapon instanceof MissileWeapon || weapon instanceof SpecialRangedWeapon)){
			Armor armor = hero.belongings != null ? hero.belongings.armor : null;
			if (armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor){
				int lvl = armor.buffedLvl();
				int[] hunter = scaleRange( weapon, probe( () ->
						com.shatteredpixel.shatteredpixeldungeon.items.armor.HunterLeatherArmor.throwDamageBonus( lvl ) ) );
				if (hunter[0] != 0 || hunter[1] != 0){
					append( sb, Messages.get( AttackPower.class, "detail_hunter", rangeText( hunter ) ) );
				}
			}
		}

		if (scope == Scope.MELEE && !(weapon instanceof MissileWeapon)){
			int[] force = scaleRange( weapon, probe( () -> RingOfForce.armedDamageBonus( hero ) ) );
			if (force[0] != 0 || force[1] != 0){
				append( sb, Messages.get( AttackPower.class, "detail_force", rangeText( force ) ) );
			}
			Armor armor = hero.belongings != null ? hero.belongings.armor : null;
			if (armor instanceof BloodTyrantArmor){
				int lvl = armor.buffedLvl();
				int[] tyrant = scaleRange( weapon, probe( () -> BloodTyrantArmor.meleeBonus( hero, lvl ) ) );
				if (tyrant[0] != 0 || tyrant[1] != 0){
					append( sb, Messages.get( AttackPower.class, "detail_tyrant", rangeText( tyrant ) ) );
				}
			}
			//蛮族皮甲：近战主段伤害加成
			if (armor instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor){
				int lvl = armor.buffedLvl();
				int[] barbarian = scaleRange( weapon, probe( () ->
						com.shatteredpixel.shatteredpixeldungeon.items.armor.BarbarianLeatherArmor.meleeDamageBonus( lvl ) ) );
				if (barbarian[0] != 0 || barbarian[1] != 0){
					append( sb, Messages.get( AttackPower.class, "detail_barbarian", rangeText( barbarian ) ) );
				}
			}
		}

		if (scope == Scope.UNARMED
				&& hero.heroClass == HeroClass.STRONGMAN
				&& hero.subClass == HeroSubClass.BOXER){
			append( sb, Messages.get( AttackPower.class, "detail_boxer",
					Math.round( 4 + hero.lvl * 0.6f ) + "~" + Math.round( 20 + hero.lvl * 0.6f ) ) );
		}

		int[] spear = scaleRange( weapon, probe( () -> MobTalentFuncs.spearFlatBonus( hero, weapon ) ) );
		if (spear[0] != 0 || spear[1] != 0){
			append( sb, Messages.get( AttackPower.class, "detail_spear", rangeText( spear ) ) );
		}

		float form = formMultiplier( hero );
		if (form != 1f) append( sb, Messages.get( AttackPower.class, "detail_form", String.format( "%.2f", form ) ) );

		//狙击守卫 −25% / 开拓者机器人 −10%：仅真正近战/空手；弓射击不算近战
		if (scope != Scope.THROWN
				&& !(weapon instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow)){
			float meleeOnly = MobFormHooks.meleeOnlyDamageMultiplier( hero );
			if (meleeOnly != 1f){
				append( sb, Messages.get( AttackPower.class, "detail_form", String.format( "%.2f", meleeOnly ) ) );
			}
		}

		//投掷作用域专属乘区（冰霜史莱姆形态）：描述同步
		if (scope == Scope.THROWN){
			float thrown = MobFormHooks.thrownDamageMultiplier( hero );
			if (thrown != 1f) append( sb, Messages.get( AttackPower.class, "detail_form", String.format( "%.2f", thrown ) ) );
		}

		if (hero.heroClass != HeroClass.DUELIST
				&& hero.hasTalent( Talent.WEAPON_RECHARGING )
				&& (hero.buff( Recharging.class ) != null || hero.buff( ArtifactRecharge.class ) != null)){
			append( sb, Messages.get( AttackPower.class, "detail_recharge" ) );
		}
		return sb.toString();
	}

	private static void append( StringBuilder sb, String part ){
		if (part == null || part.isEmpty()) return;
		if (sb.length() > 0) sb.append( " / " );
		sb.append( part );
	}
}
