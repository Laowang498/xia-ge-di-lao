/*
 * 虾哥地牢 —— 机关师·机甲驾驶员公共逻辑（2026-11-23）。
 *
 *  - 选择机甲驾驶员时召唤 3 个随机机器人（死亡洞窟）。
 *  - 提供三个 T3 天赋等级查询 + 维修套件持续治疗 Buff。
 *  - 残骸复活：3 个维修套件（投出的那个 + 背包 2 个）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.engineer.RepairKit;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class MechPilotFuncs {

	public static final int PET_COUNT = 3;

	public static int armorLevel() {
		Hero hero = Dungeon.hero;
		return hero == null ? 0 : hero.pointsInTalent(Talent.EN_MECH_ARMOR);
	}

	public static int evolveLevel() {
		Hero hero = Dungeon.hero;
		return hero == null ? 0 : hero.pointsInTalent(Talent.EN_MECH_EVOLVE);
	}

	public static int repairLevel() {
		Hero hero = Dungeon.hero;
		return hero == null ? 0 : hero.pointsInTalent(Talent.EN_MECH_REPAIR);
	}

	/** 子职业选择入口（TengusMask.choose 调用）。 */
	public static void onSubclassChosen(Hero hero) {
		if (hero != null && hero.subClass == HeroSubClass.ENGINEER_MECHANIC) {
			summonPets(hero);
		}
	}

	/**
	 * 随机召唤 3 个死亡洞窟机器人（2026-11-27 调整：必含蕴魔机器人）。
	 * 固定 1 台蕴魔（TYPE_MAGIC），其余 2 台从普通机器人随机。
	 * 2026-11-27 用户口径：不召唤稀有机器人（反魔巨石 4 / DZ-101 5 / 巨石破碎者 6），
	 * 随机池仅含基础矿洞(0) / 巨手(1) / 蹦蹦(3)。
	 */
	public static void summonPets(Hero hero) {
		if (hero == null || Dungeon.level == null) return;

		ArrayList<Integer> pool = new ArrayList<>();
		pool.add(MechPet.TYPE_BASIC);
		pool.add(MechPet.TYPE_GIANT);
		pool.add(MechPet.TYPE_ROCKET);
		Random.shuffle(pool);

		//召唤队列：蕴魔在首位（其余随机 2 台）
		ArrayList<Integer> queue = new ArrayList<>();
		queue.add(MechPet.TYPE_MAGIC);
		for (int i = 0; i < Math.min(PET_COUNT - 1, pool.size()); i++) {
			queue.add(pool.get(i));
		}

		int spawned = 0;
		for (int i = 0; i < queue.size() && spawned < PET_COUNT; i++) {
			int cell = freeCellNear(hero.pos);
			if (cell < 0) break;
			spawnPet(queue.get(i), cell, 0);
			spawned++;
		}

		if (spawned > 0) {
			GLog.p("机械军团：召唤了 " + spawned + " 个机器人");
		} else {
			GLog.w("周围没有空间召唤机器人");
		}
	}

	public static MechPet spawnPet(int type, int cell, int evolveLevel) {
		MechPet pet = new MechPet();
		pet.initEvolution(evolveLevel);
		pet.initType(type);
		pet.pos = cell;
		GameScene.add(pet);
		Dungeon.level.occupyCell(pet);
		return pet;
	}

	private static int freeCellNear(int center) {
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = center + n;
			if (cell < 0 || cell >= Dungeon.level.length()) continue;
			if (Dungeon.level.passable[cell] && !Dungeon.level.solid[cell]
					&& !Dungeon.level.pit[cell]
					&& !occupied(cell)) {
				return cell;
			}
		}
		return -1;
	}

	/** 无 GameScene 时新召唤的单位只进 level.mobs、不进 Actor，故两处都要查。 */
	private static boolean occupied(int cell) {
		if (com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar(cell) != null) {
			return true;
		}
		for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs) {
			if (m.pos == cell) return true;
		}
		return false;
	}

	/** 用 3 个维修套件复活残骸（投出的那个已不在背包，额外再要 2 个）。 */
	public static boolean reviveFromWreck(Hero hero, MechWreck wreck) {
		if (hero == null || wreck == null || !wreck.isAlive()) return false;
		if (evolveLevel() < 2) {
			GLog.w("需要「超级进化」+2 才能修复残骸");
			return false;
		}

		int have = 0;
		for (Item it : hero.belongings.backpack.items) {
			if (it instanceof RepairKit) have++;
		}
		if (have < 2) {
			GLog.w("维修套件不足（共需 3 个）");
			return false;
		}

		int removed = 0;
		for (Item it : new ArrayList<>(hero.belongings.backpack.items)) {
			if (it instanceof RepairKit && removed < 2) {
				it.detach(hero.belongings.backpack);
				removed++;
			}
		}

		int type = wreck.type();
		int evolve = wreck.evolveLevel();
		int cell = wreck.pos;
		wreck.destroy();
		spawnPet(type, cell, evolve);
		GLog.p("残骸修复完成，机器人重新启动");
		return true;
	}

	/** 维修套件持续治疗：5 回合，每回合恢复 total/5 点。 */
	public static class MechRepair extends FlavourBuff {

		private int perTurn = 3;

		{
			type = buffType.POSITIVE;
		}

		public void setTotal(int total) {
			perTurn = Math.max(1, Math.round(total / 5f));
		}

		@Override
		public int icon() {
			return BuffIndicator.HEALING;
		}

		@Override
		public boolean act() {
			if (target != null && target.isAlive() && target.HP < target.HT) {
				target.HP = Math.min(target.HT, target.HP + perTurn);
			}
			return super.act();
		}

		private static final String PER_TURN = "per_turn";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(PER_TURN, perTurn);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			perTurn = bundle.getInt(PER_TURN);
		}
	}
}
