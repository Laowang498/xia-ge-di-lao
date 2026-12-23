package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** 超级饰品统一钩子。所有入口先判开关/同类生效，再结算。 */
public final class SuperTrinketHooks {

	private SuperTrinketHooks() {}

	//*************************** 自残/受伤/过量治疗 ***************************

	public static void onSelfDamage(Hero hero, int hpLost, Object src) {
		if (hero == null || hpLost <= 0) return;
		if (!SuperTrinketSystem.enabled()) return;
		if (SuperTrinketSystem.installed(SuperBloodBun.class)) {
			int lvl = SuperTrinketSystem.activeLevel(SuperBloodBun.class);
			int gold = SuperBloodBun.goldFor(lvl, hpLost);
			if (gold > 0) {
				Dungeon.gold += gold;
				if (hero.sprite != null) {
					hero.sprite.showStatus(CharSprite.POSITIVE, "+" + gold);
				}
				GLog.p(Messages.get(SuperBloodBun.class, "gold", gold));
				Item.updateQuickslot();
			}
		}
	}

	public static void onHeroDamage(Hero hero, int lost, Object src) {
		if (hero == null || lost <= 0 || !SuperTrinketSystem.enabled()) return;
		BandageMemory memory = Buff.affect(hero, BandageMemory.class);
		memory.currentTurnLost += lost;
		BloodShieldTrinket.onDamage(hero, lost);
	}

	public static void onOverheal(Hero hero, int overflow) {
		if (hero == null || overflow <= 0 || !SuperTrinketSystem.enabled()) return;
		SuperBloodBag.addOverflow(hero, overflow);
	}

	//*************************** 发现/黑暗诅咒/克苏鲁之眼 ***************************

	public static void onMobNoticed(Mob mob) {
		if (mob == null || Dungeon.hero == null || Dungeon.level == null
				|| !SuperTrinketSystem.enabled()) return;

		if (SuperTrinketSystem.installed(SuperDarkCurse.class)
				&& !Char.hasProp(mob, Char.Property.BOSS)
				&& !Char.hasProp(mob, Char.Property.MINIBOSS)
				&& !SuperTrinketSystem.isMachineMob(mob)
				&& mob.buff(DarkCurseMark.class) == null) {
			int lvl = SuperTrinketSystem.activeLevel(SuperDarkCurse.class);
			Buff.affect(mob, DarkCurseMark.class);
			Buff.affect(mob, Terror.class, SuperDarkCurse.fearDuration(lvl)).object = Dungeon.hero.id();
			if (mob.sprite != null) mob.sprite.showStatus(CharSprite.NEGATIVE, Messages.get(SuperDarkCurse.class, "fear"));
		}

		CthulhuEyeTrinket.onMobNoticed(mob);

		//超*蝾螈魔眼：2 格内觉察掉落
		if (SuperTrinketSystem.installed(SuperEyeOfNewt.class)
				&& Dungeon.level.distance(Dungeon.hero.pos, mob.pos) <= 2){
			Buff.affect(mob, PerceivedDrop.class);
		}

		// 黑暗护符：对已记录削弱的目标在首次发现时生效
		if (SuperTrinketSystem.installed(DarkAmulet.class)) {
			DarkAmulet.applyNerfOnNotice(mob);
		}
	}

	//*************************** 近战命中/击杀 ***************************

	public static void onMeleeHit(Hero hero, Char enemy, boolean realHit) {
		if (hero == null || enemy == null || !SuperTrinketSystem.enabled()) return;
		if (realHit) {
			SuperImmortalHeart.onMeleeHit(hero, enemy);
		}
		// 阎魔之心：近战命中在敌人脚下点火
		if (SuperTrinketSystem.installed(EnmaHeart.class) && realHit) {
			EnmaHeartFire.tryMeleeFire(enemy);
		}
	}

