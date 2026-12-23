/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom mob.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option), any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SlimeArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.artifacts.DriedRose;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.WornKey;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.GooBlob;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.Wand;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SuperGiantSlimeSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 超巨型史莱姆：50%概率替换原版Goo出现在下水道末尾的BOSS房。
 * 血量125(更强BOSS挑战150)、攻击5~15、攻击范围1、防御2、命中28、闪避9、经验12。
 * 拥有巨大属性(LARGE)无法过门，免疫自产毒雾。
 *
 * 攻击按距离随机选取(无法普通攻击):
 * 毒雾(一次性): 玩家恰在第2格环(距离2)时, 在自身第2格环随机3~4格播散毒雾(原版扩散, 保证1格内无毒)
 * 1格内: 60%原地跳 / 20%超前砸 / 20%冲刺
 * 2格以外: 60%冲刺 / 40%超前砸
 * 原地跳: 警示周围1格 -> 下回合砸下, 范围内直接伤害
 * 超前砸: 警示玩家前方2格3x3 -> 蓄力扩至5x5 -> 跳落砸5x5(中心250%其余125%)
 * 冲刺: 朝玩家直线冲撞, 沿途10~15伤, 撞墙停并预警落石(下回合8~12伤)
 *
 * 怒吼(非魔法伤害首次跌破50%触发, 回血后可再触发):
 * - 普通模式: 2格内随机2空格召唤原版史莱姆(各眩晕2回合)
 * - 更强的BOSS挑战: 自身眩晕1回合, 眩晕结束后分裂——召唤2只巨大史莱姆(各眩晕1回合),
 *   自身体型缩小, HT与HP一同减为当前血量的50%, 攻击降为5~12, 攻击方式不变
 */
public class SuperGiantSlime extends Mob {

	{
		//词条挑战：首个BOSS +50%、其余×2（按初始血量算，与更强BOSS加法叠加）
		HP = HT = BossAffixFuncs.bossHp( 125, 25 );
		BossAffixFuncs.applyToBoss( this );
		EXP = 12;
		defenseSkill = 9;

		spriteClass = SuperGiantSlimeSprite.class;

		properties.add( Property.BOSS );
		properties.add( Property.LARGE );   //巨大属性: 无法过门

		immunities.add( ToxicGas.class );   //自产毒雾不伤自身
	}

	//攻击循环: 0=原地跳砸 2=跳跃(50/50分支: 超前砸击/冲刺)  1废弃(毒雾改为独立开场技能)
	private int pattern = 0;
	//警示阶段(方式1两段式的第一段, 本回合警示下回合砸下)
	private boolean warning = false;
	//方式3跳跃分支: 1=超前2格砸击 2=冲刺+落石  (进入时机掷骰)
	private int leapVariant = 0;
	//超前砸击专用阶段机: 0=无 1=已标记(3x3) 2=已蓄力(范围+1->5x5) 3=砸击
	private int leapStage = 0;
	//超前砸击中心(玩家位置朝攻击方向超前2格)
	private int jumpCenter = -1;
	//冲刺专用阶段机: 0=无 1=已标记路径(待冲) 2=已冲刺(撞墙, 待落石) 3=收尾
	private int dashStage = 0;
	//冲刺路径(含撞墙前全部途经格, 用于命中与警示)
	private ArrayList<Integer> dashPath = new ArrayList<>();
	//冲刺停点(撞墙位置)
	private int dashLanding = -1;
	//冲刺落石格(撞墙点周围8格中50%被感叹号标记)
	private ArrayList<Integer> rockfallCells = new ArrayList<>();
	//召唤跳跃技阶段: 0=无 1=已标记远落点(待跳) 2=已跳至落点(停8回合) 3=已标记玩家3x3(待蓄力) 4=已蓄力(+1) 5=砸击
	private int summonLeapStage = 0;
	//召唤技: 落点停留计数(8) / 远跳落点 / 玩家中心
	private int summonLeapTurns = 0;
	private int summonLeapDest = -1;
	private int summonLeapCenter = -1;
	//怒吼已触发(回血>=50%重置, 可再次触发)
	private boolean roared = false;
	//更强的BOSS: 分裂待执行(眩晕结束后执行; 眩晕中被击杀则不分裂)
	private boolean pendingSplit = false;
	//分裂完成(攻击降为5~12)
	private boolean splitDone = false;
	//毒雾已释放(独立开场技能, 释放后永久跳过)
	private boolean gasReleased = false;
	//冲刺后休息回合数(剩余): 冲刺完成后2回合内不进行攻击
	private int dashRestTurns = 0;
	//攻击结算幂等标记: 无论走动画回调还是兜底路径, 每次攻击只结算一次
	private boolean smashSettled = false;

