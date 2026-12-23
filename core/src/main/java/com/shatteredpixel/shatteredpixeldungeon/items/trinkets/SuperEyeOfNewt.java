package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Revealed;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** 超*蝾螈魔眼：原版效果 + 2 格隐藏物品/单位感知 + 掉落觉察。 */
public class SuperEyeOfNewt extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_EYE_OF_NEWT;
	}

	public static float visionRangeMultiplier(int level) {
		if (level < 0) return 1f;
		return 0.875f - 0.125f * level;
	}

	public static int mindVisionRange(int level) {
		if (level < 0) return 0;
		return 2 + level;
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc",
					Messages.decimalFormat("#.##", 100 * (1f - visionRangeMultiplier(lvl))),
					mindVisionRange(lvl));
		}
		return Messages.get(this, "typical_stats_desc",
				Messages.decimalFormat("#.##", 100 * (1f - visionRangeMultiplier(0))),
				mindVisionRange(0));
	}

	/** 2 格内隐藏物品/单位感知（每回合由 Regeneration 挂载）。 */
	public static class SenseTracker extends Buff {
		private static final int RANGE = 2;

		@Override
		public boolean act() {
			if (Dungeon.hero == null || Dungeon.level == null
					|| !SuperTrinketSystem.enabled()
					|| !SuperTrinketSystem.installed(SuperEyeOfNewt.class)) {
				detach();
				return true;
			}
			revealMobs();
			revealHeaps();
			revealTraps();
			spend(1f);
			return true;
		}

		private void revealMobs() {
			for (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob m : Dungeon.level.mobs) {
				if (m == null || !m.isAlive() || Dungeon.level.distance(Dungeon.hero.pos, m.pos) > RANGE) continue;
				boolean hidden = m.invisible > 0
						|| (m instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic
								&& ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mimic) m).stealthy());
				if (hidden && m.buff(Revealed.class) == null) {
					Buff.affect(m, Revealed.class, 2f);
				}
			}
		}

		private void revealHeaps() {
			int[] cells = Dungeon.level.heaps.keyArray();
			for (int cell : cells) {
				if (Dungeon.level.distance(Dungeon.hero.pos, cell) > RANGE) continue;
				com.shatteredpixel.shatteredpixeldungeon.items.Heap heap = Dungeon.level.heaps.get(cell);
				if (heap == null) continue;
				boolean changed = false;
				if (!heap.seen) {
					heap.seen = true;
					changed = true;
				}
				if (heap.hidden) {
					heap.hidden = false;
					changed = true;
				}
				if (changed && heap.sprite != null) {
					heap.sprite.view(heap);
					if (heap.seen) heap.sprite.visible = true;
				}
			}
		}

		private void revealTraps() {
			int[] cells = Dungeon.level.traps.keyArray();
			for (int cell : cells) {
				if (Dungeon.level.distance(Dungeon.hero.pos, cell) > RANGE) continue;
				Trap trap = Dungeon.level.traps.get(cell);
				if (trap != null && trap.active && !trap.visible && trap.canBeSearched) {
					trap.reveal();
				}
			}
		}
	}
}
