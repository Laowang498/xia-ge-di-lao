/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 始祖不朽斗篷：5 阶自定义护甲（不朽斗篷的进化形态，绑定且带主动技能）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ImmortalThirstBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LifestealFatigue;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VampireBodyBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VampireBodyCooldown;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 始祖不朽斗篷：5 阶护甲，不朽斗篷吸收伯爵之血后的进化形态。
 *
 * <p>特性：
 * <ul>
 *   <li>抵挡 0~2（每级 +1 最小 / +2 最大）；力量需求 16（首次升级 -1，每 3 级再 -1，最低 11）。</li>
 *   <li>最大生命 20（每级 +8）；每 30 点最大生命 2% 吸血（至多 50%）。</li>
 *   <li>生命低于 30% 时吸血治疗量 +10%；每级额外 +2% 治疗量（至多 +35%）。</li>
 *   <li><b>无法脱下、不可被嬗变/变化</b>：它已融入血脉。</li>
 *   <li>主动技「吸血鬼之躯」：3 回合内受到的非魔法伤害与火焰伤害转为治疗；
 *       冷却 500 回合，吸血每回复 20 血量减少 1 回合冷却。</li>
 *   <li>技能不在冷却且受到致命伤害且无自保手段时自动释放（参考白银狮子头）。</li>
 *   <li>超过 50 回合未吸血：每回合扣除 max(2, 2%最大生命)，不致死。</li>
 * </ul>
 */
public class AncestorImmortalCloak extends Armor {

	{
		image = ItemSpriteSheet.ANCESTOR_CLOAK;
	}

	/** 主动技按钮动作名 */
	public static final String AC_VAMPIRE_BODY = "vampire_body";
	/** 技能冷却总回合数 */
	public static final float BODY_COOLDOWN = 500f;

	public AncestorImmortalCloak() {
		super( 5 );
	}

	@Override
	public int DRMin( int lvl ) {
		return ImmortalCloakFuncs.drMin( lvl );
	}

	@Override
	public int DRMax( int lvl ) {
		return ImmortalCloakFuncs.drMax( lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//肌肉记忆合剂：在原有下限（11）之上再 -2，最低 1
		return applyMasteryPotion( ImmortalCloakFuncs.strReq( ImmortalCloakFuncs.BASE_STR_ANCESTOR, lvl ) );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 2.0f );
	}

	@Override
	public Item upgrade() {
		super.upgrade();
		if (isEquipped( Dungeon.hero )) {
			Dungeon.hero.updateHT( false );
		}
		return this;
	}

	@Override
	public String info() {
		String info = super.info();
		int lvl = buffedLvl();
		Hero hero = Dungeon.hero;
		info += "\n" + Messages.get( this, "effect",
				DRMin( lvl ) + "~" + DRMax( lvl ),        //%1$s 当前防御区间
				STRReq( lvl ),                           //%2$d 力量需求
				ImmortalCloakFuncs.htBoostAncestor( lvl ),//%3$d 最大生命加成
				ImmortalCloakFuncs.lifestealPct( hero ),  //%4$d 当前吸血%
				ImmortalCloakFuncs.ancestorHealBonusPct( hero, lvl ), //%5$d 吸血额外治疗量%
				(int) BODY_COOLDOWN,                      //%6$d 技能冷却回合
				//「始祖之血」是本装备自带的固定规则 ⇒ 直接取常量（不能走 thresholdFor/turnsFor：
				//那两者按"本人是否穿着斗篷"判定，在图鉴等非穿戴语境下会回落到 120%/20，导致描述自相矛盾）
				Math.round( LifestealFatigue.ANCESTOR_THRESHOLD * 100 ), //%7$d 吸血疲劳阈值%
				LifestealFatigue.FATIGUE_TURNS / 2 );     //%8$d 吸血疲劳持续回合
		return info;
	}

	// ==================== 绑定：无法脱下 ====================

