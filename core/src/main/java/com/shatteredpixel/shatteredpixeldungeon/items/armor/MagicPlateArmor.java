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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicPlateShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 魔法板甲：3阶盔甲。
 * +0抵挡0~5（每级下限+1、上限+2）；力量需求14（首次升级-1，每3级-1，最低11）。
 * 特性：在战斗中闪避 3 次伤害后，获得护盾（12+每级4点）直到战斗结束（每场战斗一次）。
 * 使用【升级套件】可强化为[魔法金板甲]（仅模型与效果强化）：
 * 抵挡+0=0~6、护盾每级+5点，且[金加成]战斗中的前3回合增加20%闪避率。
 * 来源：营地花费300金币解锁后，所有出现3阶护甲的地方均有概率刷新。
 *
 * 战斗判定口径（与持盾勇士/永恒燃烧同源）：命中敌人、受到敌方伤害、闪避敌方攻击均计为战斗事件；
 * 连续 4 回合无战斗事件视为脱战（护盾移除、计数清零）。
 */
public class MagicPlateArmor extends Armor {

	{
		image = ItemSpriteSheet.MAGIC_PLATE;
	}

	public MagicPlateArmor() {
		super( 3 );
	}

	//金板甲形态（使用升级套件强化）
	public boolean golden = false;

	@Override
	public String name() {
		if (golden) {
			String base = Messages.get(this, "name_gold");
			return glyph != null && (cursedKnown || !glyph.curse()) ? glyph.name(base) : base;
		}
		return super.name();
	}

	@Override
	public int DRMax( int lvl ) {
		return (golden ? 6 : 5) + 2 * lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//14；首次升级-1，此后每3级-1，最低11（同中世纪骑士铠甲口径）；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 14 : Math.max( 11, 13 - lvl / 3 ) );
	}

	/** 护盾值：12 + 每级4（金形态每级+5）——info/升级界面/发盾共用单一来源 */
	public static int shieldValue( int lvl, boolean golden ) {
		return 12 + (golden ? 5 : 4) * Math.max( 0, lvl );
	}

	/** 护盾值（按当前形态与等级） */
	public int shieldValue() {
		return shieldValue( buffedLvl(), golden );
	}