	@Override
	public int damageRoll() {
		return splitDone ? Random.NormalIntRange( 5, 12 ) : Random.NormalIntRange( 5, 15 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 28;
	}

	@Override
	public int drRoll() {
		return 2;   //固定减免2
	}

	@Override
	public boolean act() {

		//硬控打断（2026-10-15）：处于硬控（麻痹/沉睡）时，清空“已警示/已蓄力但尚未结算”的技能，
		//使本次技能不造成伤害（冷却口径同终结机器人：不返还，下次重新按距离选取）。
		//注：本BOSS不免疫 Sleep（immunities 只有 ToxicGas），故沉睡与麻痹同样生效。
		if (paralysed > 0 || buff( Sleep.class ) != null) {
			if (warning || leapStage != 0 || dashStage != 0 || leapVariant != 0
					|| summonLeapStage == 3 || summonLeapStage == 4) {
				interruptSkills();
				GLog.w( "史莱姆王的技能被打断了！" );
			}
			spend( TICK );
			return true;
		}

		//更强的BOSS: 眩晕结束后执行分裂(眩晕期间被击杀则不分裂)
		if (pendingSplit && buff( Paralysis.class ) == null) {
			executeSplit();
			return true;
		}

		//召唤跳跃技: 独立多回合状态机, 不可被打断
		//(即使脱离索敌/被击退也不中断, 仅眩晕时暂停推进但不重置)
		if (summonLeapStage > 0) {
			return advanceSummonLeap();
		}

		//冲刺后休息: 剩余休息回合内不进行攻击, 不推进任何攻击流程
		if (dashRestTurns > 0) {
			dashRestTurns--;
			//词条挑战·镜像分裂：镜像不封印楼层
			if (state != SLEEPING && !BossAffixFuncs.isMirror(this)) {
				Dungeon.level.seal();
			}
			spend( TICK );
			return true;
		}

		//被动回血: 无索敌(未警觉/沉睡)时每回合恢复2点生命, 不超出上限
		if (state != HUNTING && isAlive() && HP < HT) {
			HP = Math.min( HT, HP + 2 );
		}

		//血量比例驱动巨型形态: <50%失去巨型(可过门)+缩小体型, >=50%恢复
		updateGiantForm();

		//脱离索敌: 取消警示与跳跃流程(召唤跳跃技除外, 其独立不被打断)
		if (state != HUNTING && (warning || leapStage != 0 || dashStage != 0)) {
			cancelAttackState();
		}

		//词条挑战·镜像分裂：镜像不封印楼层（否则真BOSS死亡解锁后会被存活镜像重新锁死）
		if (state != SLEEPING && !BossAffixFuncs.isMirror(this)) {
			Dungeon.level.seal();
		}

		return super.act();
	}

	//苏醒后全图视野: 在Mob.act重算fieldOfView之后、enemyInFOV判定之前，
	//把视野数组全部置true, 使史莱姆王永不丢失视野（不可见/隐形单位仍不可见）
	@Override
	protected Char chooseEnemy() {
		if (state != SLEEPING && fieldOfView != null && fieldOfView.length == Dungeon.level.length()) {
			java.util.Arrays.fill( fieldOfView, true );
		}
		return super.chooseEnemy();
	}

	//统一打断: 清理原地跳砸警示与跳跃分支状态
	//关键: 原地跳砸被玩家跑开打断(未完成攻击)时, 强制切到跳跃分支(pattern=2)追击
	private void cancelAttackState() {
		boolean hadWarning = warning;
		warning = false;
		leapStage = 0;
		dashStage = 0;
		if (leapVariant == 3) {
			leapVariant = 0;   //原地跳被打断 → 重置, 下次重新按距离随机选取
		}
		dashPath.clear();
		rockfallCells.clear();
		clearWarnFx();
		if (sprite != null) {
			sprite.idle();
		}
		if (hadWarning) {
			pattern = 2;   //原地跳砸被打断 → 切到跳跃/冲刺追击
		}
	}

	//硬控打断（2026-10-15）：清空“已警示/已蓄力但尚未结算”的技能，使本次技能不造成伤害。
	//覆盖：原地跳砸警示(warning) / 超前砸标记与蓄力(leapStage) / 冲刺待冲(dashStage) /
	//召唤跳跃技的“伤害蓄力”阶段（3=已标记玩家3x3、4=已蓄力）；跳跃与停留阶段无伤害，保留不动。
	private void interruptSkills() {
		warning = false;
		leapStage = 0;
		dashStage = 0;
		leapVariant = 0;
		dashPath.clear();
		rockfallCells.clear();
		clearWarnFx();
		if (summonLeapStage == 3 || summonLeapStage == 4) {
			summonLeapStage = 0;
			summonLeapCenter = -1;
		}
		if (sprite != null) {
			sprite.idle();
		}
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		//超前砸/冲刺均可远程发起, 统一允许攻击; 具体攻击方式由doLeap按距离随机选取
		return true;
	}

	@Override
	protected boolean doAttack( Char enemy ) {
		boolean visible = Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[enemy.pos];

		//独立开场毒雾(一次性): 仅当玩家恰在第2格环(距离2)时播散, 否则不释放
		if (!gasReleased && Dungeon.level.distance( enemy.pos, pos ) == 2) {
			releaseToxicGas();
			gasReleased = true;
			if (visible) {
				GLog.w( Messages.get( this, "gas" ) );
			}
			spend( attackDelay() );
			return true;
		}

		//所有攻击统一走跳跃分支随机选取(含原地跳/超前砸/冲刺)
		return doLeap( enemy, visible );
	}

	//跳跃分支随机状态机, 返回true表示已消费本回合
	//按距离掷骰选取: 1格内 60%原地跳/20%超前砸/20%冲刺; 2格以外 60%冲刺/40%超前砸
	private boolean doLeap( Char enemy, boolean visible ) {
		int dist = Dungeon.level.distance( enemy.pos, pos );

		//进行中流程: 维持已选分支(被打断后重新进入也维持原分支)
		if (leapVariant != 0) {
			switch (leapVariant) {
				case 1: return doForwardLeap( enemy, visible );
				case 2: return doDash( enemy, visible );
				case 3: return doInPlaceSlam( enemy, visible );
			}
		}

		//新选取: 按距离掷骰
		if (dist <= 1) {
			int roll = Random.Int( 100 );
			if (roll < 60)      leapVariant = 3;   //原地跳
			else if (roll < 80) leapVariant = 1;   //超前砸
			else                leapVariant = 2;   //冲刺
		} else {
			int roll = Random.Int( 100 );
			if (roll < 60)      leapVariant = 2;   //冲刺
			else                leapVariant = 1;   //超前砸
		}

		switch (leapVariant) {
			case 1: return doForwardLeap( enemy, visible );
			case 2: return doDash( enemy, visible );
			case 3: return doInPlaceSlam( enemy, visible );
		}
		return false;
	}

	//原地跳两段式: 警示周围1格 -> 下回合砸下, 对周围1格直接伤害(不经命中)
	private boolean doInPlaceSlam( Char enemy, boolean visible ) {
		if (!warning) {
			//警示回合
			warnAround();
			if (visible) {
				GLog.n( Messages.get( this, "warn" ) );
			}
			if (visible) {
				sprite.showStatus( CharSprite.WARNING, Messages.get( this, "!!!" ) );
			}
			warning = true;
			spend( attackDelay() );
			return true;
		} else {
			//攻击回合
			warning = false;
			leapVariant = 0;
			smashSettled = false;
			if (visible && sprite != null && sprite.parent != null) {
				final int cell = enemy.pos;
				sprite.attack( cell, new Callback() {
					@Override
					public void call() {
						smashSettledAttack();
					}
				} );
				smashFx();
				return false;
			} else {
				smashSettledAttack();
				return true;
			}
		}
	}

	//分支A: 超前2格砸击(预警3x3 -> 蓄力范围+1=5x5 -> 砸击)
	private boolean doForwardLeap( Char enemy, boolean visible ) {
		if (leapStage == 0) {
			//① 标记回合: 计算超前2格中心(玩家位置朝攻击方向延伸2格), 3x3警示
			jumpCenter = forwardCell( enemy.pos, 2 );
			if (jumpCenter == -1) jumpCenter = enemy.pos;
			warnArea( jumpCenter, 1 );
			if (visible) {
				GLog.n( Messages.get( this, "warn_jump" ) );
				sprite.showStatus( CharSprite.WARNING, Messages.get( this, "!!!" ) );
			}
			leapStage = 1;
			spend( attackDelay() );
			return true;
		}

		if (leapStage == 1) {
			//② 蓄力回合: 范围+1(3x3->5x5), 播蓄力音效
			Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
			warnArea( jumpCenter, 2 );
			if (visible) {
				GLog.n( Messages.get( this, "charge" ) );
			}
			leapStage = 2;
			spend( attackDelay() );
			return true;
		}

		//③ 砸击回合: 跳至中心5x5砸击
		leapStage = 0;
		leapVariant = 0;
		smashSettled = false;

		int landing = chooseLanding();
		if (landing != -1) {
			int oldPos = pos;
			if (landing != pos) {
				move( landing );
				if (sprite != null && sprite.parent != null) {
					sprite.jump( oldPos, landing, null );
				}
			}
		}
		advancePattern();

		if (visible && sprite != null && sprite.parent != null) {
			final int cell = jumpCenter;
			sprite.attack( cell, new Callback() {
				@Override
				public void call() {
					smashSettledLeap();
				}
			} );
			smashFx();
			return false;
		} else {
			smashSettledLeap();
			return true;
		}
	}

	//分支B: 冲刺+落石(标记宽2长10路径 -> 沿路径冲刺撞墙停+沿途命中 -> 落石预警->落石)
	private boolean doDash( Char enemy, boolean visible ) {
		if (dashStage == 0) {
			//① 标记回合: 计算冲刺路径(朝玩家直线, 宽2长10), 感叹号/警示标记
			computeDashPath( enemy.pos );
			warnPathCells();
			if (visible) {
				GLog.n( Messages.get( this, "dash_warn" ) );
				sprite.showStatus( CharSprite.WARNING, Messages.get( this, "!!!" ) );
			}
			dashStage = 1;
			spend( attackDelay() );
			return true;
		}

		if (dashStage == 1) {
			//② 冲刺回合: 沿路径撞墙停, 沿途单位受10~15伤, 停下后预警落石
			dashStage = 0;
			dashVariantSettled();

			//计算安全停点(不可与单位/人重叠, 撞墙格不可站则取路径上最近空位)
			int startPos = pos;
			int safeTarget = safeDashLanding( dashLanding );

			//防守反击：冲刺路径上有处于格挡姿态的英雄 → 中断本次冲刺（不位移、不触发落石），并眩晕BOSS
			for (int cell : dashPath) {
				if (cell == safeTarget) continue;
				Char ch = Actor.findChar( cell );
				if (ch == null || ch == this || ch.alignment == alignment) continue;
				if (ch == Dungeon.hero
						&& SwordMasterFuncs.tryParryBossCharge( this, ch, Random.NormalIntRange( 10, 15 ) )) {
					//只清冲刺状态，不追加“冲刺后休息2回合”（眩晕2回合已由格挡入口施加）
					leapVariant = 0;
					dashPath.clear();
					dashLanding = -1;
					advancePattern();
					return true;
				}
			}

			if (safeTarget != -1 && safeTarget != startPos) {
				//先移动精灵(位移动画)再更新逻辑坐标, 避免"逻辑位置已变但画面停留在原地"的脱节
				if (sprite != null && sprite.parent != null) {
					int from = pos;
					move( safeTarget );
					sprite.jump( from, safeTarget, null );
				} else {
					move( safeTarget );
				}
			}

			//沿途命中伤害(不含起点与墙后)
			for (int cell : dashPath) {
				if (cell == safeTarget) continue;
				if (Dungeon.level.solid[cell]) continue;
				Char ch = Actor.findChar( cell );
				if (ch != null && ch != this && ch.alignment != alignment) {
					ch.damage( Random.NormalIntRange( 10, 15 ), this );
					if (ch == Dungeon.hero && !ch.isAlive()) {
						Statistics.qualifiedForBossChallengeBadge = false;
						Statistics.bossScores[0] -= 100;
					}
				}
			}

			//落地演出: 震动+落石音效
			Sample.INSTANCE.play( Assets.Sounds.ROCKS );
			PixelScene.shake( 3, 0.5f );
			if (sprite instanceof SuperGiantSlimeSprite) {
				((SuperGiantSlimeSprite) sprite).landEffect();
			}

			//统计撞墙停点周围8格空格, 50%标记感叹号 -> 下回合落石
			prepareRockfall( safeTarget );

			//冲刺为位移结算, 同步推进pattern并收尾(无攻击动画回调, 直接消费本回合)
			finishDash();
			return true;
		}

		//异常兜底(不应到达): 结算收尾
		dashStage = 0;
		leapVariant = 0;
		finishDash();
		return true;
	}

	//冲刺收尾: 若此轮冲刺同时"已经开始落石预警", 则由DelayedRockFall单独结算; 此处仅清状态+推进pattern
	private void finishDash() {
		leapVariant = 0;
		dashPath.clear();
		dashLanding = -1;
		//冲刺后休息2回合: 期间不进行攻击
		dashRestTurns = 2;
		advancePattern();
	}

	private void dashVariantSettled() {
		//占位: 冲刺分支已在途中结算, 收尾由finishDash处理
	}

	//计算冲刺路径: 朝玩家方向的单一主轴(横或纵)直线延伸, 最长10格, 撞墙/边界/不可通行停
	private void computeDashPath( int targetCell ) {
		dashPath.clear();
		int fx = pos % Dungeon.level.width();
		int fy = pos / Dungeon.level.width();
		int tx = targetCell % Dungeon.level.width();
		int ty = targetCell / Dungeon.level.width();
		int dx = Integer.signum( tx - fx );
		int dy = Integer.signum( ty - fy );
		//主轴判定: 与forwardCell一致, 取差值较大轴, 另一轴归零 → 冲刺只能横或纵, 不可斜向
		if (Math.abs( tx - fx ) >= Math.abs( ty - fy )) {
			dy = 0;
		} else {
			dx = 0;
		}
		//沿主轴延伸至撞墙/边界/最长10格
		int cell = pos;
		for (int i = 0; i < 10; i++) {
			int next = cell + dx + dy * Dungeon.level.width();
			if (next < 0 || next >= Dungeon.level.length()) break;
			if (Dungeon.level.solid[next]) break;
			dashPath.add( next );
			cell = next;
		}
		//停点=路径终点(撞墙格或最长距离处)
		dashLanding = dashPath.isEmpty() ? pos : dashPath.get( dashPath.size() - 1 );
	}

	//冲刺路径警示: 对路径格打感叹号/警示粒子(聚焦可视化)
	private void warnPathCells() {
		if (sprite instanceof SuperGiantSlimeSprite) {
			((SuperGiantSlimeSprite) sprite).warnCells( dashPath );
		}
	}

	//安全停点: 撞墙格/被占则向起点回溯取第一个可落脚点(与单位不重叠、可通行、LARGE开阔)
	private int safeDashLanding( int landing ) {
		if (canDashStand( landing )) return landing;
		//沿路径反向找最近安全格
		for (int i = dashPath.size() - 1; i >= 0; i--) {
			if (canDashStand( dashPath.get( i ) )) {
				return dashPath.get( i );
			}
		}
		return pos;   //全被堵则停在原地
	}

	private boolean canDashStand( int cell ) {
		return cell >= 0 && cell < Dungeon.level.length()
				&& !Dungeon.level.solid[cell]
				&& Dungeon.level.openSpace[cell]
				&& Actor.findChar( cell ) == null;
	}

	//统计冲刺停点周围8格空格, 落石数量=空格总数的50%(向上取整), 随机挑选标记感叹号 -> 下回合落石
	private void prepareRockfall( int center ) {
		rockfallCells.clear();
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = center + n;
			if (cell >= 0 && cell < Dungeon.level.length()
					&& !Dungeon.level.solid[cell]
					&& Actor.findChar( cell ) == null) {
				candidates.add( cell );
			}
		}

		//落石数量 = 8格内所有空格数量的50% (向上取整)
		int rocks = (candidates.size() + 1) / 2;
		for (int i = 0; i < rocks && !candidates.isEmpty(); i++) {
			int idx = Random.Int( candidates.size() );
			int cell = candidates.remove( idx );
			rockfallCells.add( cell );
			GameScene.targetedCell( cell, 1f );
		}

		if (!rockfallCells.isEmpty()) {
			Buff.append( this, ChargingRockFall.class, 1f ).setRockPositions( rockfallCells );
		}
	}