	public static void onMeleeKill(Hero hero, Char enemy) {
		if (hero == null || enemy == null || !SuperTrinketSystem.enabled()) return;
		if (SuperTrinketSystem.installed(SuperGreedyFork.class)
				&& Dungeon.level != null && Dungeon.level.distance(hero.pos, enemy.pos) <= 1) {
			int lvl = SuperTrinketSystem.activeLevel(SuperGreedyFork.class);
			Hunger hunger = Buff.affect(hero, Hunger.class);
			float restore = SuperGreedyFork.hungerRestore(lvl);
			//缩餐节食挑战：吞噬恢复的饱食度按 1/3 结算（与食物、丰饶之角同口径）
			if (Dungeon.isChallenged(Challenges.NO_FOOD)) restore /= 3f;
			hunger.satisfy(restore);
			if (hero.sprite != null) {
				hero.sprite.showStatus(CharSprite.POSITIVE, Messages.get(SuperGreedyFork.class, "devour"));
			}
		}
	}

	//*************************** 法杖命中 ***************************

	/** 伤害法杖命中：精灵魔法石·生长魔法（词条 76）。 */
	public static void onDamageWandHit(Hero hero, Char enemy) {
		if (hero == null || enemy == null || !SuperTrinketSystem.enabled()) return;
		if (SuperElfStone.active()) {
			float chance = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.growthMagicChance();
			if (chance > 0 && Random.Float() < chance) {
				if (Random.Float() < 0.5f) SuperElfStone.spawnAndActivate(enemy, false);
				else SuperElfStone.spawnAndActivate(hero, true);
			}
		}
	}

	public static void onWandHit(Hero hero, Char enemy, Class<?> wandClass) {
		if (hero == null || enemy == null || !SuperTrinketSystem.enabled()) return;
		if (wandClass == com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile.class
				&& SuperTrinketSystem.installed(SuperLudenEcho.class)) {
			int lvl = SuperTrinketSystem.activeLevel(SuperLudenEcho.class);
			ArrayList<Char> others = new ArrayList<>();
			for (Char ch : Actor.chars()) {
				if (ch == null || ch == enemy || !ch.isAlive()) continue;
				if (ch.alignment != Char.Alignment.ENEMY) continue;
				if (Dungeon.level.distance(enemy.pos, ch.pos) <= 2) others.add(ch);
			}
			if (others.isEmpty()) return;
			for (int i = 0; i < 2; i++) {
				Char target = others.size() == 1 ? others.get(0) : Random.element(others);
				int dmg = Random.NormalIntRange(SuperLudenEcho.minDamage(lvl), SuperLudenEcho.maxDamage(lvl));
				target.damage(dmg, hero);
				if (target.sprite != null && target.sprite.parent != null) {
					MagicMissile.boltFromChar(target.sprite.parent, MagicMissile.MAGIC_MISSILE,
							target.sprite, target.pos, null);
				}
			}
		}
	}

	//*************************** 坠落击杀/黑暗宝箱 ***************************

	public static void onChasmKill(Mob mob) {
		if (mob == null || !SuperTrinketSystem.enabled()) return;
		DarkAmulet.onChasmKill(mob);
	}

	//*************************** BOSS 死亡/宝箱 ***************************

	public static void onBossDeath(Mob boss) {
		if (boss == null || Dungeon.hero == null || !SuperTrinketSystem.enabled()) return;
		if (!SuperTrinketSystem.installed(SuperBossChest.class)) return;
		if (!Char.hasProp(boss, Char.Property.BOSS)) return;
		int cell = findEmptyCellNear(boss.pos, 2);
		if (cell < 0) return;
		Heap heap = new Heap();
		heap.pos = cell;
		heap.type = Heap.Type.LOCKED_CHEST;
		heap.seen = Dungeon.level.heroFOV[cell];
		heap.drop(new Gold(500));
		//钥匙必须进钥匙栏（Notes），不能塞进宝箱本身：上锁宝箱开箱前无法取用箱内物品，
		//塞在箱里会导致「有钥匙却永远打不开」的死锁（与偷窃手套同口径）。
		com.shatteredpixel.shatteredpixeldungeon.journal.Notes.add(
				new GoldenKey(Dungeon.depth));
		GameScene.updateKeyDisplay();
		for (int i = 0; i < 3; i++) {
			Item it;
			if (i == 0) it = Generator.random(Generator.Category.WEP_T5);
			else if (i == 1) it = Generator.randomTierArmor(4);
			else it = Generator.random();
			if (it != null) {
				it.cursed = false;
				it.cursedKnown = true;
				heap.drop(it);
			}
		}
		if (Random.Float() < 0.5f) {
			Item trinket = SuperTrinketSystem.enabled()
					? SuperTrinketSystem.randomTrinket()
					: Generator.random(Generator.Category.TRINKET);
			if (trinket != null) heap.drop(trinket);
		}
		Dungeon.level.heaps.put(cell, heap);
		GameScene.add(heap);
		GameScene.updateMap(cell);
		GLog.p(Messages.get(SuperBossChest.class, "spawn"));
	}