	/** 护盾值（指定等级，供升级界面"升级前/后"显示） */
	public int shieldValueAt( int lvl ) {
		return shieldValue( lvl, golden );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.3f );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", shieldValue() );
		if (golden) {
			info += "\n\n" + Messages.get( this, "gold_desc" );
		}
		return info;
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok) Buff.affect( hero, MagicPlateTracker.class );
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			//卸甲成功后：移除跟踪器（战斗计数）与护盾（卸甲失败如诅咒甲不可卸时不移除）
			Buff.detach( hero, MagicPlateTracker.class );
			Buff.detach( hero, MagicPlateShield.class );
		}
		return ok;
	}

	/**
	 * 金形态[金加成]：战斗中的前3回合防御×1.2（同刺客轻甲"闪避概率提升15%"= ×1.15 的写法）。
	 * 仅读取跟踪器状态，不改动任何判定结果本身。
	 */
	@Override
	public float evasionFactor( Char owner, float evasion ) {
		evasion = super.evasionFactor( owner, evasion );
		if (golden && owner instanceof Hero) {
			MagicPlateTracker tracker = ((Hero) owner).buff( MagicPlateTracker.class );
			if (tracker != null && tracker.combatTurnWindow()) {
				evasion *= 1.2f;
			}
		}
		return evasion;
	}

	//======================================================================
	// 静态钩子（读取型：只标记事件与计数，不改变命中/伤害判定结果）
	//======================================================================

	/** 战斗事件：英雄命中敌人 / 受到敌方伤害（由 Hero 的既有脱战判定同源处调用） */
	public static void onHeroCombatEvent( Hero hero ) {
		MagicPlateTracker tracker = tracker( hero );
		if (tracker != null) tracker.markCombatEvent();
	}

	/** 战斗事件+闪避计数：英雄以闪避方式完全躲开敌方攻击（标准闪避/滑溜/闪避打击/忍者隐身） */
	public static void onHeroDodged( Hero hero ) {
		MagicPlateTracker tracker = tracker( hero );
		if (tracker != null) tracker.markDodge();
	}

	/** 取（或惰性挂载）跟踪器；未穿本甲时返回 null（读档/复活后缺失兜底） */
	private static MagicPlateTracker tracker( Hero hero ) {
		if (hero == null || hero.belongings == null) return null;
		if (!(hero.belongings.armor() instanceof MagicPlateArmor)) return null;
		return Buff.affect( hero, MagicPlateTracker.class );
	}

	//======================================================================
	// 存档
	//======================================================================

	private static final String GOLDEN = "golden";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GOLDEN, golden );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		golden = bundle.getBoolean( GOLDEN );
		//金形态恢复对应图标
		if (golden) {
			image = ItemSpriteSheet.GOLD_MAGIC_PLATE;
		}
	}

	//======================================================================
	// 跟踪器：战斗事件/闪避计数/脱战清理（隐藏 buff，不入图标UI）
	//======================================================================

	public static class MagicPlateTracker extends Buff {

		//战斗中状态
		private boolean inCombat = false;
		//连续无战斗事件回合数（达到4视为脱战）
		private int sinceCombat = 0;
		//本次战斗已进行的英雄回合数（金形态前3回合窗口）
		private int combatTurns = 0;
		//本次战斗闪避次数（每场战斗一次：发盾后不再累计）
		private int dodgeCount = 0;
		private boolean shieldGranted = false;

		//瞬态标记：本回合内是否发生战斗事件 / 待结算闪避次数（不参与存档）
		private transient boolean eventThisTurn = false;
		private transient int dodgePending = 0;

		/** 战斗事件（命中敌人/受到敌方伤害） */
		public void markCombatEvent() {
			eventThisTurn = true;
		}

		/** 闪避敌方攻击：既是战斗事件，也计入闪避次数 */
		public void markDodge() {
			eventThisTurn = true;
			dodgePending++;
		}

		/** 金形态闪避加成窗口：战斗中且本次战斗回合数≤3 */
		public boolean combatTurnWindow() {
			return inCombat && combatTurns <= 3;
		}

		@Override
		public boolean act() {
			Hero hero = target instanceof Hero ? (Hero) target : null;
			if (hero == null || !hero.isAlive()
					|| !(hero.belongings != null && hero.belongings.armor() instanceof MagicPlateArmor)) {
				//自检兜底：非英雄/死亡/已换甲 → 清理护盾并移除
				clearShield( hero );
				detach();
				return true;
			}

			if (eventThisTurn) {
				eventThisTurn = false;
				if (!inCombat) {
					//进入战斗：本场计数从零开始
					inCombat = true;
					combatTurns = 0;
					dodgeCount = 0;
					shieldGranted = false;
				}
				sinceCombat = 0;
			} else if (inCombat) {
				sinceCombat++;
				if (sinceCombat >= 4) {
					//脱战（D4口径）：护盾移除、计数清零
					inCombat = false;
					combatTurns = 0;
					dodgeCount = 0;
					shieldGranted = false;
					clearShield( hero );
				}
			}

			if (inCombat) {
				combatTurns++;
			}

			//闪避结算：战斗中且本场未发过盾 → 累计；达到3次发盾（每场战斗一次）
			while (dodgePending > 0) {
				dodgePending--;
				if (inCombat && !shieldGranted) {
					dodgeCount++;
					if (dodgeCount >= 3) {
						shieldGranted = true;
						grantShield( hero );
					}
				}
			}

			spend( TICK );
			return true;
		}

		/** 发盾：数值取触发时装甲的实际等级与形态 */
		private void grantShield( Hero hero ) {
			if (hero == null || hero.belongings == null
					|| !(hero.belongings.armor() instanceof MagicPlateArmor)) {
				return;
			}
			MagicPlateArmor armor = (MagicPlateArmor) hero.belongings.armor();
			int value = MagicPlateArmor.shieldValue( armor.buffedLvl(), armor.golden );
			MagicPlateShield shield = Buff.affect( hero, MagicPlateShield.class );
			if (shield != null) {
				shield.setShield( value );
			}
			GLog.p( "魔法板甲：闪避充能完成，护盾展开（" + value + " 点）" );
		}

		private void clearShield( Hero hero ) {
			if (hero == null) return;
			Buff.detach( hero, MagicPlateShield.class );
		}

		private static final String IN_COMBAT = "mp_in_combat";
		private static final String SINCE_COMBAT = "mp_since_combat";
		private static final String COMBAT_TURNS = "mp_combat_turns";
		private static final String DODGE_COUNT = "mp_dodge_count";
		private static final String SHIELD_GRANTED = "mp_shield_granted";

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( IN_COMBAT, inCombat );
			bundle.put( SINCE_COMBAT, sinceCombat );
			bundle.put( COMBAT_TURNS, combatTurns );
			bundle.put( DODGE_COUNT, dodgeCount );
			bundle.put( SHIELD_GRANTED, shieldGranted );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			inCombat = bundle.getBoolean( IN_COMBAT );
			sinceCombat = bundle.getInt( SINCE_COMBAT );
			combatTurns = bundle.getInt( COMBAT_TURNS );
			dodgeCount = bundle.getInt( DODGE_COUNT );
			shieldGranted = bundle.getBoolean( SHIELD_GRANTED );
		}
	}
}