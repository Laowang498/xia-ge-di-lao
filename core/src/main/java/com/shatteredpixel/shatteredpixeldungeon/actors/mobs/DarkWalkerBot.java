/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗行走机器人（DarkWalkerBot）：稀有补位怪（16~19 层 12%、21~24 层 24% 概率补位一只，同层至多 1 只）。
 * 数值：生命50 / 护盾40 / 防御2~19 / 闪避13 / 近战7~24(命中40) / 远程11~30(命中50) / 经验11 / 移速1 / maxLvl22。
 * 行为：相邻 → 近战；距敌 ≤7（含斜向）且弹道通 → 远程火焰粒子弹（物理伤害 + 5 回合灼烧）；
 *      视线被墙挡住或超出射程 → 靠近追击（与原版远程单位同逻辑）。
 * 新增·生命吸取：进入战斗后的第 2 个行动回合固定蓄能（粒子 + 音效），
 *      吸取索敌目标生命：对其施加虚弱 3 回合；以首次吸取瞬间目标最大生命值为基准 baseHT，
 *      立即降低 15%×baseHT，此后每回合再降 5%×baseHT，总降低上限 50%×baseHT；
 *      自身获得等量临时最大生命值（HT/HP 同步），持续到战斗结束。
 *      目标已达上限、或自身尚在衰竭期 → 本次行为改为普通攻击。
 *      战斗结束 2 回合后开始衰竭：每回合自身临时上限 -2、目标 +2，直到归零才可再次吸取；
 *      自身死亡则立即一次性全额返还。
 * 掉落：20% 金币 100~200 + 12% 随机卷轴（两次独立判定）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SiphonedVitalityBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.VitalDrain;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ElmoParticle;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DarkWalkerBotSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class DarkWalkerBot extends DarkBot {

	// ------------------------------ 生命吸取状态 ------------------------------

	/** 交战中的行动回合计数（脱战清零） */
	private int combatActions = 0;

	/** 本次交战是否已完成"第 2 行动"吸取结算 */
	private boolean siphonResolved = false;

	{
		spriteClass = DarkWalkerBotSprite.class;

		HP = HT = 50;
		defenseSkill = 13; //闪避 13

		EXP = 11;
		maxLvl = 22;

		//出场护盾 40（构造期挂载：sprite 为 null 时 Buff.attachTo 不会触发 fx，见 DarkBot 注释）
		ensureSpawnShield();
	}

	@Override
	protected int spawnShield() {
		return 40;
	}

	@Override
	protected int meleeAccuracy() {
		return 40;
	}

	@Override
	protected int rangedAccuracy() {
		return 50;
	}

	//远程面板 11~30（用于头顶标记判定；正常永不触发）
	@Override
	public int minDamage() {
		return 11;
	}

	@Override
	public int maxDamage() {
		return 30;
	}

	//近战 7~24（远程 11~30 见 DarkBot.rangedDamageRoll）
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 7, 24 );
	}

	//防御力 2~19
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 2, 19 );
	}

	//相邻近战；距敌 ≤7（含斜向，用原版真实距离）且弹道通 → 远程
	@Override
	protected boolean canAttack( Char enemy ) {
		return super.canAttack( enemy )
				|| (Dungeon.level.distance( pos, enemy.pos ) <= 7
					&& new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos == enemy.pos);
	}

	@Override
	protected boolean doAttack( Char enemy ) {

		//相邻、或弹道被挡/超出射程 → 近战 / 靠近追击
		if ( Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.MAGIC_BOLT ).collisionPos != enemy.pos ) {

			return super.doAttack( enemy );

		} else {

			if ( sprite != null && (sprite.visible || enemy.sprite.visible) ) {
				sprite.zap( enemy.pos );
				return false;
			} else {
				zap();
				return true;
			}
		}
	}

	public void onZapComplete() {
		zap();
		next();
	}

	//远程火焰弹：11~30 物理伤害 + 5 回合灼烧
	private void zap() {
		spendRangedAttack(1f);
		fireBolt( enemy, rangedDamageRoll(), 5f );
	}

	// ------------------------------ 生命吸取 ------------------------------

	//技能介入：第 2 行动吸取生命；第 3 行动起每回合额外吸取 5%
	public class Hunting extends Mob.Hunting {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {
			if ( enemyInFOV ) {
				combatActions++;
				if ( combatActions == 2 && !siphonResolved ) {
					siphonResolved = true;
					if ( tryInitialSiphon( enemy ) ) {
						spend( TICK );
						return true;
					}
					//目标已达上限 / 自身仍在衰竭：本回合改为普通攻击
				} else if ( combatActions > 2 && buff( SiphonedVitalityBuff.class ) != null ) {
					ongoingDrain();
				}
			}
			return super.act( enemyInFOV, justAlerted );
		}
	}

	{
		HUNTING = new Hunting();
	}

	/**
	 * 执行第 2 行动的首次吸取（立即 15%）。
	 * @return true 表示完成吸取（消耗该回合）；false 表示改走普通攻击。
	 */
	private boolean tryInitialSiphon( Char target ) {

		//完全衰竭前不可再次吸取
		if ( buff( SiphonedVitalityBuff.class ) != null ) return false;

		VitalDrain vd = target.buff( VitalDrain.class );
		if ( vd != null && vd.atCap() ) return false; //已达 50% 上限 → 普通攻击

		//蓄能表现：迸发蓄能粒子 + 音效
		if ( sprite != null ) {
			sprite.centerEmitter().burst( ElmoParticle.FACTORY, 8 );
		}
		Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );

		//虚弱 3 回合
		Buff.affect( target, Weakness.class, 3f );

		if ( vd == null ) {
			vd = Buff.affect( target, VitalDrain.class );
			vd.init( target.HT );
		}

		int want = Math.round( vd.baseHT() * 0.15f );
		int got = vd.drain( want );
		if ( got > 0 ) {
			SiphonedVitalityBuff svb = Buff.affect( this, SiphonedVitalityBuff.class );
			svb.setVictim( target );
			svb.addBonus( got );
		}
		return true;
	}

	/** 第 3 行动起每回合额外吸取 5%（不消耗行动，持续到战斗结束）。 */
	private void ongoingDrain() {
		SiphonedVitalityBuff svb = buff( SiphonedVitalityBuff.class );
		if ( svb == null ) return;

		Char v = svb.victimChar();
		if ( v == null || !v.isAlive() ) return;

		VitalDrain vd = v.buff( VitalDrain.class );
		if ( vd == null || vd.atCap() ) return;

		int want = Math.round( vd.baseHT() * 0.05f );
		int got = vd.drain( want );
		if ( got > 0 ) svb.addBonus( got );
	}

	//交战计数（脱战清零）
	@Override
	protected boolean act() {
		boolean result = super.act();
		if ( enemy == null || !enemy.isAlive() ) {
			combatActions = 0;
			siphonResolved = false;
		}
		return result;
	}

	//自身死亡：一次性把剩余吸取值全额返还给目标
	@Override
	public void die( Object cause ) {
		SiphonedVitalityBuff svb = buff( SiphonedVitalityBuff.class );
		if ( svb != null ) {
			svb.returnAllToVictim();
			svb.detach();
		}
		super.die( cause );
	}

	// ------------------------------ 存档 ------------------------------

	private static final String COMBAT_ACTIONS_TAG  = "combat_actions";
	private static final String SIPHON_RESOLVED_TAG = "siphon_resolved";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( COMBAT_ACTIONS_TAG, combatActions );
		bundle.put( SIPHON_RESOLVED_TAG, siphonResolved );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		combatActions = bundle.getInt( COMBAT_ACTIONS_TAG );
		siphonResolved = bundle.getBoolean( SIPHON_RESOLVED_TAG );
	}
}
