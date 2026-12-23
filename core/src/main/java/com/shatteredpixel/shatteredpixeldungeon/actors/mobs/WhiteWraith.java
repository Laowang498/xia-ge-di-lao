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
import com.shatteredpixel.shatteredpixeldungeon.sprites.WhiteWraithSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 白幽魂：唤魔法师的召唤物（实为恼鬼）。
 * 血量 15 / 攻击 7~12 / 闪避 15 / 命中 22 / 移速 2 / 侦测 5；
 * 飞行、无视墙体移动与视线；攻击后逃跑 4 回合，脱战后再次进攻。
 */
public class WhiteWraith extends Wraith {

	{
		spriteClass = WhiteWraithSprite.class;

		HP = HT = 15;
		defenseSkill = 15;
		baseSpeed = 2f;

		HUNTING = new WhiteHunting();
	}

	@Override
	public int attackSkill(Char target){
		return 22;
	}

	@Override
	public int damageRoll(){
		return Random.NormalIntRange(7, 12);
	}

	//2026-11-13 修复：旧实现 fleeUntil = Actor.now() + 4f 且随存档序列化，
	//而 Actor.clear() 在换层/读档时把 now 归零 → 读档后 now() < fleeUntil 永远成立，
	//白幽魂永久逃跑不再攻击。改为相对回合计数（按每次行动实际消耗的回合数递减）。
	private float fleeRemaining = 0f;
	private int summonerId = -1;

	/** 记录召唤者：死亡时通知唤魔法师（困难词条挑战下触发无实体）。 */
	public void setSummoner(SpellcallerNecromancer caster){
		summonerId = caster.id();
	}

	@Override
	public void die(Object cause){
		if (summonerId != -1){
			Actor a = Actor.findById(summonerId);
			if (a instanceof SpellcallerNecromancer){
				((SpellcallerNecromancer) a).onSummonDied();
			}
		}
		super.die(cause);
	}

	@Override
	protected Char chooseEnemy(){
		if (chessUnit == null && canSenseHero()){
			state = HUNTING;
			return Dungeon.hero;
		}
		return super.chooseEnemy();
	}

	private boolean canSenseHero(){
		return Dungeon.level != null && Dungeon.hero != null
				&& Dungeon.hero.isAlive() && Dungeon.hero.invisible <= 0
				&& Dungeon.level.distance(pos, Dungeon.hero.pos) <= 5;
	}

	private boolean canStepTo(int cell, int target) {
		return Dungeon.level.insideMap(cell) && cell != target && Actor.findChar(cell) == null
				&& (chessUnit == null
				|| com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isCombatCell(cell));
	}

	private int stepToward(int target){
		int best = -1, bestD = Integer.MAX_VALUE;
		ArrayList<Integer> ties = new ArrayList<>();
		for (int off : PathFinder.NEIGHBOURS8){
			int cell = pos + off;
			if (!canStepTo(cell, target)) continue;
			int d = Dungeon.level.distance(cell, target);
			if (d < bestD){
				bestD = d;
				best = cell;
				ties.clear();
				ties.add(cell);
			} else if (d == bestD){
				ties.add(cell);
			}
		}
		return ties.isEmpty() ? best : ties.get(Random.Int(ties.size()));
	}

	private int stepAway(int target){
		int best = -1, bestD = Integer.MIN_VALUE;
		ArrayList<Integer> ties = new ArrayList<>();
		for (int off : PathFinder.NEIGHBOURS8){
			int cell = pos + off;
			if (!canStepTo(cell, target)) continue;
			int d = Dungeon.level.distance(cell, target);
			if (d > bestD){
				bestD = d;
				best = cell;
				ties.clear();
				ties.add(cell);
			} else if (d == bestD){
				ties.add(cell);
			}
		}
		return ties.isEmpty() ? best : ties.get(Random.Int(ties.size()));
	}

	private class WhiteHunting implements AiState {
		@Override
		public boolean act(boolean enemyInFOV, boolean justAlerted){
			if (chessUnit == null ? !canSenseHero() : !isChessOpponent(enemy)){
				state = WANDERING;
				target = -1;
				spend(TICK);
				return true;
			}

			if (chessUnit == null) enemy = Dungeon.hero;
			enemySeen = true;

			//攻击后逃跑 4 回合；无视墙体
			if (fleeRemaining > 0f){
				int step = stepAway(enemy.pos);
				if (step != -1){
					int oldPos = pos;
					move(step);
					float spent = 1 / speed();
					spend(spent);
					fleeRemaining = Math.max( 0f, fleeRemaining - spent );
					return moveSprite(oldPos, pos);
				}
				fleeRemaining = 0f;
				spend(TICK);
				return true;
			}

			if (!isCharmedBy(enemy) && Dungeon.level.adjacent(pos, enemy.pos)){
				fleeRemaining = 4f;
				target = enemy.pos;
				return doAttack(enemy);
			}

			int step = stepToward(enemy.pos);
			if (step != -1){
				int oldPos = pos;
				move(step);
				spend(1 / speed());
				return moveSprite(oldPos, pos);
			}
			spend(TICK);
			return true;
		}
	}

	private static final String FLEE_REMAINING = "flee_remaining";
	private static final String SUMMONER_ID = "summoner_id";

	@Override
	public void storeInBundle(Bundle bundle){
		super.storeInBundle(bundle);
		bundle.put(FLEE_REMAINING, fleeRemaining);
		bundle.put(SUMMONER_ID, summonerId);
	}

	@Override
	public void restoreFromBundle(Bundle bundle){
		super.restoreFromBundle(bundle);
		//旧存档的 flee_until（Actor.now 绝对时间）在新存档语义下无效，直接忽略
		fleeRemaining = bundle.contains(FLEE_REMAINING) ? bundle.getFloat(FLEE_REMAINING) : 0f;
		summonerId = bundle.getInt(SUMMONER_ID);
		//Wraith.restoreFromBundle 会按 level 重算闪避，这里恢复白幽魂的固定数值
		defenseSkill = 15;
		baseSpeed = 2f;
	}
}
