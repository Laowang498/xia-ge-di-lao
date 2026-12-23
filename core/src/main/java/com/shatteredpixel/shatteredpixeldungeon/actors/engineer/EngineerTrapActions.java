/*
 * 虾哥地牢 —— 机关师 T2「拆除」「多功能陷阱」（2026-11-23）。
 *
 * 拆除：长按 1 格内已显型陷阱，5 回合拆除；每次升级可用 1 次（+2 为 2 次）。
 * 多功能陷阱：长按 1 格内的门部署手雷，敌人开门时爆炸并炸毁门；
 *             +1 8~12 物理伤害，+2 10~18 并失明 2 回合。伤害吃「爆炸增幅」。
 *
 * 入口由 CellSelector 的 1 秒长按调用；门触发由 Door.enter 回调。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.DefuseKit;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class EngineerTrapActions {

	private EngineerTrapActions() {}

	public static final int DISARM_TURNS = 5;
	public static final int ARM_TURNS = 1;

	// ==================== 长按入口 ====================

	/** 长按格是否归这两个天赋处理（不检查次数，保证点击被接管）。 */
	public static boolean isTrapTarget(Hero hero, int cell) {
		return canDisarmTarget(hero, cell) || canArmDoorTarget(hero, cell);
	}

	/** CellSelector 长按触发：返回 true 表示已接管。 */
	public static boolean onLongPress(Hero hero, int cell) {
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return false;
		if (cell < 0 || cell >= Dungeon.level.length() || !Dungeon.level.heroFOV[cell]) return false;
		if (Dungeon.level.distance(hero.pos, cell) > 1) return false;

		if (canDisarmTarget(hero, cell)) {
			disarm(hero, cell);
			return true;
		}
		if (canArmDoorTarget(hero, cell)) {
			armDoor(hero, cell);
			return true;
		}
		return false;
	}

	// ==================== 拆除 ====================

	public static boolean canDisarmTarget(Hero hero, int cell) {
		if (hero == null || hero.heroClass != HeroClass.ENGINEER) return false;
		if (hero.pointsInTalent(Talent.EN_DISARM) <= 0) return false;
		return DefuseKit.trapAt(cell) != null;
	}

	public static void disarm(final Hero hero, final int cell) {
		final Trap trap = DefuseKit.trapAt(cell);
		if (trap == null) return;

		DisarmTracker tracker = Buff.affect(hero, DisarmTracker.class);
		tracker.sync(hero);
		if (tracker.uses <= 0) {
			GLog.w("本次升级的拆除次数已用完");
			return;
		}
		tracker.uses--;

		hero.busy();
		if (hero.sprite == null) {
			finishDisarm(hero, trap, cell);
			return;
		}
		hero.sprite.operate(cell, new Callback() {
			@Override
			public void call() {
				finishDisarm(hero, trap, cell);
				hero.sprite.idle();
			}
		});
	}

	private static void finishDisarm(Hero hero, Trap trap, int cell) {
		trap.disarm();
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		GLog.p("拆除了 " + trap.name());
		hero.spendAndNext(DISARM_TURNS);
	}

	/** 每次升级重置可用次数：+1 为 1 次，+2 为 2 次。 */
	public static class DisarmTracker extends Buff {

		public int level = -1;
		public int uses = 0;

		private static final String LEVEL = "eng_disarm_level";
		private static final String USES = "eng_disarm_uses";

		public void sync(Hero hero) {
			int max = Math.max(1, hero.pointsInTalent(Talent.EN_DISARM));
			if (level != hero.lvl) {
				level = hero.lvl;
				uses = max;
			}
		}

		@Override
		public boolean act() {
			spend(TICK);
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(LEVEL, level);
			bundle.put(USES, uses);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			level = bundle.getInt(LEVEL);
			uses = bundle.getInt(USES);
		}
	}

	// ==================== 多功能陷阱 ====================

	public static boolean canArmDoorTarget(Hero hero, int cell) {
		if (hero == null || hero.heroClass != HeroClass.ENGINEER) return false;
		if (hero.pointsInTalent(Talent.EN_DOOR_TRAP) <= 0) return false;
		if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) return false;
		if (Dungeon.level.hasTripMine(cell)) return false;
		int terrain = Dungeon.level.map[cell];
		if (terrain != Terrain.DOOR && terrain != Terrain.LOCKED_DOOR) return false;
		DoorTrapTracker tracker = hero.buff(DoorTrapTracker.class);
		return tracker == null || !tracker.isArmed(cell);
	}

	public static boolean hasDoorTrap(Hero hero, int cell) {
		DoorTrapTracker tracker = hero.buff(DoorTrapTracker.class);
		return tracker != null && tracker.depth == Dungeon.depth && tracker.isArmed(cell);
	}

	private static void armDoor(final Hero hero, final int cell) {
		DoorTrapTracker tracker = Buff.affect(hero, DoorTrapTracker.class);
		tracker.syncDepth();
		if (tracker.isArmed(cell)) return;

		tracker.armed.add(cell);
		GLog.p("已在这扇门上部署手雷");
		hero.spendAndNext(ARM_TURNS);
	}

	/** 门被打开：敌人触发时爆炸并炸毁门。由 Door.enter 调用。 */
	public static void onDoorEntered(int cell, Char opener) {
		Hero hero = Dungeon.hero;
		if (hero == null || opener == null || opener == hero) return;
		if (opener.alignment != Char.Alignment.ENEMY) return;

		DoorTrapTracker tracker = hero.buff(DoorTrapTracker.class);
		if (tracker == null) return;
		tracker.syncDepth();
		if (!tracker.isArmed(cell)) return;
		tracker.armed.remove(Integer.valueOf(cell));

		int level = hero.pointsInTalent(Talent.EN_DOOR_TRAP);
		if (level <= 0) return;

		Level.set(cell, Terrain.EMPTY);
		GameScene.updateMap(cell);
		if (Dungeon.level.heroFOV[cell]) Dungeon.observe();

		int min = level >= 2 ? 10 : 8;
		int max = level >= 2 ? 18 : 12;
		float amp = AffixStats.bombMultiplier();
		int dmg = Math.max(1, Math.round(Random.NormalIntRange(min, max) * amp));

		for (Char c : Actor.chars()) {
			if (!c.isAlive() || c.alignment != Char.Alignment.ENEMY) continue;
			if (Dungeon.level.distance(cell, c.pos) > 1) continue;
			c.damage(dmg, hero);
			if (level >= 2) Buff.affect(c, Blindness.class, 2f);
		}

		Sample.INSTANCE.play(Assets.Sounds.BLAST);
		GLog.p("门上的手雷爆炸了！");
	}

	/** 当前层的门雷布点；换层自动清空（楼层重进时门状态本就重置）。 */
	public static class DoorTrapTracker extends Buff {

		public int depth = -1;
		public final ArrayList<Integer> armed = new ArrayList<>();

		private static final String DEPTH = "eng_door_depth";
		private static final String ARMED = "eng_door_armed";

		boolean isArmed(int cell) {
			return armed.contains(cell);
		}

		void syncDepth() {
			if (Dungeon.depth != depth) {
				depth = Dungeon.depth;
				armed.clear();
			}
		}

		@Override
		public boolean act() {
			spend(TICK);
			return true;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(DEPTH, depth);
			int[] cells = new int[armed.size()];
			for (int i = 0; i < cells.length; i++) cells[i] = armed.get(i);
			bundle.put(ARMED, cells);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			depth = bundle.getInt(DEPTH);
			armed.clear();
			int[] cells = bundle.getIntArray(ARMED);
			if (cells != null) for (int c : cells) armed.add(c);
		}
	}
}