	//攻击结算(幂等): 范围砸击伤害 + 解除暴露 + 回合消耗
	private void smashSettledAttack() {
		if (smashSettled) {
			return;
		}
		smashSettled = true;
		executeSmashDamage();
		Invisibility.dispel( this );
		spend( attackDelay() );
		next();
	}

	//跳跃砸击结算(幂等): 以标记中心为中心的5x5, 中心格250%、其余125%
	private void smashSettledLeap() {
		if (smashSettled) {
			return;
		}
		smashSettled = true;
		executeLeapDamage();
		Invisibility.dispel( this );
		dashRestTurns = 2; //跳跃砸击后休息2回合（复用冲刺休息机制，期间不攻击）
		spend( attackDelay() );
		next();
	}

	//跳跃范围结算: 以标记中心(jumpCenter)5x5内所有敌方直接伤害
	//中心格=damageRoll()*2.5(250%), 其余格=damageRoll()*1.25(125%)
	private void executeLeapDamage() {
		int center = jumpCenter;
		for (int cell : areaCells( center, 2 )) {
			Char ch = Actor.findChar( cell );
			//砸击为地面冲击波：漂浮(飞行/漂浮状态)的单位浮空，不受砸击伤害
			if (ch != null && ch != this && ch.alignment != alignment && !ch.flying) {
				try {
					int dmg = (cell == center)
							? Math.round( damageRoll() * 2.5f )
							: Math.round( damageRoll() * 1.25f );
					slamHit( ch, dmg );
					if (ch == Dungeon.hero && !ch.isAlive()) {
						Statistics.qualifiedForBossChallengeBadge = false;
						Statistics.bossScores[0] -= 100;
					}
				} catch (Throwable t) {
					com.watabou.noosa.Game.reportException( t );
				}
			}
		}
	}

