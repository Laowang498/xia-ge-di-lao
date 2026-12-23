/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 集束火箭-蹦蹦（DeathCaveRocketBot）：死亡洞窟远程机器人。
 *
 * 属性（用户 2026-11-14 / 2026-11-16 口径）：生命30 / 攻击7~10 / 命中30 / 闪避13 / 防御0~4 / 经验8。
 * 过载抗性 1（需 4 次非电场电流才过载）。
 * 掉落：随机 1~5 阶投掷物（含 1 阶）——本局首次击杀 42%，后续 15%。
 * 绝命精英挑战：侦测范围 +2。
 *
 * 行为：
 *  - 远程（6 格，需直线视线）；敌人距离 ≤2 时向反方向逃跑；
 *  - 每次攻击连续发射 4 枚火箭弹（困难词条 5 枚且无视 30% 防御），
 *    每枚独立选中视野内敌人、独立命中判定、独立结算，按 0.15 秒真实间隔逐枚飞出（非同时）；
 *    连发调度见 effects/DeathCaveRocketVolleyFx；
 *  - 发射完毕进入 2 回合换弹，期间无法攻击（仍可移动）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.effects.DeathCaveRocketFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.DeathCaveRocketVolleyFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveRocketBotSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class DeathCaveRocketBot extends DeathCaveRobot {

	/** 远程射程 */
	public static final int RANGE = 6;
	/** 基础连发数 */
	public static final int ROCKETS = 4;
	/** 困难词条连发数 */
	public static final int ROCKETS_HARD = 5;
	/** 单发伤害区间（2026-11-16 基础最低/最高 +2：5~8 → 7~10） */
	public static final int DMG_MIN = 7;
	public static final int DMG_MAX = 10;
	/** 换弹回合 */
	private static final int RELOAD_TURNS = 2;

	// ==================== 棋局特化（2026-12-09 地牢之弈） ====================
	/** 棋局：每级星级 +2 枚导弹（1★4 / 2★6 / 3★8） */
	public static final int CHESS_ROCKETS_PER_STAR = 2;
	/** 棋局：每发导弹受额外攻击力加成的比例 */
	public static final float CHESS_ROCKET_BONUS = 0.30f;

	/** 火箭弹伤害源（物理：不注册 AntiMagic） */
	public static class RocketDamage {}

	/** 本次连发是否进行中（真实时间演出，不随 Actor 时间同帧推进）。 */
	private boolean volleyActive = false;
	/** 换弹剩余回合 */
	private int reloadTurns = 0;

	{
		spriteClass = DeathCaveRocketBotSprite.class;

		HP = HT = 30;
		defenseSkill = 13;

		EXP = 8;
		lootChance = 0f;

		// 绝命精英挑战：侦测范围 +2（基础 7 = 射程 6 + 1）
		viewDistance = 7 + (Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 2 : 0);
	}

	@Override
	public int overloadResistance() {
		return 1;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(DMG_MIN, DMG_MAX);
	}

	@Override
	public int attackSkill(Char target) {
		return 30;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 4);
	}

	// ==================== 远程 ====================

	@Override
	protected boolean canAttack(Char enemy) {
		if (chessSkillsSealed()) return super.canAttack(enemy);
		// 棋局（2026-12-09）：站桩远程——射程内有直线视线的敌方棋子即可开火；取消换弹冷却
		if (chessUnit != null) {
			return !volleyActive && pickTarget() != null;
		}
		if (reloadTurns > 0 || volleyActive) return false;
		return super.canAttack(enemy)
				|| clearShotTo(enemy);
	}

	@Override
	protected boolean doAttack(Char enemy) {
		if (chessSkillsSealed()) return super.doAttack(enemy);

		// 棋局（2026-12-09）：原地连射，不走近战；当前无目标时原地待机
		if (chessUnit != null) {
			if (volleyActive || pickTarget() == null) {
				spend(TICK);
				return true;
			}
			beginVolley();
			spend(0.1f);
			return true;
		}

		// 近身时优先交给逃跑逻辑（act 中已处理），此处只处理可远程的目标
		if (!Dungeon.level.adjacent(pos, enemy.pos)
				&& Dungeon.level.distance(pos, enemy.pos) <= RANGE
				&& new Ballistica(pos, enemy.pos, Ballistica.PROJECTILE).collisionPos == enemy.pos) {
			beginVolley();
			spend(0.1f);
			return true;
		}

		return super.doAttack(enemy);
	}

	@Override
	protected boolean act() {

		// 换弹：无法攻击，但允许移动/索敌；棋局没有换弹
		if (reloadTurns > 0) {
			if (chessUnit != null) {
				reloadTurns = 0;
			} else {
				reloadTurns--;
				return super.act();
			}
		}

		// 棋局（2026-12-10 用户需求）：无索敌目标时向右（列增大方向）移动一格，遇墙/占格则原地待机
		if (!chessSkillsSealed() && chessNeedsMoveRight()) {
			return chessMoveRightIfNoTarget();
		}

		// 敌人靠近 2 格：逃跑并保持距离；棋局内站桩输出，不再乱走
		if (chessUnit == null && enemy != null && enemy.isAlive() && Dungeon.level.distance(pos, enemy.pos) <= 2) {
			int oldPos = pos;
			if (flee()) {
				//2026-11-15 修复：原来只调 move() 不调 moveSprite()，怪物逻辑位置变了、
				//贴图仍停在旧格且保持 idle，表现为"移动后贴图没有改变"。
				spend( 1f / speed() );
				return moveSprite( oldPos, pos );
			}
		}

		return super.act();
	}

	// ==================== 棋局特化（2026-12-09 地牢之弈） ====================

	/** 棋局内站桩：不移动（无目标时原地待机等待敌人进入射程）。 */
	@Override
	protected boolean getCloser(int target) {
		if (chessUnit != null && !chessSkillsSealed()) return false;
		return super.getCloser(target);
	}

	@Override
	protected boolean getFurther(int target) {
		if (chessUnit != null) return false;
		return super.getFurther(target);
	}

	/** 棋局星级（1~3）。 */
	private int chessStar() {
		return chessUnit == null ? 1 : Math.max(1, Math.min(3, chessUnit.star));
	}

	/** 棋局每轮导弹数：1★4 / 2★6 / 3★8（每级 +2）。 */
	public int chessRocketCount() {
		return ROCKETS + (chessStar() - 1) * CHESS_ROCKETS_PER_STAR;
	}

	/** 棋局单发导弹伤害：星级基础 2~5 / 3~6 / 4~7，另受 30% 额外攻击力加成（含固定与百分比攻击装备）。 */
	public int chessRocketDamage() {
		int star = chessStar();
		int dmg = Random.NormalIntRange(1 + star, 4 + star);
		ChessKit kit = ChessKit.of(this);
		if (kit != null) {
			ChessKit.Stats s = kit.stats(chessUnit, this, false);
			dmg += s.rollExtraAttackBonus(chessUnit, chessAttackBonus(), chessMaxAttackBonus(), CHESS_ROCKET_BONUS);
		}
		return dmg;
	}

	/** 开始一轮连发：由真实时间特效逐枚调度，避免同一帧全部射出。 */
	private void beginVolley() {
		if (volleyActive) return;
		volleyActive = true;
		int shots = chessUnit != null ? chessRocketCount() : (harderAffix() ? ROCKETS_HARD : ROCKETS);
		if (sprite != null && sprite.parent != null) {
			sprite.parent.add(new DeathCaveRocketVolleyFx(this, shots));
		} else {
			//无场景兜底：直接按顺序结算（正常游戏不会走到这里）
			for (int i = 0; i < shots; i++) {
				if (!fireVolleyShot()) break;
			}
			onVolleyFinished();
		}
	}

	/** 特效按真实时间调用：把单枚发射排进 Actor 线程，伤害与死亡结算仍在引擎线程执行。 */
	public void enqueueVolleyShot() {
		Actor.add(new Actor() {
			@Override
			protected boolean act() {
				Actor.remove(this);
				if (!fireVolleyShot()) {
					onVolleyFinished();
				}
				return true;
			}
		});
	}

	public boolean isVolleyActive() {
		return volleyActive;
	}

	public void onVolleyFinished() {
		if (!volleyActive) return;
		volleyActive = false;
		reloadTurns = chessUnit != null ? 0 : RELOAD_TURNS;
	}

	/** 发射一枚火箭弹：随机选中视野内敌人，独立命中/伤害，附带弹道视觉。返回 false = 无目标，连发提前结束。 */
	public boolean fireVolleyShot() {

		if (!isAlive() || Dungeon.level == null || sprite == null || sprite.parent == null) {
			return false;
		}

		Char target = pickTarget();
		if (target == null) {
			return false;
		}

		//2026-11-15：发射瞬间的枪口火焰（此前只有弹道，没有开火反馈）
		new Flare(6, 18).color(0xFFB040, true).show(sprite, 1.5f);

		//弹道视觉（有飞行过程；伤害按每枚独立结算）
		if (target.sprite != null) {
			sprite.parent.add(new DeathCaveRocketFx(sprite.center(), target.sprite.destinationCenter()));
		}
		Sample.INSTANCE.play(Assets.Sounds.ZAP);

		if (hit(this, target, false)) {
			if (chessUnit != null) {
				// 棋局（2026-12-09）：星级基础伤害 + 30% 额外攻击力加成
				dealChessSkillDamage(target, chessRocketDamage(), new RocketDamage());
			} else {
				int dmg = Random.NormalIntRange(DMG_MIN, DMG_MAX);
				// 困难词条：无视 30% 防御（按目标防御掷点的 30% 补偿）
				if (harderAffix()) {
					dmg += Math.round(target.drRoll() * 0.3f);
				}
				dealChessSkillDamage(target, chessSkillDamage(dmg), new RocketDamage());
			}
			if (target.sprite != null) {
				target.sprite.flash();
			}
		} else if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
		}
		return true;
	}

	/**
	 * 可攻击目标：与自身阵营不同、非中立、存活且未隐形。
	 * 修正 2026-11-15：原实现把“所有 ENEMY”都当目标，机器人会朝自己的怪物友军开火。
	 */
	private boolean isHostileTarget(Char c) {
		if (c == null || c == this || !c.isAlive() || c.invisible > 0) return false;
		//2026-12-09：无敌单位不作为攻击目标
		if (c instanceof Mob && ((Mob) c).chessInvulnerable()) return false;
		//2026-12-10：备战席单位不参战、不作为目标（统一走 isChessBenchUnit 同时校验 ChessEventLevel.active()）
		if (c instanceof Mob && isChessBenchUnit((Mob) c)) return false;
		//2026-12-10 刺客隐匿：1 格以外的隐匿单位不作为目标
		if (c instanceof Mob && ((Mob) c).chessStealthVeiled()
				&& Dungeon.level.distance(pos, c.pos) > 1) return false;
		return chessUnit != null ? isChessOpponent(c) && !chessLockBlocks(c)
				: c.alignment != alignment && c.alignment != Alignment.NEUTRAL;
	}

	/**
	 * 直线弹道校验：射程内，且从指定格到目标的第一个碰撞点就是目标本身。
	 * Ballistica.PROJECTILE 会撞停在任何单位/墙体上，因此隔着自己友军的目标不会被选中，
	 * 火箭也不会“穿透友军”命中后面的敌人。
	 */
	private boolean clearShotTo(Char c) {
		return clearShotFrom(pos, c);
	}

	private boolean clearShotFrom(int fromPos, Char c) {
		if (c == null || Dungeon.level == null) return false;
		if (Dungeon.level.distance(fromPos, c.pos) > RANGE) return false;
		Ballistica b = new Ballistica(fromPos, c.pos, Ballistica.PROJECTILE);
		if (b.collisionPos == null || b.collisionPos.intValue() != c.pos) return false;
		//额外显式检查路径中间格：任何单位（含友军/中立）都不允许被穿过。
		//注意 Ballistica.path 是完整路径（含碰撞点之后的格子），只检查到目标格为止。
		for (int cell : b.path) {
			if (cell == c.pos) break;
			if (cell == fromPos || cell == pos) continue;
			if (Actor.findChar(cell) != null) return false;
		}
		return true;
	}

	/** 视野内、射程内、有直线视线的敌对单位（可重复选中同一目标）。 */
	private Char pickTarget() {
		ArrayList<Char> candidates = new ArrayList<>();
		for (Char c : Actor.chars()) {
			if (!isHostileTarget(c)) continue;
			if (!clearShotTo(c)) continue;
			candidates.add(c);
		}
		return candidates.isEmpty() ? null : Random.element(candidates);
	}

	/** 向远离敌人的相邻空格移动 */
	private boolean flee() {
		int bestCell = -1;
		int bestDist = Dungeon.level.distance(pos, enemy.pos);
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = pos + n;
			if (!Dungeon.level.insideMap(cell)) continue;
			if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) continue;
			if (Actor.findChar(cell) != null) continue;
			int d = Dungeon.level.distance(cell, enemy.pos);
			if (d > bestDist) {
				bestDist = d;
				bestCell = cell;
			}
		}
		if (bestCell != -1) {
			move(bestCell);
			return true;
		}
		return false;
	}

	/**
	 * 棋局：本回合是否应执行「无索敌目标 → 向敌方推进/绕开阻挡」。act() 与验证夹具共用同一判定。
	 * 2026-12-10 修复：必须处于战斗中（dueling）、非商店展示且位于战斗棋盘格内，避免备战/商店期乱走。
	 */
	boolean chessNeedsMoveRight() {
		return chessUnit != null && dueling && !chessShopDisplay
				&& com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell(pos)
				&& !volleyActive && pickTarget() == null;
	}

	/**
	 * 棋局无索敌目标时的回合结算：按阵营前进或绕开阻挡找射界，并消耗移动时间；
	 * 遇墙/占格/出界无法前进则原地待机。返回 true 表示本回合已结算。
	 */
	boolean chessMoveRightIfNoTarget() {
		int oldPos = pos;
		if (moveRight()) {
			spend(1f / speed());
			return sprite != null ? moveSprite(oldPos, pos) : true;
		}
		spend(TICK);
		return true;
	}

	private boolean canStepCombatCell(int cell) {
		if (Dungeon.level == null || !Dungeon.level.insideMap(cell)) return false;
		if (!com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell(cell)) return false;
		if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) return false;
		return Actor.findChar(cell) == null;
	}

	/**
	 * 棋局无索敌目标时的移动（2026-12-10 修复）：
	 * 1) 区分阵营前进方向（红方向右 +1，蓝方向左 -1），不再让蓝方集束火箭倒退撞墙；
	 * 2) 场上有敌方棋子但被挡住或超射程时，优先跨出一步即可拿到直线射界的邻格，否则向最近敌人推进；
	 * 3) 场上无敌人时沿阵营正前方同行走一格，遇墙/占格/边界原地待机。
	 */
	private boolean moveRight() {
		if (Dungeon.level == null) return false;
		int width = Dungeon.level.width();
		boolean blueSide = duelTeam == com.shatteredpixel.shatteredpixeldungeon.ChessUnit.SIDE_BLUE
				|| (duelTeam < 0 && chessUnit != null
						&& chessUnit.side == com.shatteredpixel.shatteredpixeldungeon.ChessUnit.SIDE_BLUE);
		int forward = blueSide ? -1 : 1;

		ArrayList<Char> hostiles = new ArrayList<>();
		Char nearest = null;
		float nearestDist = Float.MAX_VALUE;
		for (Char c : Actor.chars()) {
			if (!isHostileTarget(c)) continue;
			hostiles.add(c);
			float d = Dungeon.level.trueDistance(pos, c.pos);
			if (d < nearestDist) {
				nearestDist = d;
				nearest = c;
			}
		}

		// 有敌人但当前无直线射界：优先找一步就能拿到射界的邻格，其次向最近敌人靠近
		if (nearest != null) {
			int bestShotCell = -1;
			float bestShotScore = Float.MAX_VALUE;
			int bestApproachCell = -1;
			float bestApproachDist = nearestDist;
			for (int n : PathFinder.NEIGHBOURS8) {
				int cell = pos + n;
				if (!canStepCombatCell(cell)) continue;
				// 防跨行：相邻格行差不超过 1、列差不超过 1
				if (Math.abs((cell % width) - (pos % width)) > 1 || Math.abs((cell / width) - (pos / width)) > 1) continue;
				float d = Dungeon.level.trueDistance(cell, nearest.pos);
				boolean getsShot = false;
				for (Char h : hostiles) {
					if (clearShotFrom(cell, h)) {
						getsShot = true;
						break;
					}
				}
				if (getsShot && d < bestShotScore) {
					bestShotScore = d;
					bestShotCell = cell;
				}
				if (d < bestApproachDist) {
					bestApproachDist = d;
					bestApproachCell = cell;
				}
			}
			int chosen = bestShotCell != -1 ? bestShotCell : bestApproachCell;
			if (chosen != -1) {
				move(chosen);
				return true;
			}
		}

		int cell = pos + forward;
		if (cell / width != pos / width) return false; // 跨行保护
		if (!canStepCombatCell(cell)) return false;
		move(cell);
		return true;
	}

	/** 困难词条挑战：词条挑战 + 更难的词条挑战 */
	private static boolean harderAffix() {
		return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && SPDSettings.harderAffixChallenge();
	}

	// ==================== 掉落 ====================

	@Override
	public void rollToDropLoot() {
		//随机 1~5 阶投掷物（含 1 阶；每阶等概率，种类按该阶权重）
		float chance = Statistics.deathCaveRocketBotKills == 0 ? 0.42f : 0.15f;
		if (Random.Float() < chance) {
			int tierIdx = Random.Int(Generator.misTiers.length);
			Dungeon.level.drop(Generator.random(Generator.misTiers[tierIdx]), pos).sprite.drop();
		}
		Statistics.deathCaveRocketBotKills++;
	}

	// ==================== 存档 ====================

	private static final String RELOAD_TURNS_K = "reload_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(RELOAD_TURNS_K, reloadTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		reloadTurns = bundle.getInt(RELOAD_TURNS_K);
		// 连发不随档保存：读档后从头开始，避免特效丢失导致永久卡在连发状态
		volleyActive = false;
		// viewDistance 不随档保存：读档后重算
		viewDistance = 7 + (Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 2 : 0);
	}
}
