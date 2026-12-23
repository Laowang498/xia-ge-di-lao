package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

/** Saved floor cells for Hu Yin's decorative remains. */
public class HuYinRemains extends Blob {

	public static final int KNEELING = 1;
	public static final int BURNING = 2;

	{
		// Detect fire even on the last turn before the fire field expires.
		actPriority = BLOB_PRIO + 1;
	}

	public static void place(Level level, int cell) {
		if (level == null || level != Dungeon.level || !level.insideMap(cell)) return;
		if (Blob.volumeAt(cell, HuYinRemains.class) > 0) return;
		boolean first = !level.blobs.containsKey(HuYinRemains.class);
		int state = Blob.volumeAt(cell, Fire.class) > 0 ? BURNING : KNEELING;
		HuYinRemains remains = Blob.seed(cell, state, HuYinRemains.class, level);
		if (first) GameScene.add(remains);
	}

	@Override
	public synchronized boolean act() {
		return super.act();
	}

	/** The flame animation calls this after its last frame. */
	public synchronized void finishBurning(int cell) {
		if (cur != null && cell >= 0 && cell < cur.length && cur[cell] == BURNING) {
			clear(cell);
		}
	}

	@Override
	protected void evolve() {
		int width = Dungeon.level.width();
		Fire fire = (Fire)Dungeon.level.blobs.get(Fire.class);
		for (int y = area.top; y < area.bottom; y++) {
			for (int x = area.left; x < area.right; x++) {
				int cell = x + y * width;
				off[cell] = cur[cell];
				if (cur[cell] == KNEELING && fire != null && fire.volume > 0 && fire.cur[cell] > 0) {
					off[cell] = BURNING;
				}
				volume += off[cell];
			}
		}
	}
}
