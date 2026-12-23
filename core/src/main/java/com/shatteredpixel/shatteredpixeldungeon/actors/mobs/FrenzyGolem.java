/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 狂暴魔像（FrenzyGolem）：魔像的变种（2026-11-01 玩家口径）。
 * 生成：魔像出现的楼层里，每个刷怪点 3% 概率把魔像位置换成狂暴魔像（见 MobSpawner）。
 * 属性：HP240（魔像 120 的翻倍）/ 近战 25~30 / 防御 0~12 / 命中 28 / 闪避 15 / 经验 12。
 *      不继承魔像的传送 AI（贴图 zap 会被远程攻击占用），只保留数值与体型。
 *
 * 远程（射程 8，需直线视线；相邻或无视线改近战）：
 *   一次攻击连发 4 发子弹，每发独立掷点 3~9，物理伤害；
 *   每完成一次远程攻击，下次远程攻击每发伤害 +1（脱战后清零）；
 *   每 3 次远程攻击后的第 4 次改为红色激光：必中，物理伤害 = 30 + 目标已损生命 × 35%，发射后计数清零（+1 叠加保留）；
 *   激光蓄势时头顶显示红色镰刀（与亡灵女王同款）；蓄势期间敌人脱离视野 → 本次强化普攻作废，重新数 3 次。
 *
 * 实现遵循《吸血鬼伯爵远程攻击绕过基类状态机》经验：不重写 act() 重造战斗逻辑，
 * 只在 canAttack() / doAttack() 上做远近切换，伤害在本次攻击内结算（不依赖弹道回调）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FrenzyGolemSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class FrenzyGolem extends Mob {

	/** 远程射程（直线视线内） */
	public static final int RANGE = 8;
	/** 一次远程攻击的子弹数 */
	public static final int BULLETS = 4;
	/** 单发子弹伤害区间（每发独立掷点，吃累计攻击加成） */
	public static final int BULLET_MIN = 3;
	public static final int BULLET_MAX = 9;
	/** 完成多少次普通远程攻击后，下一次改为红色激光 */
	public static final int LASER_AFTER = 3;
	/** 激光基础伤害 + 目标已损生命比例 */
	public static final int LASER_BASE = 30;
	public static final float LASER_LOST_PCT = 0.35f;

	private static final float TIME_TO_ZAP = 1f;

	/** 自上次激光以来完成的普通远程攻击次数 */
	private int rangedCount = 0;
	/** 本次战斗累计的子弹伤害加成（每次普通远程攻击 +1，脱战清零） */
	private int rangedBonus = 0;

	{
		spriteClass = FrenzyGolemSprite.class;

		HP = HT = 240;   //魔像 120 翻倍
		defenseSkill = 15;

		EXP = 12;
		maxLvl = 22;

		properties.add(Property.INORGANIC);
		properties.add(Property.LARGE);
	}

	//*************************** 属性（同魔像） ***************************

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 25, 30 );  //近战
	}

	@Override
	public int attackSkill( Char target ) {
		return 28;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 12 );
	}

	//*************************** 强化普攻状态 ***************************

	/** 下一次远程攻击是否为红色激光（头顶镰刀判定也用它）。 */
	public boolean isNextLaser() {
		return rangedCount >= LASER_AFTER;
	}

	/** 是否有存活索敌目标（用于头顶标记显示）。 */
	public boolean hasCombatTarget() {
		return enemy != null && enemy.isAlive();
	}

	@Override
	protected boolean act() {
		//脱战（目标消失/死亡）：累计加成与计数一并清零——"持续到战斗结束"
		if (enemy == null || !enemy.isAlive()) {
			rangedCount = 0;
			rangedBonus = 0;
		} else if (isNextLaser() && !enemySeen) {
			//蓄势完毕但敌人脱离视野：本次强化普攻作废，重新数 3 次
			rangedCount = 0;
		}
		return super.act();
	}

	//*************************** 远近切换 ***************************

	@Override
	protected boolean canAttack( Char enemy ) {
		if (super.canAttack( enemy )) return true;
		return Dungeon.level.distance( pos, enemy.pos ) <= RANGE
				&& new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE ).collisionPos == enemy.pos;
	}

	@Override
	protected boolean doAttack( Char enemy ) {

		//相邻或弹道被挡：近战
		if (Dungeon.level.adjacent( pos, enemy.pos )
				|| new Ballistica( pos, enemy.pos, Ballistica.PROJECTILE ).collisionPos != enemy.pos) {
			return super.doAttack( enemy );
		}

		if (sprite != null && (sprite.visible || enemy.sprite.visible)) {
			sprite.zap( enemy.pos );
			return false;
		} else {
			rangedAttack();
			return true;
		}
	}

	/** 精灵弹道动画结束回调。 */
	public void onZapComplete() {
		rangedAttack();
		next();
	}

	/** 红色激光的伤害源：不在 AntiMagic.RESISTS 里 → 走物理伤害结算（吃护甲 DR）。 */
	public static class RedLaser {}

	/** 远程结算（含回合消耗，由精灵回调或直接调用）。 */
	private void rangedAttack() {
		spend( TIME_TO_ZAP );

		Invisibility.dispel( this );
		Char enemy = this.enemy;
		if (enemy == null || !enemy.isAlive()) return;

		if (isNextLaser()) {
			//红色激光：必中，物理伤害 = 30 + 目标已损生命 × 35%
			int lost = Math.max( 0, enemy.HT - enemy.HP );
			int dmg = LASER_BASE + Math.round( lost * LASER_LOST_PCT );
			enemy.damageFromPhysicalAttack( dmg, new RedLaser() );

			if (!enemy.isAlive() && enemy == Dungeon.hero) {
				Dungeon.fail( this );
				GLog.n( "狂暴魔像的红色激光将你贯穿……" );
			}

			//计数清零；本次战斗累计的 +1 叠加保留
			rangedCount = 0;

		} else {
			//连发 4 发子弹：每发独立命中/掷点，伤害在本次攻击内全部结算
			int bonus = rangedBonus;
			for (int i = 0; i < BULLETS; i++) {
				if (!enemy.isAlive()) break;

				if (hit( this, enemy, false )) {
					enemy.damageFromPhysicalAttack( Random.NormalIntRange( BULLET_MIN, BULLET_MAX ) + bonus, this );
					if (!enemy.isAlive() && enemy == Dungeon.hero) {
						Dungeon.fail( this );
						GLog.n( "狂暴魔像的子弹雨将你击穿……" );
					}
				} else if (enemy.sprite != null) {
					enemy.sprite.showStatus( CharSprite.NEUTRAL, enemy.defenseVerb() );
				}
			}

			rangedCount++;
			rangedBonus++;
		}
	}

	//*************************** 存档 ***************************

	private static final String RANGED_COUNT = "ranged_count";
	private static final String RANGED_BONUS = "ranged_bonus";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		if (rangedCount != 0) bundle.put( RANGED_COUNT, rangedCount );
		if (rangedBonus != 0) bundle.put( RANGED_BONUS, rangedBonus );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		rangedCount = bundle.getInt( RANGED_COUNT );
		rangedBonus = bundle.getInt( RANGED_BONUS );
	}
}
