/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChargeHPBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Haste;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ChargingGiantSlimeSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

/**
 * 巨型蓄能史莱姆：6~9层稀有怪（出现概率20%，每出现一只-3%，最低10%，每层至多1只）。
 * 黄色、体型同巨型史莱姆，拥有史莱姆特性（伤害软化）。
 * 属性：HP36、攻1~4、防0~3、命中10、闪避6、经验10。
 *
 * 被动·蓄能：看见玩家且距离>=2格时原地蓄能（每回合+1，受击不打断）；
 * - 玩家靠近到1格：蓄能中断清零（不结算），转为正常近战
 * - 玩家离开视野：打断蓄能并按蓄能回合结算增幅，开始追击（失去视野后仍跟踪4回合）
 * - 蓄能封顶5回合：满5回合时立即结算增幅并转入冲锋（不再原地蓄能），扑向目标近战；
 *   命中玩家后冲锋复位，玩家再次拉开距离时可重新蓄能（增幅区间不叠加，取最新结算值）
 *
 * 增幅：2回合=速度5t+攻+1~5+临时HT4；3回合=速度6t+攻+1~7+临时HT6；
 * 4回合=速度10t+攻+1~9+临时HT10（黄色粒子+淡红）；
 * 5回合=速度10t+攻+5~22+临时HT30+命中14（即攻击力与命中率各+100%：总攻3~13→6~26、总命中12→24）（黄色粒子+红）。
 * 速度效果在成功造成伤害命中玩家时结束；临时生命上限不叠加。
 * 掉落：25%概率掉充能卷轴。
 */
public class ChargingGiantSlime extends Slime {

	{
		spriteClass = ChargingGiantSlimeSprite.class;

		HP = HT = 36;
		defenseSkill = 6;

		EXP = 10;
		maxLvl = 10;

		lootChance = 0.25f;

		//蓄能索敌状态机
		HUNTING = new ChargeHunting();
	}

	//蓄能回合数（0=未蓄能；封顶5）
	private int chargeTurns = 0;
	//已结算的攻击力增幅区间
	private int atkMin = 0, atkMax = 0;
	//已结算的命中增幅
	private int hitBonus = 0;
	//失去视野后的跟踪回合（结算后=4）
	private int trackTurns = 0;
	//满蓄能(5回合)后转入冲锋攻击：置位后不再原地蓄能，扑向目标；命中后复位，可再次蓄能
	private boolean chargeBurst = false;