	//攻击动画完成回调(兼容旧路径/兜底): 直接结算
	@Override
	public void onAttackComplete() {
		smashSettledAttack();
	}

	//砸击命中判定（2026-10-16）：不再必定命中——以本BOSS命中属性(attackSkill=28)对目标闪避(defenseSkill)掷骰；
	//命中视为近战攻击：先走目标近战防御反应(defenseProc，如格挡)，再结算伤害。
	//未命中显示闪避飘字、不造成伤害；漂浮单位仍不参与(由各调用点的 flying 过滤排除)。
	//冲刺沿途伤害与落石伤害维持原口径，不在此列。
	private void slamHit( Char ch, int dmg ) {
		if (!Char.hit( this, ch, false )) {
			if (ch.sprite != null) {
				ch.sprite.showStatus( CharSprite.NEUTRAL, ch.defenseVerb() );
			}
			if (Dungeon.level.heroFOV[pos] || Dungeon.level.heroFOV[ch.pos]) {
				Sample.INSTANCE.play( Assets.Sounds.MISS );
			}
			return;
		}
		dmg = ch.defenseProc( this, dmg );
		ch.damage( dmg, this );
	}

	//对自身周围1格内所有敌方单位结算砸击伤害(命中判定 + 近战防御反应, 见 slamHit)
	//单个目标结算异常(如目标死亡流程)不允许中断游戏主循环, 否则渲染线程崩溃会表现为硬卡死
	private void executeSmashDamage() {
		for (int cell : areaCells( pos, 1 )) {
			Char ch = Actor.findChar( cell );
			//砸击为地面冲击波：漂浮(飞行/漂浮状态)的单位浮空，不受砸击伤害
			if (ch != null && ch != this && ch.alignment != alignment && !ch.flying) {
				try {
					slamHit( ch, damageRoll() );
					if (ch == Dungeon.hero && !ch.isAlive()) {
						Statistics.qualifiedForBossChallengeBadge = false;
						Statistics.bossScores[0] -= 100;
					}
				} catch (Throwable t) {
					com.watabou.noosa.Game.reportException( t );
				}
			}
		}
	}

	//砸击演出: 警示格爆发+震屏+落地粒子
	private void smashFx() {
		if (sprite instanceof SuperGiantSlimeSprite) {
			SuperGiantSlimeSprite s = (SuperGiantSlimeSprite) sprite;
			s.triggerWarn();
			s.landEffect();
		}
	}

	//循环推进(毒雾独立后, 原地跳砸<->跳跃交替; pattern=1废弃)
	private void advancePattern() {
		pattern = (pattern == 0) ? 2 : 0;
	}

