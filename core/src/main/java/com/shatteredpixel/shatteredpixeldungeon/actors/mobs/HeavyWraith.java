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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.items.food.WraithShard;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfPsionicBlast;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.UndeadQueenSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.Hell18Sprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 重甲幽魂（Heavy-Armored Wraith）——地狱十八层新怪。
 * 种族：恶魔（Property.DEMONIC）；飞行、免物、免气、免灵爆（没有灵魂）、免流血与中毒。
 * 攻击力 > 40 时头顶显示红色镰刀标识（参考亡灵女王 UndeadQueenSprite.showScytheMark）。
 */
public class HeavyWraith extends Mob {

	public static final int ARMY_CD = 8;
	public static final int INTANGIBLE_CD = 12;

	private int armyCd = 0;
	private int intangibleCd = 0;
	private int intangibleTurns = 0;
	private ArrayList<Integer> summonedIds = new ArrayList<>();
	private ArrayList<Integer> atkBuffTimers = new ArrayList<>();

	{

		spriteClass = Hell18Sprite.Reaper.class;
		HP = HT = 70;
		defenseSkill = 30;
		baseSpeed = 1f;
		EXP = 15;
		maxLvl = 30;
		flying = true;
		properties.add(Property.DEMONIC);

		immunities.add(Bleeding.class);
		immunities.add(Poison.class);
		immunities.add(ScrollOfPsionicBlast.class);
		for (Class<?> gas : Hell18MobHelper.GAS_IMMUNITIES) {
			immunities.add(gas);
		}
	}

	private int bonusAtk() {
		return atkBuffTimers.size();
	}

	@Override
	public int damageRoll() {
		int bonus = bonusAtk();
		return Random.NormalIntRange(15 + bonus, 32 + bonus);
	}

	@Override
	public int attackSkill(Char target) {
		return 40;
	}

	@Override
	public int drRoll() {
		return 0;
	}

	private int countAliveSummons() {
		int alive = 0;
		ArrayList<Integer> nextIds = new ArrayList<>();
		for (int id : summonedIds) {
			Actor a = Actor.findById(id);
			if (a instanceof Wraith && ((Wraith) a).isAlive()) {
				alive++;
				nextIds.add(id);
			} else {
				// 已死亡的召唤物：触发被动 +1 攻击（12 回合）并回复 5 点生命
				atkBuffTimers.add(12);
				HP = Math.min(HT, HP + 5);
			}
		}
		summonedIds = nextIds;
		return alive;
	}

	@Override
	protected boolean act() {
		// 衰减攻击力增益计时器
		for (int i = atkBuffTimers.size() - 1; i >= 0; i--) {
			int t = atkBuffTimers.get(i) - 1;
			if (t <= 0) atkBuffTimers.remove(i);
			else atkBuffTimers.set(i, t);
		}

		// 红镰刀标识（参考亡灵女王）
		if (sprite instanceof UndeadQueenSprite) {
			((UndeadQueenSprite) sprite).showScytheMark(32 + bonusAtk() > 40);
		} else if (32 + bonusAtk() > 40 && sprite != null && sprite.visible) {
			sprite.showStatus(CharSprite.NEGATIVE, "镰");
		}

		int aliveSummons = countAliveSummons();
		if (aliveSummons == 0 && armyCd > 0) {
			armyCd--;
		}
		if (intangibleTurns > 0) intangibleTurns--;
		else if (intangibleCd > 0) intangibleCd--;

		if (state == HUNTING && enemy != null && enemy.isAlive()) {
			if (aliveSummons == 0 && armyCd <= 0) {
				Hell18Sprite.showSpecial(this);
				summonWraithArmy(enemy.pos);
				armyCd = ARMY_CD;
				spend(TICK);
				return true;
			}
			if (intangibleTurns <= 0 && intangibleCd <= 0) {
				intangibleTurns = 3;
				intangibleCd = INTANGIBLE_CD;
				if (sprite != null && sprite.visible) {
					sprite.showStatus(CharSprite.NEUTRAL, "无实体!");
				}
			}
		}
		return super.act();
	}