	public static int findEmptyCellNear(int center, int radius) {
		if (Dungeon.level == null) return -1;
		ArrayList<Integer> cells = new ArrayList<>();
		for (int cell = 0; cell < Dungeon.level.length(); cell++) {
			if (Dungeon.level.distance(center, cell) > radius) continue;
			if (Dungeon.level.solid[cell] || Dungeon.level.pit[cell]) continue;
			if (Dungeon.level.heaps.get(cell) != null) continue;
			if (Actor.findChar(cell) != null) continue;
			cells.add(cell);
		}
		return cells.isEmpty() ? -1 : Random.element(cells);
	}

	//*************************** 神器使用 ***************************

	public static void onArtifactUsed(Hero hero) {
		if (hero == null || !SuperTrinketSystem.enabled() || !SuperElfStone.active()) return;
		float chance = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.natureHealingChance();
		if (chance <= 0 || Random.Float() >= chance) return;
		Hunger hunger = hero.buff(Hunger.class);
		if (hunger != null && hunger.isStarving()) return;
		int missing = Math.max(0, hero.HT - hero.HP);
		int total = Math.max(1, Math.round(missing * 0.15f));
		Buff.affect(hero, NatureHealing.class).set(total);
		GLog.p(Messages.get(SuperElfStone.class, "nature_heal"));
	}

	public static class NatureHealing extends Buff {
		private int total = 0;
		private int turns = 6;

		public void set(int total) {
			this.total = total;
			this.turns = 6;
		}

		@Override
		public boolean act() {
			if (target == null || !target.isAlive() || turns <= 0 || total <= 0) {
				detach();
				return true;
			}
			int heal = Math.max(1, total / turns);
			target.heal(heal);
			if (target.sprite != null) {
				target.sprite.showStatus(CharSprite.POSITIVE, "+" + heal);
			}
			total -= heal;
			turns--;
			if (turns <= 0 || total <= 0) {
				detach();
				return true;
			}
			spend(1f);
			return true;
		}