	//计算超前2格中心: 玩家位置朝"BOSS→玩家"方向(dominant轴)延伸dist格
	private int forwardCell( int fromCell, int dist ) {
		int fx = fromCell % Dungeon.level.width();
		int fy = fromCell / Dungeon.level.width();
		int px = pos % Dungeon.level.width();
		int py = pos / Dungeon.level.width();
		int dx = Integer.signum( fx - px );
		int dy = Integer.signum( fy - py );
		//dominant轴取差值较大者, 得到单一方向
		if (Math.abs( fx - px ) >= Math.abs( fy - py )) {
			dy = 0;
		} else {
			dx = 0;
		}
		int cell = fromCell + dx * dist + dy * dist * Dungeon.level.width();
		if (cell < 0 || cell >= Dungeon.level.length()) return -1;
		return cell;
	}

	//晓在最远3x3空格: 在地图内找一个"尽量远"且3x3全可通行开阔的落点, 失败返回-1
	private int farOpen3x3( Char target ) {
		//以玩家为参照, 遍历若干候选: 取距boss较远且3x3开阔的空格
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i = 0; i < Dungeon.level.length(); i++) {
			if (i == pos) continue;
			if (isOpen3x3( i )) {
				candidates.add( i );
			}
		}
		if (candidates.isEmpty()) return -1;
		//选距玩家最远的候选
		int best = candidates.get( 0 );
		for (int c : candidates) {
			if (Dungeon.level.trueDistance( c, target.pos ) > Dungeon.level.trueDistance( best, target.pos )) {
				best = c;
			}
		}
		return best;
	}

	//某格为3x3(±1)全可通行且开阔(不要求全空, 但落点自身需可站)
	private boolean isOpen3x3( int center ) {
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int cell = center + dx + dy * Dungeon.level.width();
				if (cell < 0 || cell >= Dungeon.level.length()) return false;
				if (Dungeon.level.solid[cell]) return false;
			}
		}
		return canDashStand( center );
	}

	//召换跳跃技: 独立多回合状态机(不可打断), 返回true表示已消费本回合
	private boolean advanceSummonLeap() {
		switch (summonLeapStage) {
			case 1:
				//已标记远落点: 下一回合跳过去
				summonLeapStage = 2;
				summonLeapTurns = 0;
				//跳至落点
				if (summonLeapDest != -1 && summonLeapDest != pos) {
					int oldPos = pos;
					move( summonLeapDest );
					if (sprite != null && sprite.parent != null) {
						sprite.jump( oldPos, summonLeapDest, null );
					}
				}
				if (sprite instanceof SuperGiantSlimeSprite) {
					((SuperGiantSlimeSprite) sprite).clearWarn();
				}
				if (Dungeon.level.heroFOV[pos]) {
					GLog.n( Messages.get( this, "summon_land" ) );
				}
				spend( attackDelay() );
				return true;
			case 2:
				//停留8回合(期间仍可正常移动/砸击): 每回合停留计数, 期间允许normal行动但不打断本技
				summonLeapTurns++;
				if (summonLeapTurns >= 8) {
					//8回合后: 标记玩家位置3x3
					summonLeapStage = 3;
					if (Dungeon.hero != null) {
						summonLeapCenter = Dungeon.hero.pos;
						warnArea( summonLeapCenter, 1 );
						if (Dungeon.level.heroFOV[pos]) {
							GLog.n( Messages.get( this, "summon_aim" ) );
							sprite.showStatus( CharSprite.WARNING, Messages.get( this, "!!!" ) );
						}
					}
					spend( attackDelay() );
				} else {
					//停留期间按正常HUNTING处理(可移动/可原地跳砸), 但不打断总状态机
					//词条挑战·镜像分裂：镜像不封印楼层
					if (!BossAffixFuncs.isMirror(this)) {
						Dungeon.level.seal();
					}
					return super.act();
				}
				return true;
			case 3:
				//已标记玩家3x3: 蓄力范围+1
				summonLeapStage = 4;
				if (sprite instanceof SuperGiantSlimeSprite) {
					if (summonLeapCenter != -1) {
						((SuperGiantSlimeSprite) sprite).warnCells( areaCells( summonLeapCenter, 2 ) );
					}
				}
				Sample.INSTANCE.play( Assets.Sounds.CHARGEUP );
				if (Dungeon.level.heroFOV[pos]) {
					GLog.n( Messages.get( this, "charge" ) );
				}
				spend( attackDelay() );
				return true;
			case 4:
				//已蓄力: 跳至玩家中心砸5x5
				summonLeapStage = 0;
				smashSettled = false;
				int center = summonLeapCenter;
				summonLeapCenter = -1;
				int landing = chooseLanding( center );
				if (landing != -1) {
					int oldPos = pos;
					if (landing != pos) {
						move( landing );
						if (sprite != null && sprite.parent != null) {
							sprite.jump( oldPos, landing, null );
						}
					}
				}
				if (sprite != null && sprite.parent != null) {
					final int c = center;
					sprite.attack( c, new Callback() {
						@Override
						public void call() {
							settleSummonSmash( c );
						}
					} );
					smashFx();
					return false;
				} else {
					settleSummonSmash( center );
					return true;
				}
			default:
				//异常: 复位
				summonLeapStage = 0;
				return super.act();
		}
	}

	//召换砸击结算(幂等): 5x5范围, 中心250%其余125%
	private void settleSummonSmash( int center ) {
		if (smashSettled) {
			return;
		}
		smashSettled = true;
		for (int cell : areaCells( center, 2 )) {
			Char ch = Actor.findChar( cell );
			//砸击为地面冲击波：漂浮(飞行/漂浮状态)的单位浮空，不受砸击伤害
			if (ch != null && ch != this && ch.alignment != alignment && !ch.flying) {
				try {
					int dmg = (cell == center)
							? Math.round( damageRoll() * 2.5f )
							: Math.round( damageRoll() * 1.25f );
					slamHit( ch, dmg );
					if (ch == Dungeon.hero && !ch.isAlive()) {
						Statistics.qualifiedForBossChallengeBadge = false;
						Statistics.bossScores[0] -= 100;
					}
				} catch (Throwable t) {
					com.watabou.noosa.Game.reportException( t );
				}
			}
		}
		Invisibility.dispel( this );
		spend( attackDelay() );
		next();
	}

	//开始召换跳跃技: 生命<50%触发召唤时调用
	private void startSummonLeap() {
		summonLeapStage = 1;
		summonLeapTurns = 0;
		if (Dungeon.hero != null) {
			summonLeapDest = farOpen3x3( Dungeon.hero );
			if (summonLeapDest != -1) {
				//标记远落点3x3
				if (sprite instanceof SuperGiantSlimeSprite) {
					((SuperGiantSlimeSprite) sprite).warnCells( areaCells( summonLeapDest, 1 ) );
				}
				if (Dungeon.level.heroFOV[pos]) {
					GLog.n( Messages.get( this, "summon_leap" ) );
					sprite.showStatus( CharSprite.WARNING, Messages.get( this, "!!!" ) );
				}
			}
		}
	}

	//使用方法(chooseLanding中央参数化)
	private int chooseLanding( int center ) {
		if (canLand( center )) return center;
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int cell : areaCells( center, 2 )) {
			if (cell != center && canLand( cell )) {
				candidates.add( cell );
			}
		}
		if (candidates.isEmpty()) return -1;
		return Random.element( candidates );
	}

	//警示: 自身周围1格
	private void warnAround() {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = pos + n;
			if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]) {
				cells.add( cell );
			}
		}
		if (sprite instanceof SuperGiantSlimeSprite) {
			((SuperGiantSlimeSprite) sprite).warnCells( cells );
		}
	}

	//警示: 以center为中心的方形范围
	private void warnArea( int center, int dist ) {
		if (sprite instanceof SuperGiantSlimeSprite) {
			((SuperGiantSlimeSprite) sprite).warnCells( areaCells( center, dist ) );
		}
	}

	private void clearWarnFx() {
		if (sprite instanceof SuperGiantSlimeSprite) {
			((SuperGiantSlimeSprite) sprite).clearWarn();
		}
	}

	//方式2: 第2格环(距离恰为2)随机3~4个通行格播散毒雾(原版扩散逻辑)
	private void releaseToxicGas() {
		ArrayList<Integer> ring = new ArrayList<>();
		for (int dy = -2; dy <= 2; dy++) {
			for (int dx = -2; dx <= 2; dx++) {
				if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != 2) continue;
				int cell = pos + dx + dy * Dungeon.level.width();
				if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]) {
					ring.add( cell );
				}
			}
		}
		int count = Math.min( Random.NormalIntRange( 3, 4 ), ring.size() );
		for (int i = 0; i < count; i++) {
			int cell = Random.element( ring );
			ring.remove( (Integer) cell );
			GameScene.add( Blob.seed( cell, 20, ToxicGas.class ) );
		}
	}

	//方式3落点: 优先标记中心格, 被挡则5x5(±2)内随机空格, 全无则-1(原地砸保底)
	private int chooseLanding() {
		return chooseLanding( jumpCenter );
	}

	private boolean canLand( int cell ) {
		//LARGE: 落点还需开阔格(openSpace), 避免跳跃后卡在窄格
		return cell >= 0 && cell < Dungeon.level.length()
				&& Dungeon.level.passable[cell] && Dungeon.level.openSpace[cell]
				&& Actor.findChar( cell ) == null;
	}

	//以center为中心、切比雪夫距离<=dist的通行格集合
	private ArrayList<Integer> areaCells( int center, int dist ) {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int dy = -dist; dy <= dist; dy++) {
			for (int dx = -dist; dx <= dist; dx++) {
				int cell = center + dx + dy * Dungeon.level.width();
				if (cell >= 0 && cell < Dungeon.level.length() && Dungeon.level.passable[cell]) {
					cells.add( cell );
				}
			}
		}
		return cells;
	}

	//自身周围dist格内的通行空格(召唤用); requireOpen=true 时仅开阔格(LARGE单位专用)
	private ArrayList<Integer> spawnCellsAround( int dist, boolean requireOpen ) {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int dy = -dist; dy <= dist; dy++) {
			for (int dx = -dist; dx <= dist; dx++) {
				if (dx == 0 && dy == 0) continue;
				int cell = pos + dx + dy * Dungeon.level.width();
				if (cell >= 0 && cell < Dungeon.level.length()
						&& Dungeon.level.passable[cell]
						&& (!requireOpen || Dungeon.level.openSpace[cell])
						&& Actor.findChar( cell ) == null) {
					cells.add( cell );
				}
			}
		}
		return cells;
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (dmg > 0) com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		//词条挑战·镜像分裂：镜像不占血条、不封印楼层（否则真BOSS死亡解锁后会被镜像重新锁死）
		if (!BossAffixFuncs.isMirror(this) && !BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
			Dungeon.level.seal();
		}
		boolean wasAbove = HP * 2 >= HT;
		super.damage( dmg, src );
		//血量比例驱动巨型形态: <50%失去巨型(可过门)+缩小体型, >=50%恢复
		updateGiantForm();
		//怒吼: 非魔法伤害从>=50%跌破的那一次(回血后可再次触发)
		//词条挑战·镜像分裂：镜像不触发怒吼/召唤/分裂链（怒吼会再召唤，导致镜像滚雪球与卡死）
		if (isAlive() && wasAbove && HP * 2 < HT && !roared && !isMagicSource( src )
				&& !BossAffixFuncs.isMirror(this)) {
			roared = true;
			roar();
		}
		if (isAlive() && HP * 2 >= HT) {
			roared = false;
		}
		LockedFloor lock = Dungeon.hero.buff( LockedFloor.class );
		if (lock != null && !isImmune( src.getClass() ) && !isInvulnerable( src.getClass() )) {
			if (Dungeon.isChallenged( Challenges.STRONGER_BOSSES ))   lock.addTime( dmg );
			else                                                    lock.addTime( dmg * 1.5f );
		}
	}

	//血量比例驱动巨型形态:
	// 血量<50%: 移除LARGE属性(可过门)并缩小体型; 血量>=50%: 恢复LARGE属性并还原体型(按是否分裂)
	private void updateGiantForm() {
		boolean belowHalf = HP * 2 < HT;
		boolean hasLarge = properties.contains( Property.LARGE );
		if (belowHalf && hasLarge) {
			properties.remove( Property.LARGE );
			if (sprite instanceof SuperGiantSlimeSprite) {
				((SuperGiantSlimeSprite) sprite).applyLowHpScale( splitDone );
			}
		} else if (!belowHalf && !hasLarge) {
			properties.add( Property.LARGE );
			if (sprite instanceof SuperGiantSlimeSprite) {
				((SuperGiantSlimeSprite) sprite).restoreScale( splitDone );
			}
		}
	}

	//法杖类为魔法伤害, 其余(近战/投掷/弓/陷阱等)为非魔法
	private boolean isMagicSource( Object src ) {
		return src instanceof Wand;
	}

	//怒吼: 普通模式召唤史莱姆; 更强的BOSS挑战标记分裂
	private void roar() {
		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
		PixelScene.shake( 3, 0.4f );
		yell( Messages.get( this, "roar" ) );
		GLog.n( Messages.get( this, "roar_hint" ) );

		if (Dungeon.isChallenged( Challenges.STRONGER_BOSSES )) {
			//更强的BOSS: 自身眩晕1回合, 眩晕结束后分裂(眩晕中被击杀则不分裂)
			pendingSplit = true;
			Buff.affect( this, Paralysis.class, 1f );
			GLog.n( Messages.get( this, "split_warn" ) );
		} else {
			//普通模式: 2格内随机2空格召唤原版史莱姆(各眩晕2回合)
			ArrayList<Integer> cells = spawnCellsAround( 2, false );
			int toSpawn = Math.min( 2, cells.size() );
			for (int i = 0; i < toSpawn; i++) {
				int cell = Random.element( cells );
				cells.remove( (Integer) cell );
				Slime s = new Slime();
				s.pos = cell;
				s.state = s.HUNTING;
				Buff.append( s, Paralysis.class, 2f );
				GameScene.add( s );
				//召唤物标记（隐藏）：心之钢·击杀召唤怪物不叠层（口径见 SummonTags）
				Buff.affect( s, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark.class );
				Dungeon.level.occupyCell( s );
			}
			GLog.n( Messages.get( this, "summon" ) );
		}

		//召唤跳跃技: 生命<50%触发召唤时, 追加远跳-停留-追击砸击链(不可打断)
		startSummonLeap();
	}

	//更强的BOSS: 分裂执行(眩晕结束后)
	private void executeSplit() {
		pendingSplit = false;
		splitDone = true;

		//召唤2只巨大史莱姆(各眩晕1回合); GiantSlime为LARGE, 需开阔格生成
		ArrayList<Integer> cells = spawnCellsAround( 2, true );
		int toSpawn = Math.min( 2, cells.size() );
		for (int i = 0; i < toSpawn; i++) {
			int cell = Random.element( cells );
			cells.remove( (Integer) cell );
			GiantSlime g = new GiantSlime();
			g.pos = cell;
			g.state = g.HUNTING;
			Buff.append( g, Paralysis.class, 1f );
			GameScene.add( g );
			//召唤物标记（隐藏）：心之钢·击杀召唤怪物不叠层（口径见 SummonTags）
			Buff.affect( g, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SummonedMark.class );
			Dungeon.level.occupyCell( g );
			//词条挑战·BOSS词条：召唤物增幅（分裂体）
			BossAffixFuncs.onSummon(this, g);
		}

		//自身体型缩小
		if (sprite instanceof SuperGiantSlimeSprite) {
			((SuperGiantSlimeSprite) sprite).applySplitScale();
		}

		//分裂后: HT与HP一同减为当前血量的50%, 以新HT满血继续战斗
		HT = Math.max( 1, HP / 2 );
		HP = HT;

		Sample.INSTANCE.play( Assets.Sounds.CHALLENGE );
		PixelScene.shake( 4, 0.5f );
		GLog.n( Messages.get( this, "split" ) );

		spend( 1f );   //分裂消耗一回合
	}

	@Override
	public void die( Object cause ) {

		//死亡清理: 清除警示粒子与落石预警
		clearWarnFx();
		if (buff( ChargingRockFall.class ) != null) {
			buff( ChargingRockFall.class ).detach();
		}

		//词条挑战·镜像分裂：镜像死亡不触发通关结算/掉落（避免提前结束BOSS战）。
		//判定必须在 super.die() 之前——镜像标记若在结算链中被清除，会导致误触发 unseal/bossSlain
		if (BossAffixFuncs.isMirror(this)) {
			super.die( cause );
			return;
		}

		super.die( cause );

		Dungeon.level.unseal();

		GameScene.bossSlain();
		Dungeon.level.drop( new WornKey( Dungeon.depth ), pos ).sprite.drop();
		//钥匙若掉进深渊被丢弃，立刻在地图中间补一把（详见 SewerBossLevel.ensureBossKey）
		if (Dungeon.level instanceof com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel) {
			((com.shatteredpixel.shatteredpixeldungeon.levels.SewerBossLevel) Dungeon.level).ensureBossKey();
		}

		//60% chance of 2 blobs, 30% chance of 3, 10% chance for 4. Average of 2.5
		int blobs = Random.chances( new float[]{0, 0, 6, 3, 1} );
		for (int i = 0; i < blobs; i++) {
			int ofs;
			do {
				ofs = PathFinder.NEIGHBOURS8[Random.Int( 8 )];
			} while (!Dungeon.level.passable[pos + ofs]);
			Dungeon.level.drop( new GooBlob(), pos + ofs ).sprite.drop( pos );
		}

		//拥有宠物史莱姆（无论死活）时，额外掉落粘液球（10%，不占用原有掉落）
		Slime.tryDropSlimeBall( this, 0.10f );

		Badges.validateBossSlain();
		if (Statistics.qualifiedForBossChallengeBadge) {
			Badges.validateBossChallengeCompleted();
		}
		Statistics.bossScores[0] += 1000;

		yell( Messages.get( this, "defeated" ) );

		//额外掉落: 必定触发其一, [史莱姆护甲/宠物史莱姆]各50%
		if (Random.Int( 2 ) == 0) {
			Dungeon.level.drop( new SlimeArmor(), pos ).sprite.drop();
		} else {
			spawnPetSlime();
		}
	}

	//宠物史莱姆: 在BOSS旁空格直接生成实体跟随玩家(非LARGE, 无需开阔格)
	private void spawnPetSlime() {
		ArrayList<Integer> cells = spawnCellsAround( 2, false );
		if (cells.isEmpty()) cells.add( pos );
		int cell = Random.element( cells );
		PetSlime pet = new PetSlime();
		pet.pos = cell;
		GameScene.add( pet );
		Dungeon.level.occupyCell( pet );
		//保底登记：获得宠物的瞬间即写入玩家身上的记忆buff（随存档持久化），
		//此后无论宠物因何种原因消失都能被保底还原
		PetSlime.markOwned( pet );
		GLog.p( Messages.get( this, "pet_drop" ) );
	}

	@Override
	public void notice() {
		super.notice();
		com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(this);
		//词条挑战·镜像分裂：镜像不占血条、不封印楼层
		if (!BossAffixFuncs.isMirror(this) && !BossHealthBar.isAssigned()) {
			BossHealthBar.assignBoss( this );
			Dungeon.level.seal();
			yell( Messages.get( this, "notice" ) );
			for (Char ch : Actor.chars()) {
				if (ch instanceof DriedRose.GhostHero) {
					((DriedRose.GhostHero) ch).sayBoss();
				}
			}
		}
	}

	//移动时取消警示(下次需重新警示); 召唤跳跃技不因移动取消
	@Override
	protected boolean getCloser( int target ) {
		if (warning || leapStage != 0 || dashStage != 0) {
			warning = false;
			leapStage = 0;
			dashStage = 0;
			dashPath.clear();
			rockfallCells.clear();
			clearWarnFx();
			if (sprite != null) {
				sprite.idle();
			}
		}
		return super.getCloser( target );
	}

	@Override
	protected boolean getFurther( int target ) {
		if (warning || leapStage != 0 || dashStage != 0) {
			warning = false;
			leapStage = 0;
			dashStage = 0;
			dashPath.clear();
			rockfallCells.clear();
			clearWarnFx();
			if (sprite != null) {
				sprite.idle();
			}
		}
		return super.getFurther( target );
	}

	@Override
	public void updateSpriteState() {
		super.updateSpriteState();
		//读档恢复分裂/低血量的体型(低血量优先)
		if (sprite instanceof SuperGiantSlimeSprite) {
			if (HP * 2 < HT) {
				((SuperGiantSlimeSprite) sprite).applyLowHpScale( splitDone );
			} else if (splitDone) {
				((SuperGiantSlimeSprite) sprite).applySplitScale();
			}
		}
	}

	private static final String PATTERN       = "sgs_pattern";
	private static final String WARNING       = "sgs_warning";
	private static final String LEAP_VARIANT  = "sgs_leap_variant";
	private static final String LEAP_STAGE    = "sgs_leap_stage";
	private static final String JUMP_CENTER   = "sgs_jump_center";
	private static final String DASH_STAGE    = "sgs_dash_stage";
	private static final String DASH_LANDING  = "sgs_dash_landing";
	private static final String SUMMON_STAGE  = "sgs_summon_stage";
	private static final String SUMMON_TURNS  = "sgs_summon_turns";
	private static final String SUMMON_DEST   = "sgs_summon_dest";
	private static final String SUMMON_CENTER = "sgs_summon_center";
	private static final String ROARED        = "sgs_roared";
	private static final String PENDING_SPLIT = "sgs_pending_split";
	private static final String SPLIT_DONE    = "sgs_split_done";
	private static final String GAS_RELEASED  = "sgs_gas_released";
	private static final String DASH_REST     = "sgs_dash_rest";
	private static final String DASH_PATH     = "sgs_dash_path";
	private static final String ROCKFALL_CELLS= "sgs_rockfall_cells";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PATTERN, pattern );
		bundle.put( WARNING, warning );
		bundle.put( LEAP_VARIANT, leapVariant );
		bundle.put( LEAP_STAGE, leapStage );
		bundle.put( JUMP_CENTER, jumpCenter );
		bundle.put( DASH_STAGE, dashStage );
		bundle.put( DASH_LANDING, dashLanding );
		bundle.put( SUMMON_STAGE, summonLeapStage );
		bundle.put( SUMMON_TURNS, summonLeapTurns );
		bundle.put( SUMMON_DEST, summonLeapDest );
		bundle.put( SUMMON_CENTER, summonLeapCenter );
		bundle.put( ROARED, roared );
		bundle.put( PENDING_SPLIT, pendingSplit );
		bundle.put( SPLIT_DONE, splitDone );
		bundle.put( GAS_RELEASED, gasReleased );
		bundle.put( DASH_REST, dashRestTurns );
		//冲刺路径与落石格必须入档：dashStage==1/2 中途读档时若丢失会空转（伤害白嫖、落石不标记）
		int[] dp = new int[dashPath.size()];
		for (int i = 0; i < dp.length; i++) dp[i] = dashPath.get(i);
		bundle.put( DASH_PATH, dp );
		int[] rf = new int[rockfallCells.size()];
		for (int i = 0; i < rf.length; i++) rf[i] = rockfallCells.get(i);
		bundle.put( ROCKFALL_CELLS, rf );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		pattern = bundle.getInt( PATTERN );
		warning = bundle.getBoolean( WARNING );
		leapVariant = bundle.getInt( LEAP_VARIANT );
		leapStage = bundle.getInt( LEAP_STAGE );
		jumpCenter = bundle.getInt( JUMP_CENTER );
		dashStage = bundle.getInt( DASH_STAGE );
		dashLanding = bundle.getInt( DASH_LANDING );
		summonLeapStage = bundle.getInt( SUMMON_STAGE );
		summonLeapTurns = bundle.getInt( SUMMON_TURNS );
		summonLeapDest = bundle.getInt( SUMMON_DEST );
		summonLeapCenter = bundle.getInt( SUMMON_CENTER );
		roared = bundle.getBoolean( ROARED );
		pendingSplit = bundle.getBoolean( PENDING_SPLIT );
		splitDone = bundle.getBoolean( SPLIT_DONE );
		gasReleased = bundle.getBoolean( GAS_RELEASED );
		dashRestTurns = bundle.getInt( DASH_REST );
		dashPath.clear();
		if (bundle.contains( DASH_PATH )) {
			for (int c : bundle.getIntArray( DASH_PATH )) dashPath.add( c );
		}
		rockfallCells.clear();
		if (bundle.contains( ROCKFALL_CELLS )) {
			for (int c : bundle.getIntArray( ROCKFALL_CELLS )) rockfallCells.add( c );
		}
		//一致性兜底：标记回合(dashStage==1)却无路径（旧档缺键）→ 放弃本次冲刺，避免空转/伤害白嫖
		if (dashStage == 1 && dashPath.isEmpty()) dashStage = 0;

		//词条挑战·镜像分裂：镜像读档后不占血条
		if (state != SLEEPING && !BossAffixFuncs.isMirror(this)) BossHealthBar.assignBoss( this );
		if (HP * 2 <= HT && !BossAffixFuncs.isMirror(this)) BossHealthBar.bleed( true );

		//读档同步巨型形态(属性与体型由当前血量决定)
		updateGiantForm();

		//防御: 毒雾独立后不应出现pattern==1
		if (pattern == 1) {
			advancePattern();
		}
	}

	//冲刺落石: 对单格敌人造成8~12伤(感叹号已由prepareRockfall标记)
	public static class ChargingRockFall extends DelayedRockFall {

		@Override
		public void affectChar( Char ch ) {
			ch.damage( Random.NormalIntRange( 8, 12 ), this );
			if (ch == Dungeon.hero && !ch.isAlive()) {
				Dungeon.fail( SuperGiantSlime.class );
				GLog.n( Messages.get( SuperGiantSlime.class, "rockfall_kill" ) );
			}
		}
	}
}