	//==================== 棋局蓄力（2026-12-07） ====================
	private int chessStacks = 0;

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		if ( unit != null ) {
			state = HUNTING;
		}
	}

	private int chessChargeCap() {
		if ( chessUnit == null ) return 0;
		return chessUnit.star >= 3 ? 28 : chessUnit.star == 2 ? 16 : 8;
	}

	@Override
	public void damage(int damage, Object source) {
		boolean charged = chessStacks > 0 && chessUnit != null && dueling
				&& (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
						|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active());
		int hpBefore = HP;
		int shieldBefore = charged ? shielding() : 0;
		super.damage(damage, source);
		if (charged && (HP < hpBefore || shielding() < shieldBefore)) {
			chessStacks = 0;
			Buff.detach(this, ChargeShield.class);
		}
	}

	/** 棋局蓄力护盾：每层 2 点，持续到战斗结束。 */
	public static class ChargeShield extends com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff {
		{
			type = buffType.POSITIVE;
			detachesAtZero = false;
		}
	}

	@Override
	public int damageRoll() {
		if ( chessUnit != null ) {
			return Random.NormalIntRange( chessUnit.attackMin + chessStacks,
					chessUnit.attackMax + chessStacks );
		}
		int bonus = atkMin >= atkMax ? atkMin : Random.NormalIntRange( atkMin, atkMax );
		return Random.NormalIntRange( 1, 4 ) + bonus;
	}

	@Override
	public int chessAttackBonus() {
		return chessUnit != null ? chessStacks : 0;
	}

	@Override
	public float attackDelay() {
		float d = super.attackDelay();
		if ( chessUnit != null && chessStacks > 0 ) {
			d /= (1f + 0.05f * chessStacks);
		}
		return d;
	}

	@Override
	public int attackSkill( Char target ) {
		return 10 + hitBonus;
	}

	@Override
	public int drRoll() {
		return Random.NormalIntRange( 0, 3 );
	}

	@Override
	public float lootChance() {
		return 0.25f;
	}

	//巨型蓄能史莱姆：粘液球额外掉落概率提升至 35%
	@Override
	public float slimeBallChance() {
		return 0.35f;
	}

	@Override
	public Item createLoot() {
		return new ScrollOfRecharging();
	}

	//速度效果：成功造成伤害命中玩家时结束（miss/被格挡/护盾全挡不算）
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		int beforeHP = enemy.HP + enemy.shielding();
		boolean result = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (result && enemy == Dungeon.hero
				&& enemy.HP + enemy.shielding() < beforeHP
				&& buff( Haste.class ) != null) {
			Buff.detach( this, Haste.class );
		}
		if (result) {
			//冲锋结束：命中目标后复位，玩家再次拉开距离时可重新蓄能
			chargeBurst = false;
		}
		return result;
	}

	//=========== 蓄能逻辑 ===========

	//每回合蓄能+1（封顶5），头顶飘字显示蓄能回合数，阶段变化更新精灵染色/粒子
	private void chargeTurn() {
		if (chargeTurns < 5) {
			chargeTurns++;
		}
		if (sprite instanceof ChargingGiantSlimeSprite) {
			((ChargingGiantSlimeSprite) sprite).applyChargeVisual( chargeTurns );
		}
		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.WARNING, Messages.get( this, "charge_turns", chargeTurns ) );
		}
	}

	//打断结算（玩家离开视野）：按当前蓄能回合套用增幅
	private void settleCharge() {
		int turns = chargeTurns;
		chargeTurns = 0;
		if (sprite instanceof ChargingGiantSlimeSprite) {
			((ChargingGiantSlimeSprite) sprite).clearChargeVisual();
		}
		if (turns < 2) {
			return;   //蓄能1回合无增幅
		}

		switch (turns) {
			case 2:
				atkMin = 1; atkMax = 5;
				Buff.prolong( this, Haste.class, 5f );
				addTempHT( 4 );
				break;
			case 3:
				atkMin = 1; atkMax = 7;
				Buff.prolong( this, Haste.class, 6f );
				addTempHT( 6 );
				break;
			case 4:
				atkMin = 1; atkMax = 9;
				Buff.prolong( this, Haste.class, 10f );
				addTempHT( 10 );
				break;
			case 5:
			default:
				//满5层：攻击力+100%、命中率+100%（在满层结算值上整体翻倍——
				//总攻 基础(1~4)+原增幅(2~9)=3~13 → 6~26；总命中 10+2=12 → 24）
				atkMin = 5; atkMax = 22;
				hitBonus = 14;
				Buff.prolong( this, Haste.class, 10f );
				addTempHT( 30 );
				break;
		}

		if (sprite != null && sprite.visible) {
			sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "charged", turns ) );
		}
	}

	//临时生命上限：已有则不叠加
	private void addTempHT( int amount ) {
		if (buff( ChargeHPBuff.class ) != null) {
			return;
		}
		Buff.affect( this, ChargeHPBuff.class ).setAmount( amount );
	}

	//玩家靠近1格：中断清零（不结算增幅）
	private void interruptCharge() {
		chargeTurns = 0;
		if (sprite instanceof ChargingGiantSlimeSprite) {
			((ChargingGiantSlimeSprite) sprite).clearChargeVisual();
		}
	}

	//=========== 蓄能索敌状态机 ===========

	protected class ChargeHunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			enemySeen = enemyInFOV;
			// 等 Mob.act 完成视野初始化、控制判定和决斗索敌，读档后也走同一路径。
			if (chessUnit != null) {
				if (enemyInFOV && Dungeon.level.distance(pos, enemy.pos) > 1
						&& chessStacks < chessChargeCap()) {
					chessStacks++;
					Buff.affect(ChargingGiantSlime.this, ChargeShield.class).setShield(chessStacks * 2);
					if (sprite != null) sprite.showStatus(CharSprite.WARNING, "蓄力 " + chessStacks);
					spend(attackDelay());
					return true;
				}
				return super.act(enemyInFOV, justAlerted);
			}
			if (enemy == null || !enemy.isAlive()) {
				enemy = chooseEnemy();
			}

			//无有效目标（死亡/消失）：结算蓄能后回游荡
			if (enemy == null || !enemy.isAlive()) {
				if (chargeTurns > 0) {
					settleCharge();
				}
				chargeBurst = false;
				state = WANDERING;
				spend( TICK );
				return true;
			}

			int dist = Dungeon.level.distance( pos, enemy.pos );

			//① 看见玩家且距离>=2且未满蓄能：原地蓄能，不追击/攻击（重新看到玩家则结束跟踪）
			if (enemyInFOV && dist >= 2 && !chargeBurst) {
				trackTurns = 0;
				chargeTurn();
				if (chargeTurns >= 5) {
					//满5回合：结算增幅并转入冲锋——不再原地蓄能，直接扑向目标攻击
					settleCharge();
					chargeBurst = true;
				} else {
					spend( TICK );
					return true;
				}
			}

			//② 蓄能中、看见玩家、距离<=1：中断清零（不结算），转正常近战
			if (chargeTurns > 0 && enemyInFOV && dist <= 1) {
				interruptCharge();
			}

			//③ 蓄能中、玩家离开视野：结算增幅 + 进入跟踪
			if (chargeTurns > 0 && !enemyInFOV) {
				settleCharge();
				trackTurns = 4;
			}

			//④ 跟踪阶段（无视野）：朝玩家最后位置移动，跟踪回合递减
			if (trackTurns > 0 && !enemyInFOV) {
				trackTurns--;
				int oldPos = pos;
				if (getCloser( enemy.pos )) {
					spend( 1 / speed() );
					return moveSprite( oldPos, pos );
				} else {
					spend( TICK );
					return true;
				}
			}

			//重新看见玩家：结束跟踪
			if (enemyInFOV) {
				trackTurns = 0;
			}

			//⑤ 正常追击/攻击
			if (enemyInFOV && !isCharmedBy( enemy ) && canAttack( enemy )) {
				recentlyAttackedBy.clear();
				target = enemy.pos;
				return doAttack( enemy );
			} else {
				if (handleRecentAttackers()) {
					return act( true, justAlerted );
				}
				if (enemyInFOV) {
					target = enemy.pos;
				}
				int oldPos = pos;
				if (target != -1 && getCloser( target )) {
					spend( 1 / speed() );
					return moveSprite( oldPos, pos );
				} else {
					return handleUnreachableTarget( enemyInFOV, justAlerted );
				}
			}
		}
	}

	//=========== 序列化 ===========

	private static final String CHARGE_TURNS = "charge_turns";
	private static final String ATK_MIN      = "atk_min";
	private static final String ATK_MAX      = "atk_max";
	private static final String HIT_BONUS    = "hit_bonus";
	private static final String TRACK_TURNS  = "track_turns";
	private static final String CHARGE_BURST = "charge_burst";
	private static final String CHESS_STACKS = "chess_stacks";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHARGE_TURNS, chargeTurns );
		bundle.put( ATK_MIN, atkMin );
		bundle.put( ATK_MAX, atkMax );
		bundle.put( HIT_BONUS, hitBonus );
		bundle.put( TRACK_TURNS, trackTurns );
		bundle.put( CHARGE_BURST, chargeBurst );
		if (chessUnit != null) bundle.put(CHESS_STACKS, chessStacks);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		chargeTurns = bundle.getInt( CHARGE_TURNS );
		atkMin = bundle.getInt( ATK_MIN );
		atkMax = bundle.getInt( ATK_MAX );
		hitBonus = bundle.getInt( HIT_BONUS );
		trackTurns = bundle.getInt( TRACK_TURNS );
		chargeBurst = bundle.getBoolean( CHARGE_BURST );
		chessStacks = Math.max(0, Math.min(chessChargeCap(), bundle.getInt(CHESS_STACKS)));

		//读档恢复精灵染色（蓄能阶段视觉）
		if (sprite instanceof ChargingGiantSlimeSprite) {
			((ChargingGiantSlimeSprite) sprite).applyChargeVisual( chargeTurns );
		}
	}
}
