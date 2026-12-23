/*
 * 虾哥地牢 —— 机关师天赋效果（T1 浆果采集/挖掘打击/更深的挖掘、T2 干劲十足、T3 协同攻击）
 *
 * 2026-11-23 M5 F5：新天赋树替换旧塔防 17 项后，这里承接草坪挖掘相关效果。
 * 沙袋 / 泡茶 / 能工巧匠分别在 SandbagBuild / Waterskin / EngineerCraft 内读取天赋等级。
 * 协同攻击：Tower/TowerSoldier 命中施加标记，Hero.attackProc 消耗标记。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Berry;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlast;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.PetrifiedSeed;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.StoneGolemDoll;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ThrowingStone;
import com.shatteredpixel.shatteredpixeldungeon.plants.BlandfruitBush;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public final class EngineerTalentFuncs {

	private EngineerTalentFuncs() {}

	/** 草坪挖掘完成回调（土堆/坟墓不触发）。 */
	public static void onDig(Hero hero, int cell) {
		if (hero == null || hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) {
			return;
		}

		int berry = hero.pointsInTalent(Talent.EN_BERRY_FORAGE);
		if (berry > 0) {
			ForageTracker tracker = Buff.affect(hero, ForageTracker.class);
			tracker.syncDepth();

			float seedChance = berry >= 2 ? 0.05f : 0.02f;
			if (Random.Float() < seedChance) {
				drop(randomSeed(), cell);
			}

			int berryCap = berry >= 2 ? 6 : 4;
			float berryChance = berry >= 2 ? 0.15f : 0.08f;
			if (tracker.berries < berryCap && Random.Float() < berryChance) {
				tracker.berries++;
				drop(new Berry(), cell);
			}
		}

		int deep = hero.pointsInTalent(Talent.EN_DEEP_DIG);
		if (deep > 0) {
			ForageTracker tracker = Buff.affect(hero, ForageTracker.class);

			if (Random.Float() < 0.03f) {
				drop(Random.oneOf(
						new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfAugmentation(),
						new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfBlink(),
						new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfClairvoyance(),
						new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfShock(),
						new com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfDeepSleep()), cell);
			}
			if (Random.Float() < 0.15f) drop(new ThrowingStone(), cell);
			if (!tracker.petrifiedSeed && Random.Float() < 0.003f) {
				tracker.petrifiedSeed = true;
				drop(new PetrifiedSeed(), cell);
			}

			if (deep >= 2) {
				if (Random.Float() < 0.01f) dropChest(cell);
				if (!tracker.golemDoll && Random.Float() < 0.005f) {
					tracker.golemDoll = true;
					drop(new StoneGolemDoll(), cell);
				}
				if (Random.Float() < 0.10f) drop(new StoneOfBlast(), cell);
			}
		}

		onAnyDig(hero);
	}

	/** 任意成功挖掘（草坪/土堆/坟墓/雕像）后结算「挖掘打击」。 */
	public static void onAnyDig(Hero hero) {
		if (hero == null || hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) {
			return;
		}
		int smite = hero.pointsInTalent(Talent.EN_DIG_SMITE);
		if (smite > 0) {
			DigStrikeTracker buff = Buff.affect(hero, DigStrikeTracker.class);
			if (smite >= 2) {
				buff.charges = 2;
				buff.min = 2;
				buff.max = 2;
			} else {
				buff.charges = 1;
				buff.min = 1;
				buff.max = 2;
			}
		}
	}

	/** 近战命中时追加「挖掘打击」伤害；无 buff 返回 0。 */
	public static int onMeleeDamage(Hero hero) {
		if (hero == null) return 0;
		DigStrikeTracker buff = hero.buff(DigStrikeTracker.class);
		if (buff == null || buff.charges <= 0) return 0;
		int bonus = Random.IntRange(buff.min, buff.max);
		buff.charges--;
		if (buff.charges <= 0) buff.detach();
		return bonus;
	}

	private static void drop(Item item, int cell) {
		Heap heap = Dungeon.level.drop(item, cell);
		if (heap.sprite != null) heap.sprite.drop(cell);
	}

	private static void dropChest(int cell) {
		Heap heap = Dungeon.level.drop(Generator.random(), cell);
		heap.type = Heap.Type.CHEST;
		if (heap.sprite != null) heap.sprite.drop(cell);
	}

	/** 随机正面种子（与 PokemonLootAdapter.randomSeed 同口径）。 */
	private static Plant.Seed randomSeed() {
		switch (Random.Int(6)) {
			case 0: return new Sungrass.Seed();
			case 1: return new BlandfruitBush.Seed();
			case 2: return new Earthroot.Seed();
			case 3: return new Mageroyal.Seed();
			case 4: return new Swiftthistle.Seed();
			default: return new Stormvine.Seed();
		}
	}

	/** 每层浆果上限 + 一次性奖励标记。 */
	public static class ForageTracker extends Buff {

		int depth = -1;
		int berries = 0;
		boolean petrifiedSeed = false;
		boolean golemDoll = false;

		private static final String DEPTH = "eng_forage_depth";
		private static final String BERRIES = "eng_forage_berries";
		private static final String PETRIFIED = "eng_forage_petrified";
		private static final String GOLEM = "eng_forage_golem";

		{
			revivePersists = true;
		}

		@Override
		public boolean act() {
			spend(TICK);
			return true;
		}

		void syncDepth() {
			if (depth != Dungeon.depth) {
				depth = Dungeon.depth;
				berries = 0;
			}
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(DEPTH, depth);
			bundle.put(BERRIES, berries);
			bundle.put(PETRIFIED, petrifiedSeed);
			bundle.put(GOLEM, golemDoll);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			depth = bundle.getInt(DEPTH);
			berries = bundle.getInt(BERRIES);
			petrifiedSeed = bundle.getBoolean(PETRIFIED);
			golemDoll = bundle.getBoolean(GOLEM);
		}
	}

	/** 挖掘打击：下一次（+1）或下两次（+2）近战命中加伤。 */
	public static class DigStrikeTracker extends FlavourBuff {

		int charges = 0;
		int min = 1;
		int max = 2;

		private static final String CHARGES = "eng_dig_strike_charges";
		private static final String MIN = "eng_dig_strike_min";
		private static final String MAX = "eng_dig_strike_max";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(CHARGES, charges);
			bundle.put(MIN, min);
			bundle.put(MAX, max);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			charges = bundle.getInt(CHARGES);
			min = bundle.getInt(MIN);
			max = bundle.getInt(MAX);
		}
	}

	// ==================== T2：干劲十足 ====================

	/** 进食耗时：+1/+2 固定 1 回合。 */
	public static float eatTime( Hero hero, float base ) {
		return vigorLevel( hero ) > 0 ? 1f : base;
	}

	/** 进食完成后挂免回合窗口：+1 15 回合 / +2 40 回合。 */
	public static void onFoodEaten( Hero hero ) {
		int level = vigorLevel( hero );
		if (level > 0) {
			Buff.affect( hero, VigorBuff.class, level >= 2 ? 40f : 15f );
		}
	}

	/** 挖掘/建造耗时：窗口内第一次动作免回合并消耗窗口。 */
	public static float actionTime( Hero hero, float base ) {
		VigorBuff buff = hero.buff( VigorBuff.class );
		if (buff != null) {
			buff.detach();
			return 0f;
		}
		return base;
	}

	private static int vigorLevel( Hero hero ) {
		return hero == null || hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER
				? 0
				: hero.pointsInTalent( Talent.EN_VIGOR );
	}

	/** 干劲十足的免回合窗口（仅作计时标记）。 */
	public static class VigorBuff extends FlavourBuff {}

	// ==================== T3：协同攻击 ====================

	/** 召唤物/建筑命中敌人后施加 2 回合协同标记；无天赋/非敌方直接跳过。 */
	public static void markTarget(Char target) {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) {
			return;
		}
		if (hero.pointsInTalent(Talent.EN_SYNERGY) <= 0) return;
		if (target == null || !target.isAlive() || target.alignment != Char.Alignment.ENEMY) return;
		Buff.affect(target, SynergyMark.class, 2f);
	}

	/**
	 * 英雄近战/投掷命中带标记的敌人：消耗标记，按目标最大生命 5%/8%/10% 造成魔法伤害；
	 * +3 额外获得 10 点护盾，持续 2 回合。
	 * ponytail: 在 attackProc（护甲结算后、护盾吸收前）按 damage>0 判定命中，完整格挡的极端情况也视为命中。
	 */
	public static void onHeroHit(Hero hero, Char enemy, int damage) {
		if (hero == null || enemy == null || damage <= 0) return;
		if (hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) return;
		int level = hero.pointsInTalent(Talent.EN_SYNERGY);
		if (level <= 0) return;
		SynergyMark mark = enemy.buff(SynergyMark.class);
		if (mark == null) return;
		mark.detach();

		float pct = level >= 3 ? 0.10f : level >= 2 ? 0.08f : 0.05f;
		int dmg = Math.max(1, Math.round(enemy.HT * pct));
		enemy.damage(dmg, new SynergyMagic());

		if (level >= 3) {
			SynergyShield shield = Buff.affect(hero, SynergyShield.class);
			shield.setShield(10);
			shield.turns = 2;
		}
	}

	/** 协同攻击标记（2 回合）。 */
	public static class SynergyMark extends FlavourBuff {}

	// ==================== T3：构造物解析 ====================

	/**
	 * 构造物解析（建筑学博士）：召唤物攻击增幅（戒指 + 词条 + 玩偶平攻）按 40%/50%/60% 作用于防御塔。
	 * 只增幅「增幅量」，防御塔自身基础伤害不变；不涉及生命值。
	 * 2026-11-27：机甲驾驶员专精下该天赋改为「机甲增幅」（机甲升级），不再提供本效果。
	 */
	public static int constructAttackBonus(int damage) {
		if (damage <= 0) return damage;
		Hero hero = Dungeon.hero;
		if (hero == null || hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) {
			return damage;
		}
		//机甲驾驶员：此天赋已是机甲增幅，防御塔增幅不再生效
		if (hero.subClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass.ENGINEER_MECHANIC) {
			return damage;
		}
		int level = hero.pointsInTalent(Talent.EN_CONSTRUCT_ANALYSIS);
		if (level <= 0) return damage;

		int flat = StoneGolemDoll.summonAttackBonus();
		float mult = com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing.attackAmplification();
		if (mult <= 1f && flat <= 0) return damage;

		float factor = level >= 3 ? 0.6f : level >= 2 ? 0.5f : 0.4f;
		float boosted = (damage + flat) * mult;
		return Math.max(1, Math.round(damage + (boosted - damage) * factor));
	}

	/** 协同攻击魔法伤害源（登记 AntiMagic.RESISTS / 英雄阵营击杀）。 */
	public static class SynergyMagic {}

	/** 水晶塔激光魔法伤害源（登记 AntiMagic.RESISTS / 英雄阵营击杀）。 */
	public static class CrystalLaser {}

	/** 冰炮塔炮弹魔法伤害源（登记 AntiMagic.RESISTS / 英雄阵营击杀）。 */
	public static class IceCannonMagic {}

	// ==================== T3：建筑学博士 ====================

	/** 维修套件投掷修复防御塔的生命量；0 表示未点天赋。 */
	public static int repairTowerAmount(Hero hero) {
		if (hero == null || hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER) {
			return 0;
		}
		int level = hero.pointsInTalent(Talent.EN_TOWER_REPAIR);
		if (level <= 0) return 0;
		return level >= 2 ? 30 : 20;
	}

	/** 维修 +3：脱战后每 2 回合恢复 1 点生命。 */
	public static boolean towerRegenEnabled() {
		Hero hero = Dungeon.hero;
		return hero != null
				&& hero.heroClass == com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER
				&& hero.pointsInTalent(Talent.EN_TOWER_REPAIR) >= 3;
	}

	/** 兵营强化天赋等级。 */
	public static int barracksTalentLevel() {
		Hero hero = Dungeon.hero;
		return hero == null || hero.heroClass != com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass.ENGINEER
				? 0
				: hero.pointsInTalent(Talent.EN_BARRACKS_UP);
	}

	/** 兵营 +3：每名士兵基础生命 +20。 */
	public static int barracksSoldierHpBonus() {
		return barracksTalentLevel() >= 3 ? 20 : 0;
	}

	/** 兵营 +3：复活时间缩短 2 回合（最低 1）。 */
	public static int barracksReviveTurns(int base) {
		return barracksTalentLevel() >= 3 ? Math.max(1, base - 2) : base;
	}

	/** +3 的 10 点护盾，持续 2 回合。 */
	public static class SynergyShield extends ShieldBuff {

		{
			type = buffType.POSITIVE;
			shieldUsePriority = 2;
		}

		int turns = 2;

		private static final String TURNS = "eng_synergy_shield_turns";

		@Override
		public boolean act() {
			if (--turns <= 0) {
				detach();
			} else {
				spend(TICK);
			}
			return true;
		}

		@Override
		public int icon() {
			return com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator.ARMOR;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TURNS, turns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			turns = bundle.getInt(TURNS);
		}
	}
}