	private void summonWraithArmy(int targetCell) {
		if (Dungeon.level == null) return;
		for (int off : PathFinder.NEIGHBOURS8) {
			int c = targetCell + off;
			if (!Dungeon.level.insideMap(c) || Dungeon.level.solid[c] || Actor.findChar(c) != null) continue;
			Wraith w = new Wraith();
			w.adjustStats(Dungeon.scalingDepth());
			w.pos = c;
			w.alignment = alignment;
			w.state = HUNTING;
			GameScene.add(w, 0.5f);
			Dungeon.level.occupyCell(w);
			summonedIds.add(w.id());
		}
		if (sprite != null && sprite.visible) {
			sprite.showStatus(CharSprite.WARNING, "幽魂大军!");
		}
	}

	@Override
	protected boolean getCloser(int target) {
		if (intangibleTurns > 0 && Dungeon.level != null) {
			int w = Dungeon.level.width();
			int cx = pos % w, cy = pos / w;
			int tx = target % w, ty = target / w;
			int next = (cy + Integer.compare(ty, cy)) * w + (cx + Integer.compare(tx, cx));
			if (Dungeon.level.insideMap(next) && Actor.findChar(next) == null) {
				move(next);
				return true;
			}
		}
		return super.getCloser(target);
	}

	@Override
	public void damage(int dmg, Object src) {
		if (src instanceof ScrollOfPsionicBlast) {
			Hell18MobHelper.warnNoSoul(name());
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEUTRAL, "免疫(无灵魂)");
			}
			return;
		}
		if (!Hell18MobHelper.isMagical(src)) {
			if (sprite != null && sprite.visible) {
				sprite.showStatus(CharSprite.NEUTRAL, "免疫");
			}
			return;
		}
		super.damage(dmg, src);
	}

	@Override
	public void die(Object cause) {
		for (int id : summonedIds) {
			Actor a = Actor.findById(id);
			if (a instanceof Wraith && ((Wraith) a).isAlive()) {
				((Wraith) a).die(this);
			}
		}
		summonedIds.clear();
		super.die(cause);
		float chance = Hell18MobHelper.heavyWraithKilled ? 0.10f : 0.50f;
		if (Random.Float() < chance) {
			Dungeon.level.drop(new WraithShard(), pos).sprite.drop();
		}
		Hell18MobHelper.heavyWraithKilled = true;
	}

	private static final String ARMY_CD_KEY = "army_cd";
	private static final String INT_CD = "int_cd";
	private static final String INT_TURNS = "int_turns";
	private static final String SUMMON_IDS = "summon_ids";
	private static final String ATK_TIMERS = "atk_timers";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ARMY_CD_KEY, armyCd);
		bundle.put(INT_CD, intangibleCd);
		bundle.put(INT_TURNS, intangibleTurns);
		int[] sIds = new int[summonedIds.size()];
		for (int i = 0; i < summonedIds.size(); i++) sIds[i] = summonedIds.get(i);
		bundle.put(SUMMON_IDS, sIds);
		int[] tIds = new int[atkBuffTimers.size()];
		for (int i = 0; i < atkBuffTimers.size(); i++) tIds[i] = atkBuffTimers.get(i);
		bundle.put(ATK_TIMERS, tIds);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		armyCd = bundle.getInt(ARMY_CD_KEY);
		intangibleCd = bundle.getInt(INT_CD);
		intangibleTurns = bundle.getInt(INT_TURNS);
		summonedIds.clear();
		if (bundle.contains(SUMMON_IDS)) {
			for (int id : bundle.getIntArray(SUMMON_IDS)) summonedIds.add(id);
		}
		atkBuffTimers.clear();
		if (bundle.contains(ATK_TIMERS)) {
			for (int t : bundle.getIntArray(ATK_TIMERS)) atkBuffTimers.add(t);
		}
	}
}