	/**
	 * 无法脱下：斗篷已融入血脉（含内部系统的卸甲请求，一律拒绝）。
	 * 说明：本甲为"进化形态"，卸甲被拒属于设计预期，不会造成死锁（装备槽始终有效）。
	 */
	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		GLog.w( Messages.get( this, "locked" ) );
		return false;
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok) {
			Buff.affect( hero, ImmortalThirstBuff.class );
			hero.updateHT( false );
		}
		return ok;
	}

	/**
	 * 二次保险：装备 / 读档恢复路径也挂一次渴血计时（Buff.affect 幂等，不会重复叠加）。
	 * 计时本身只在「未穿始祖斗篷」时由 ImmortalThirstBuff.act() 自行移除。
	 */
	@Override
	public void activate( Char ch ) {
		super.activate( ch );
		if (ch instanceof Hero) {
			Buff.affect( (Hero) ch, ImmortalThirstBuff.class );
		}
	}

	// ==================== 进化：继承等级与词条 ====================

	/**
	 * 由不朽斗篷进化而来：继承强化等级、鉴定状态、诅咒状态与全部词条
	 * （词条值、词条冷却剩余回合、词条上限惩罚）。
	 */
	public static AncestorImmortalCloak evolveFrom( ImmortalCloak old ) {
		AncestorImmortalCloak n = new AncestorImmortalCloak();

		//等级：沿用生成器/变化天赋的既有写法（含负等级＝退化档）
		n.level( old.trueLevel() );
		n.levelKnown = old.levelKnown;
		n.cursedKnown = old.cursedKnown;
		n.cursed = old.cursed;

		//符文/强化档次：按引用搬运（不触发 inscribe 的额外结算）
		n.glyph = old.glyph;
		n.augment = old.augment;
		//战士的「破损印记」：直接搬引用（不能走 affixSeal——那会给已含印记的等级再加 1 级），
		//并把印记护盾 buff 重新指向新甲，避免指向被丢弃的旧甲
		if (old.seal != null) {
			n.seal = old.seal;
			if (Dungeon.hero != null) {
				com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.WarriorShield shield =
						Dungeon.hero.buff( com.shatteredpixel.shatteredpixeldungeon.items.BrokenSeal.WarriorShield.class );
				if (shield != null) shield.setArmor( n );
			}
		}

		//词条：逐条搬运并保留冷却剩余回合与词条上限惩罚
		if (old.hasAffixes()) {
			for (int[] a : old.affixes()) {
				n.addAffix( a[0], a[1] );
			}
			for (int[] a : old.affixes()) {
				int cd = old.affixCooldownRemaining( a[0] );
				if (cd > 0) n.setAffixCooldown( a[0], cd );
			}
		}
		for (int i = 0; i < old.affixCapPenalty(); i++) {
			n.increaseAffixCapPenalty();
		}
		return n;
	}

	// ==================== 主动技：吸血鬼之躯 ====================

	/** 释放技能：挂 3 回合转化 buff + 重置 500 回合冷却 */
	public static void activateVampireBody( Hero hero ) {
		if (hero == null) return;
		Buff.affect( hero, VampireBodyBuff.class );
		VampireBodyCooldown.start( hero );
	}

	@Override
	public ArrayList<String> actions( Hero hero ) {
		ArrayList<String> actions = super.actions( hero );
		if (isEquipped( hero )) {
			actions.add( AC_VAMPIRE_BODY );
		}
		return actions;
	}

	@Override
	public boolean hasIntrinsicActiveAbility() {
		return true;
	}

	@Override
	public String actionName( String action, Hero hero ) {
		if (AC_VAMPIRE_BODY.equals( action )) {
			int cd = (int) Math.ceil( VampireBodyCooldown.remaining( hero ) );
			return cd > 0
					? Messages.get( this, "ac_body_cd", cd )
					: Messages.get( this, "ac_body" );
		}
		return super.actionName( action, hero );
	}

	@Override
	public void execute( Hero hero, String action ) {
		super.execute( hero, action );

		if (AC_VAMPIRE_BODY.equals( action )) {
			usesTargeting = false;
			if (!isEquipped( hero )) {
				GLog.w( Messages.get( this, "not_equipped" ) );
				return;
			}
			int cd = (int) Math.ceil( VampireBodyCooldown.remaining( hero ) );
			if (cd > 0) {
				GLog.w( Messages.get( this, "body_on_cd", cd ) );
				return;
			}
			//饥饿状态下无法生效（用户口径 2026-10-19）：拒绝释放，且不消耗冷却
			if (ImmortalCloakFuncs.isStarving( hero )) {
				GLog.w( Messages.get( this, "body_hungry" ) );
				return;
			}
			activateVampireBody( hero );
			GLog.p( Messages.get( this, "body_start" ) );
		}
	}
}