		private static final String TOTAL = "total";
		private static final String TURNS = "turns";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(TOTAL, total);
			bundle.put(TURNS, turns);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			total = bundle.getInt(TOTAL);
			turns = bundle.getInt(TURNS);
		}
	}

	public static class PetGrowthTracker extends Buff {
		@Override
		public boolean act() {
			if (target == null || !target.isAlive() || !SuperElfStone.active()) {
				detach();
				return true;
			}
			boolean combat = Dungeon.hero != null && com.shatteredpixel.shatteredpixeldungeon.actors.hero
					.StoneDirectionFuncs.inCombat(Dungeon.hero);
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier barrier =
					target.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class);
			if (combat) {
				float chance = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.petGrowthChance();
				if (chance > 0 && Random.Float() < chance) {
					if (barrier == null) barrier = Buff.affect(target,
							com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier.class);
					//临时生命值上限：不超过宠物/召唤物自身最大生命的 50%
					int cap = Math.max(1, Math.round(target.HT * 0.5f));
					int room = cap - barrier.shielding();
					if (room > 0) {
						barrier.incShield(Math.min(5, room));
						//护盾增幅（怪物词条等）可能放大新增量，这里硬性封顶
						if (barrier.shielding() > cap) barrier.decShield(barrier.shielding() - cap);
					}
				}
			} else if (barrier != null && barrier.shielding() > 0) {
				int take = Math.min(3, barrier.shielding());
				barrier.setShield(barrier.shielding() - take);
				target.heal(take);
			}
			spend(1f);
			return true;
		}
	}

	//*************************** 食物过量 ***************************

	public static void onFoodSatisfy(Hero hero, float excess) {
		SuperGreedyFork.onFoodSatisfy(hero, excess);
	}

	//*************************** Buffs ***************************

	/** 无用战斗绷带：记录上一回合实际损失。 */
	public static class BandageMemory extends Buff {
		/** 上一回合（最近一个完整回合区间）的损失，供绷带读取。 */
		public int lastTurnLost = 0;
		/** 当前回合区间正在累计的损失；回合结束时滚入 lastTurnLost。 */
		public int currentTurnLost = 0;

		@Override
		public boolean act() {
			lastTurnLost = currentTurnLost;
			currentTurnLost = 0;
			spend(1f);
			return true;
		}

		private static final String LOST = "lost";
		private static final String CURRENT = "current";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(LOST, lastTurnLost);
			bundle.put(CURRENT, currentTurnLost);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			lastTurnLost = bundle.getInt(LOST);
			currentTurnLost = bundle.contains(CURRENT) ? bundle.getInt(CURRENT) : 0;
		}
	}

	/** 无用战斗绷带：每 300 回合恢复 1 充能（受充能速度属性缩短）。 */
	public static class BandageRecharge extends Buff {
		private float partial = 0f;

		@Override
		public boolean act() {
			if (Dungeon.hero == null || !SuperTrinketSystem.enabled()
					|| !SuperTrinketSystem.installed(SuperBandage.class)) {
				detach();
				return true;
			}
			float gain = com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.chargeMultiplier() / 300f;
			partial += gain;
			if (partial >= 1f) {
				int add = (int) partial;
				partial -= add;
				SuperBandage.addCharge(Dungeon.hero, add);
			}
			spend(1f);
			return true;
		}

		private static final String PARTIAL = "partial";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(PARTIAL, partial);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			partial = bundle.getFloat(PARTIAL);
		}
	}

	/** 超*蝾螈魔眼：已觉察该单位掉落，击杀必定掉落。 */
	public static class PerceivedDrop extends Buff {
		@Override
		public boolean act() {
			spend(1f);
			return true;
		}
	}

	/** 黑暗诅咒：每个敌人实例只触发一次。 */
	public static class DarkCurseMark extends Buff {
		@Override
		public boolean act() {
			spend(1f);
			return true;
		}
	}

	/** 阎魔之心点火（近战：目标脚下；远程：自身到目标的路径）。 */
	public static class EnmaHeartFire {
		public static void tryMeleeFire(Char enemy) {
			if (enemy == null || Dungeon.level == null) return;
			int cell = enemy.pos;
			if (cell < 0 || cell >= Dungeon.level.length()) return;
			if (Dungeon.level.map[cell] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER) return;
			if (Dungeon.level.solid[cell]) return;
			GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
					cell, 6, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class));
		}

		/** 远程命中：从自身下一格到目标格铺 4 回合火焰（非水、可通行）。 */
		public static void tryRangedFire(Hero hero, Char enemy) {
			if (hero == null || enemy == null || Dungeon.level == null) return;
			if (!SuperTrinketSystem.installed(EnmaHeart.class)) return;
			com.shatteredpixel.shatteredpixeldungeon.levels.Level level = Dungeon.level;
			com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica ball =
					new com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica(
					hero.pos, enemy.pos, com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica.PROJECTILE);
			for (int cell : ball.path) {
				if (cell == hero.pos) continue;
				if (cell < 0 || cell >= level.length()) continue;
				if (level.map[cell] == com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER) continue;
				if (level.solid[cell] || level.pit[cell]) continue;
				GameScene.add(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob.seed(
						cell, 4, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire.class));
			}
		}
	}
}
