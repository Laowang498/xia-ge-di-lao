/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨手机器人（DeathCaveGiantBot）：死亡洞窟替换矿洞蜘蛛的突袭型机器人。
 *
 * 属性（用户 2026-11-14 口径）：生命45 / 攻击5~13 / 命中30 / 闪避16 / 物理伤害减免30% / 经验8。
 * 技能（冷却8，初始2）：
 *  - 标记前方 6 格；下回合沿路径突击，命中第一个敌人则吸附其身上；
 *  - 被擒抱单位：无法近战/投掷/普通攻击（GiantHandGrab + Char.attack / MissileWeapon.cast 拦截），
 *    并持续处于 Vertigo（移动混乱）；巨手自身每回合可继续攻击；
 *  - 最多持续 5 回合；困难词条挑战下命中玩家时卸下护甲，持续回合 -1（4 回合）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GiantHandGrab;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveGiantBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class DeathCaveGiantBot extends DeathCaveRobot
		implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	@Override
	public void advanceChessOpening(int turns) {
		cooldown = Math.max(0, cooldown - turns);
	}

	/** 突袭距离 */
	private static final int DASH_LEN = 6;
	/** 技能冷却 */
	private static final int SKILL_CD = 8;
	private static final int SKILL_INITIAL_CD = 2;
	/** 擒抱持续回合 */
	private static final int GRAB_TURNS = 5;
	private static final int GRAB_TURNS_HARD = 4;

	/** 技能冷却 */
	private int cooldown = SKILL_INITIAL_CD;
	/** 已标记的突击方向（0 = 未标记） */
	private int dashDir = 0;
	/** 已标记的突击终点 */
	private int dashCell = -1;
	/** 是否处于突击结算 */
	private boolean dashing = false;
	/** 被擒抱单位 id（-1 = 无） */
	private int grabTargetId = -1;
	/** 擒抱剩余回合 */
	private int grabTurns = 0;

	{
		spriteClass = DeathCaveGiantBotSprite.class;

		HP = HT = 45;
		defenseSkill = 16;

		EXP = 8;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(5, 13);
	}

	@Override
	public int attackSkill(Char target) {
		return 30;
	}

	@Override
	public int drRoll() {
		return super.drRoll();
	}

	public static int chessDashCooldown(int star) {
		return star >= 3 ? 7 : star == 2 ? 8 : 9;
	}

	private int skillCooldownForChess() {
		if (chessUnit == null) return SKILL_CD;
		return chessDashCooldown(chessUnit.star);
	}

	private int grabTurnsForChess() {
		if (chessUnit == null) return harderAffix() ? GRAB_TURNS_HARD : GRAB_TURNS;
		return chessUnit.star >= 3 ? 5 : chessUnit.star == 2 ? 4 : 3;
	}

	@Override
	public void damage(int dmg, Object src) {
		// 物理伤害减免：主线 30%；棋局按星级 20% / 30% / 40%（魔法不受影响）
		boolean magic = src != null && AntiMagic.RESISTS.contains(src.getClass());
		if (!magic && dmg > 0) {
			float mult = chessUnit == null ? 0.7f
					: (chessUnit.star >= 3 ? 0.60f : chessUnit.star == 2 ? 0.70f : 0.80f);
			dmg = Math.max(1, Math.round(dmg * mult));
		}
		super.damage(dmg, src);
	}

	// ==================== 回合逻辑 ====================

	@Override
	protected boolean act() {

		// 擒抱中：每回合刷新控制、攻击被控目标
		if (grabTargetId != -1) {
			return resolveGrab();
		}

		// 突击结算
		if (dashing) {
			// 沉默（2026-12-01）：预警中的突进立即作废（冷却值保留），已经擒抱的控制状态照常推进
			if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
				dashing = false;
				dashCell = -1;
				spend(TICK);
				return true;
			}
			return resolveDash();
		}

		// 沉默（2026-12-01）：突进是主动技能，冷却停表
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (cooldown > 0 && !silenced) {
			cooldown--;
		}

		// 技能发动：标记前方 6 格
		if (cooldown <= 0 && !silenced && enemy != null && enemy.isAlive() && enemySeen) {
			if (tryMark()) {
				return true;
			}
		}

		return super.act();
	}

	@Override
	public void interruptChargingSkill() {
		// 沉默瞬间：作废已标记的突进（冷却值保留）
		dashing = false;
		dashCell = -1;
	}

	/** 标记朝目标主轴方向的 6 格路径 */
	private boolean tryMark() {

		int dir = mainAxisDir(enemy.pos);
		if (dir == 0) return false;

		int cell = pos;
		int marked = -1;
		for (int i = 0; i < DASH_LEN; i++) {
			int next = cell + dir;
			if (!Dungeon.level.insideMap(next)) break;
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]) break;
			cell = next;
			marked = cell;
		}
		if (marked == -1) return false;

		dashDir = dir;
		dashCell = marked;
		dashing = true;
		cooldown = chessRepeatCooldown(skillCooldownForChess());

		if (sprite != null) {
			sprite.showStatus(CharSprite.WARNING, "!");
		}
		// 路径预警粒子
		int c = pos;
		while (c != marked) {
			c += dir;
			com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter.get(c)
					.burst(com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle.FACTORY, 2);
		}

		spend(attackDelay());
		return true;
	}

	/** 沿标记路径突击；命中第一个敌人则开始擒抱 */
	private boolean resolveDash() {

		dashing = false;
		int dir = dashDir;
		int target = dashCell;
		dashDir = 0;
		dashCell = -1;

		if (dir == 0 || target < 0) {
			spend(TICK);
			return true;
		}

		com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
		int from = pos;
		int to = pos;
		Char hit = null;

		while (to != target) {
			int next = to + dir;
			if (!Dungeon.level.insideMap(next) || Dungeon.level.solid[next]) break;
			if (chessUnit != null && !com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell(next)) break;
			Char ch = Actor.findChar(next);
			if (chessUnit != null && ch != null && !isChessOpponent(ch)) break;
			//只命中敌对阵营（英雄/友军）；同阵营机器人与中立单位不受伤。
			//注意：英雄阵营是 ALLY，不能写成 alignment == ENEMY（那样会抓住自己的机器人同伴）。
			if (ch != null && ch != this && ch.isAlive()
					&& ch.alignment != alignment && ch.alignment != Alignment.NEUTRAL) {
				hit = ch;
				break;
			}
			to = next;
		}

		// 位移（跳劈表现）
		if (Dungeon.level.map[pos] == Terrain.OPEN_DOOR) {
			Door.leave(pos);
		}
		if (sprite != null) {
			sprite.jump(from, to, 0, 0.2f, null);
		}
		pos = to;
		Dungeon.level.occupyCell(this);
		Dungeon.observe();

		if (hit != null) {
			startGrab(hit);
		}

		spend(attackDelay());
		return true;
	}

	/** 开始擒抱目标 */
	private void startGrab(Char target) {

		if (target instanceof Mob && com.shatteredpixel.shatteredpixeldungeon.ChessKit.blocksChessControl((Mob) target)) return;
		grabTargetId = target.id();
		grabTurns = grabTurnsForChess();

		String armorClass = null;
		if (harderAffix() && target instanceof Hero) {
			armorClass = disarmArmor((Hero) target);
		}

		GiantHandGrab grab = Buff.prolong(target, GiantHandGrab.class, 2f);
		grab.set(id(), armorClass);
		Buff.prolong(target, Vertigo.class, 1f);

		if (sprite != null) {
			sprite.attack(target.pos);
		}
		if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.WARNING, "被抓住");
		}
		if (target == Dungeon.hero) {
			GLog.n("巨手机器人抓住了你！");
		}

		// 首回合不额外攻击（抓取动作本身已消耗本回合）
		spend(attackDelay());
	}

	/** 擒抱结算：刷新控制、每回合攻击目标，持续到时释放 */
	private boolean resolveGrab() {

		Actor a = Actor.findById(grabTargetId);
		Char target = a instanceof Char ? (Char) a : null;

		if (target == null || !target.isAlive()
				|| (chessUnit != null && !isChessOpponent(target))
				        || (target instanceof Mob && com.shatteredpixel.shatteredpixeldungeon.ChessKit.blocksChessControl((Mob) target))
				|| Dungeon.level.distance(pos, target.pos) > 1) {
			releaseGrab();
			spend(TICK);
			return true;
		}

		// 刷新控制（2 回合，由巨手每回合续，避免同一 tick 内提前 detach）
		GiantHandGrab grab = Buff.prolong(target, GiantHandGrab.class, 2f);
		if (grab.grabberId() == -1) {
			grab.set(id(), null);
		}
		Buff.prolong(target, Vertigo.class, 1f);

		// 巨手自身继续攻击
		if (sprite != null) {
			sprite.attack(target.pos);
		}
		if (hit(this, target, false)) {
			dealChessSkillDamage(target, chessSkillDamage(damageRoll()), this);
			if (target.sprite != null) {
				target.sprite.flash();
			}
			if (!target.isAlive() && target == Dungeon.hero) {
				Dungeon.fail(this);
				GLog.n("巨手机器人将你砸成了肉泥……");
			}
		} else if (target.sprite != null) {
			target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
		}

		if (!target.isAlive()) {
			releaseGrab();
			spend(attackDelay());
			return true;
		}

		grabTurns--;
		if (grabTurns <= 0) {
			releaseGrab();
		}

		spend(attackDelay());
		return true;
	}

	/** 释放擒抱（护甲由 buff.detach 归还） */
	private void releaseGrab() {
		if (grabTargetId != -1) {
			Actor a = Actor.findById(grabTargetId);
			if (a instanceof Char) {
				Char target = (Char) a;
				GiantHandGrab grab = target.buff(GiantHandGrab.class);
				if (grab != null) {
					grab.detach();
				}
			}
		}
		grabTargetId = -1;
		grabTurns = 0;
		cooldown = chessRepeatCooldown(skillCooldownForChess());
	}

	/** 困难词条：卸下玩家护甲并记录类名（返回 null 表示未卸下） */
	private String disarmArmor(Hero hero) {
		Armor armor = hero.belongings.armor;
		if (armor == null) return null;

		String cls = armor.getClass().getName();
		hero.belongings.armor = null;
		if (!armor.collect(hero.belongings.backpack)) {
			Dungeon.level.drop(armor, hero.pos).sprite.drop();
		}
		GLog.w("巨手机器人卸下了你的护甲！");
		return cls;
	}

	@Override
	public void die(Object cause) {
		releaseGrab();
		super.die(cause);
	}

	/** 朝目标的正交主轴方向 */
	private int mainAxisDir(int targetPos) {
		Point a = Dungeon.level.cellToPoint(pos);
		Point b = Dungeon.level.cellToPoint(targetPos);
		int w = Dungeon.level.width();
		int dx = b.x - a.x;
		int dy = b.y - a.y;
		if (Math.abs(dx) >= Math.abs(dy)) {
			if (dx > 0) return +1;
			if (dx < 0) return -1;
		} else {
			if (dy > 0) return +w;
			if (dy < 0) return -w;
		}
		return 0;
	}

	private static boolean harderAffix() {
		return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && SPDSettings.harderAffixChallenge();
	}

	// ==================== 存档 ====================

	private static final String CD = "skill_cd";
	private static final String DASH_DIR = "dash_dir";
	private static final String DASH_CELL = "dash_cell";
	private static final String DASHING = "dashing";
	private static final String GRAB_ID = "grab_id";
	private static final String GRAB_TURNS_K = "grab_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(CD, cooldown);
		bundle.put(DASH_DIR, dashDir);
		bundle.put(DASH_CELL, dashCell);
		bundle.put(DASHING, dashing);
		bundle.put(GRAB_ID, grabTargetId);
		bundle.put(GRAB_TURNS_K, grabTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		cooldown = bundle.getInt(CD);
		dashDir = bundle.getInt(DASH_DIR);
		dashCell = bundle.getInt(DASH_CELL);
		dashing = bundle.getBoolean(DASHING);
		grabTargetId = bundle.getInt(GRAB_ID);
		grabTurns = bundle.getInt(GRAB_TURNS_K);
	}
}
