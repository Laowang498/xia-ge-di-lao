/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;


import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Daze;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicalSleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.GnollExileSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.particles.Emitter;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class GnollExile extends Gnoll {

	@Override
	public void advanceChessOpening(int turns) {
		chargeCooldown = Math.max(0, chargeCooldown - turns);
	}

	//has 2x HP, +50% other stats, and +1 reach vs. a regular gnoll scout
	//in exchange, they do not aggro automatically, and drop extra loot

	{
		spriteClass = GnollExileSprite.class;

		PASSIVE = new Passive();
		WANDERING = new Wandering();
		state = PASSIVE;

		defenseSkill = 6;
		HP = HT = 24;

		lootChance = 0f; //see rollToDropLoot
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 10 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 15 + ( chessUnit != null ? 5 * Math.max( 0, chessUnit.star - 1 ) : 0 );
	}

	@Override
	public int defenseSkill( Char enemy ) {
		return super.defenseSkill( enemy )
				+ ( chessUnit != null ? 3 * Math.max( 0, chessUnit.star - 1 ) : 0 );
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 1);
	}

	@Override
	protected boolean canAttack( Char enemy ) {
		if (Dungeon.level.adjacent( pos, enemy.pos )){
			return true;
		}

		if (Dungeon.level.distance( pos, enemy.pos ) <= 2){
			boolean[] passable = BArray.not(Dungeon.level.solid, null);

			for (Char ch : Actor.chars()) {
				//our own tile is always passable
				passable[ch.pos] = ch == this;
			}

			PathFinder.buildDistanceMap(enemy.pos, passable, 2);

			if (PathFinder.distance[pos] <= 2){
				return true;
			}
		}

		return super.canAttack(enemy);
	}

	@Override
	public void rollToDropLoot() {
		super.rollToDropLoot();

		if (Dungeon.hero.lvl > maxLvl + 2) return;

		//drops 2 or 3 random items
		ArrayList<Item> items = new ArrayList<>();
		items.add(Generator.randomUsingDefaults());
		items.add(Generator.randomUsingDefaults());
		if (Random.Int(2) == 0) items.add(Generator.randomUsingDefaults());

		for (Item item : items){
			int ofs;
			do {
				ofs = PathFinder.NEIGHBOURS9[Random.Int(9)];
			} while (Dungeon.level.solid[pos + ofs] && !Dungeon.level.passable[pos + ofs]);
			Dungeon.level.drop( item, pos + ofs ).sprite.drop( pos );
		}

	}

	@Override
	public void beckon(int cell) {
		if (state != PASSIVE) {
			super.beckon(cell);

		//still attracts if passive, but doesn't remove passive state
		//also limited in how often they can be guided to the hero this way (shares a variable)
		} else if (seenNotifyCooldown <= 0){
			target = cell;
		}
	}

	@Override
	public String description() {
		String desc = super.description();
		if (state == PASSIVE){
			desc += "\n\n" + Messages.get(this, "desc_passive");
		} else {
			desc += "\n\n" + Messages.get(this, "desc_aggro");
		}
		return desc;
	}

	private int seenNotifyCooldown = 0;

	//==================== 绝命精英·突刺（2026-11-15 玩家口径）====================
	// 仅绝命精英（eliteBoosted）使用：
	// ① 标记朝敌人方向的 8 向直线，最多 6 格（遇墙/实心/深渊截断，不因路径上有单位而截断）；
	// ② 下回合沿标记线突刺，对路径上所有玩家阵营单位各结算 10~15 物理伤害；
	// ③ 落点取路径上最远的可站立空格；若无可站格则原地突刺（仍结算路径伤害）；
	// ④ 初始冷却 4 回合，使用后冷却 10 回合；释放前整体旋转面向敌人。
	private static final int CHARGE_RANGE = 6;
	private static final int CHARGE_MIN_DMG = 10;
	private static final int CHARGE_MAX_DMG = 15;
	public static final int CHARGE_INITIAL_CD = 4;
	public static final int CHARGE_CD = 10;

	private int chargeCooldown = CHARGE_INITIAL_CD;
	public int chargeCooldownRemaining() { return chargeCooldown; }

	public static int chessChargeDamage(int base, com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit,
			com.shatteredpixel.shatteredpixeldungeon.ChessKit.Stats gear) {
		float scale = Math.max(0.5f, (unit.attackMin + unit.attackMax) / 16f);
		int bonus = 0;
		if (gear != null) {
			int[] extra = gear.extraAttackRange(unit, 0);
			bonus = Math.round((extra[0] + extra[1]) / 2f);
		}
		return Math.max(1, Math.round(base * scale) + bonus);
	}

	public static String chessChargeDamageRange(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit,
			com.shatteredpixel.shatteredpixeldungeon.ChessKit.Stats gear) {
		return chessChargeDamage(CHARGE_MIN_DMG, unit, gear) + "～" + chessChargeDamage(CHARGE_MAX_DMG, unit, gear);
	}
	private int[] chargePath = new int[0];
	private int chargeOrigin = -1;

	@Override
	protected boolean act() {
		if (chargePath.length > 0 && chessActiveBlocked()) {
			chargePath = new int[0];
			chargeOrigin = -1;
		}
		if ((eliteBoosted || chessUnit != null) && Dungeon.level != null && !chessActiveBlocked()) {
			// 技能判定使用当前视野（本回合不走 super.act，需自行刷新）
			if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
				fieldOfView = new boolean[Dungeon.level.length()];
			}
			Dungeon.level.updateFieldOfView(this, fieldOfView);

			if (chargePath.length > 0) {
				if (pos != chargeOrigin) {
					// 被位移/拉拽：本次突刺取消，按初始冷却重新准备
					chargePath = new int[0];
					chargeOrigin = -1;
					chargeCooldown = CHARGE_INITIAL_CD;
				} else if (!isSkillLocked()) {
					return resolveCharge();
				}
			} else {
				// 冷却只在进入战斗后推进：先判断能否释放，再在回合末递减，
				// 使“初始 4 / 之后 10”分别等于完整等待 4 / 10 个战斗回合。
				boolean inCombat = state != PASSIVE && state != SLEEPING
						&& enemy != null && enemy.isAlive();
				if (chargeCooldown == 0 && canStartCharge() && startCharge()) {
					return true;
				}
				if (chargeCooldown > 0 && inCombat) chargeCooldown--;
			}
		}
		return super.act();
	}

	/** 被控制时暂停技能（标记保留，控制结束后继续结算）。 */
	private boolean isSkillLocked() {
		return paralysed > 0
				|| buff(Paralysis.class) != null
				|| buff(Frost.class) != null
				|| buff(Roots.class) != null
				|| buff(Sleep.class) != null
				|| buff(MagicalSleep.class) != null
				|| buff(Charm.class) != null
				|| buff(Terror.class) != null
				|| buff(Vertigo.class) != null
				|| buff(Daze.class) != null
				|| buff(Dread.class) != null;
	}

	/** 是否满足释放条件：已进入战斗、敌人可见、非贴身（贴身优先普攻）。 */
	private boolean canStartCharge() {
		if (state == PASSIVE || state == SLEEPING || state == FLEEING) return false;
		if (enemy == null || !enemy.isAlive()) return false;
		if (fieldOfView == null || enemy.pos < 0 || enemy.pos >= fieldOfView.length
				|| !fieldOfView[enemy.pos]) return false;
		if (Dungeon.level.adjacent(pos, enemy.pos)) return false;
		return !isSkillLocked();
	}

	/** 标记阶段：生成 6 格直线、红准星预警、整体旋转面向敌人；本回合只标记。 */
	private boolean startCharge() {
		int[] path = buildChargePath();
		if (path.length == 0) return false;

		chargePath = path;
		chargeOrigin = pos;

		for (int c : path) {
			GameScene.targetedCell(c, TICK * 2f);
			Emitter emitter = CellEmitter.get(c);
			if (emitter != null) {
				emitter.burst(Speck.factory(Speck.RED_LIGHT), 4);
			}
		}

		if (sprite != null) {
			sprite.turnTo(pos, enemy.pos);
			if (sprite instanceof GnollExileSprite) {
				((GnollExileSprite) sprite).spin(0.6f);
			}
		}
		if (Dungeon.level.heroFOV[pos]) {
			yell(Messages.get(this, "charge_mark"));
		}
		spend(TICK);
		return true;
	}

	/** 朝敌人方向的 8 向直线，最多 6 格；只被地形截断（单位不会截断）。 */
	private int[] buildChargePath() {
		if (Dungeon.level == null || enemy == null || enemy.pos < 0) return new int[0];
		//棋局：目标可在任意角度，8 向近似会让红准星/突刺线偏离目标；改走真实直线
		if (chessUnit != null) return buildChessChargePath();

		int w = Dungeon.level.width();
		int dx = Integer.compare(enemy.pos % w, pos % w);
		int dy = Integer.compare(enemy.pos / w, pos / w);
		if (dx == 0 && dy == 0) return new int[0];
		int dir = dy * w + dx;

		ArrayList<Integer> path = new ArrayList<>();
		int c = pos;
		for (int i = 0; i < CHARGE_RANGE; i++) {
			int next = c + dir;
			if (!Dungeon.level.insideMap(next)) break;
			// 防跨行：水平/斜向跨越地图左右边界时停止
			if (Math.abs((next % w) - (c % w)) > 1) break;
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]) break;
			if (Dungeon.level.map[next] == Terrain.CHASM) break;
			path.add(next);
			c = next;
		}

		int[] result = new int[path.size()];
		for (int i = 0; i < result.length; i++) result[i] = path.get(i);
		return result;
	}

	/**
	 * 棋局专用突刺路径：从自身格沿目标所在格画真实直线（Bresenham/Ballistica），最多 6 格。
	 * 目标在射程内时路径必然经过目标格，红准星与突刺伤害线不再偏移。
	 */
	private int[] buildChessChargePath() {
		Ballistica line = new Ballistica(pos, enemy.pos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
		ArrayList<Integer> path = new ArrayList<>();
		for (int c : line.path) {
			if (c == pos) continue;
			if (path.size() >= CHARGE_RANGE) break;
			if (!Dungeon.level.insideMap(c)) break;
			if (Dungeon.level.solid[c] || !Dungeon.level.passable[c]) break;
			if (Dungeon.level.map[c] == Terrain.CHASM) break;
			path.add(c);
			if (c == enemy.pos) break;
		}
		int[] result = new int[path.size()];
		for (int i = 0; i < result.length; i++) result[i] = path.get(i);
		return result;
	}

	/** 突刺阶段：路径上所有玩家阵营单位各吃 10~15，移动到最远可站立空格。 */
	private boolean resolveCharge() {
		int[] path = chargePath;
		chargePath = new int[0];
		chargeOrigin = -1;
		chargeCooldown = path.length == 0 ? chessRepeatCooldown(CHARGE_CD) : chessCastCooldown(CHARGE_CD);

		if (path.length == 0) {
			spend(TICK);
			return true;
		}

		int start = pos;

		// 落点：路径上最远的可站立空格
		int end = start;
		for (int i = path.length - 1; i >= 0; i--) {
			int c = path[i];
			if (!Dungeon.level.insideMap(c)) continue;
			if (Dungeon.level.solid[c] || !Dungeon.level.passable[c]) continue;
			if (Dungeon.level.map[c] == Terrain.CHASM) continue;
			if (Actor.findChar(c) != null) continue;
			end = c;
			break;
		}

		// 伤害：穿过单位，不与其重叠；只打玩家阵营（不含同阵营怪物）
		for (int c : path) {
			Char ch = Actor.findChar(c);
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (chessUnit != null) {
				if (!isChessOpponent(ch)) continue;
				// 伤害受攻击力与装备攻击增幅加强
				int base = Random.NormalIntRange(CHARGE_MIN_DMG, CHARGE_MAX_DMG);
				com.shatteredpixel.shatteredpixeldungeon.ChessKit kit =
						com.shatteredpixel.shatteredpixeldungeon.ChessKit.of(this);
				dealChessSkillDamage(ch, chessChargeDamage(base, chessUnit,
						kit == null ? null : kit.stats(chessUnit, this, true)), this);
			} else {
				if (ch.alignment == alignment) continue;
				ch.damageFromPhysicalAttack(Random.NormalIntRange(CHARGE_MIN_DMG, CHARGE_MAX_DMG), this);
			}
			Emitter emitter = CellEmitter.get(c);
			if (emitter != null) {
				emitter.burst(Speck.factory(Speck.RED_LIGHT), 6);
			}
		}

		// 突刺途中被反伤/死亡效果击杀：不再移动，避免对已死亡单位执行位移
		if (!isAlive()) return true;

		if (end != start) {
			int from = pos;
			move(end);
			moveSprite(from, end);
		}
		if (sprite != null && sprite.parent != null) {
			// 突刺姿势：面向路径末端；位移补间继续滑到落点
			sprite.attack(path[path.length - 1]);
		}
		if (Dungeon.level.heroFOV[start] || Dungeon.level.heroFOV[end]) {
			yell(Messages.get(this, "charge"));
		}
		spend(attackDelay());
		return true;
	}

	private static final String CHARGE_CD_KEY = "charge_cooldown";
	private static final String CHARGE_PATH_KEY = "charge_path";
	private static final String CHARGE_ORIGIN_KEY = "charge_origin";

	//gnoll exiles wander around while passive
	private class Passive extends Mob.Wandering {

		@Override
		public boolean act( boolean enemyInFOV, boolean justAlerted ) {

			for (Buff b : buffs()){
				if (b.type == Buff.buffType.NEGATIVE){
					//swap to aggro if we've been debuffed
					state = WANDERING;
					return true;
				}
			}

			if (fieldOfView[Dungeon.hero.pos] && Dungeon.level.heroFOV[pos]){
				if (seenNotifyCooldown <= 0){
					GLog.p(Messages.get(GnollExile.class, "seen_passive"));
				}
				seenNotifyCooldown = 30;
			} else {
				seenNotifyCooldown--;
			}

			if (enemyInFOV && justAlerted) {

				if (Dungeon.level.heroFOV[pos]) {
					GLog.w(Messages.get(GnollExile.class, "seen_aggro"));
				}
				return noticeEnemy();

			} else {

				return continueWandering();

			}
		}
	}

	public static final String SEEN_NOTIF_CD = "seen_notif_cd";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(SEEN_NOTIF_CD, seenNotifyCooldown);
		bundle.put(CHARGE_CD_KEY, chargeCooldown);
		bundle.put(CHARGE_PATH_KEY, chargePath);
		bundle.put(CHARGE_ORIGIN_KEY, chargeOrigin);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		seenNotifyCooldown = bundle.getInt(SEEN_NOTIF_CD);
		chargeCooldown = bundle.contains(CHARGE_CD_KEY)
				? bundle.getInt(CHARGE_CD_KEY) : CHARGE_INITIAL_CD;
		chargePath = bundle.contains(CHARGE_PATH_KEY)
				? bundle.getIntArray(CHARGE_PATH_KEY) : new int[0];
		chargeOrigin = bundle.contains(CHARGE_ORIGIN_KEY)
				? bundle.getInt(CHARGE_ORIGIN_KEY) : -1;
		if (chargePath == null) chargePath = new int[0];
		if (chargeCooldown < 0) chargeCooldown = 0;
		// 标记路径存在但没有有效起点：视为已被位移，直接取消，避免读档后从错误位置突刺
		if (chargePath.length > 0 && chargeOrigin < 0) {
			chargePath = new int[0];
		}
	}

	//standard wandering but with a warning that the exile is aggroed
	private class Wandering extends Mob.Wandering {
		@Override
		protected boolean noticeEnemy() {
			GLog.w(Messages.get(GnollExile.class, "seen_aggro"));
			return super.noticeEnemy();
		}
	}

}
