package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BarrierFieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Charm;
import com.shatteredpixel.shatteredpixeldungeon.actors.duelist.SwordMasterFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfBlastWave;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public final class HuYinProjectiles {

	private HuYinProjectiles() {}

	static void healWithKisses(HuYin caster) {
		for (Char target : Actor.chars().toArray(new Char[0])) {
			if (target == caster || !target.isAlive() || target.isUntargetable()
					|| !Dungeon.level.insideMap(target.pos)) continue;
			if (trace(caster, target.pos, false) == target.pos) target.heal(50);
		}
	}

	static int secondaryWaterTarget(int primary) {
		ArrayList<Integer> cells = new ArrayList<>();
		for (int cell : cellsAround(primary, 2)) {
			if (cell != primary && !Dungeon.level.solid[cell]) cells.add(cell);
		}
		return cells.isEmpty() ? primary : Random.element(cells);
	}

	static void fireWater(HuYin caster, int destination) {
		if (!Dungeon.level.insideMap(destination) || !caster.isAlive()) return;
		int impact = trace(caster, destination, true);
		if (impact == -1) return;
		boolean reflected = impact == caster.pos;
		Char source = reflected ? Dungeon.hero : caster;
		if (source == null) return;
		WaterPool pool = null;
		boolean alreadyPresent = Dungeon.level.blobs.containsKey(WaterPool.class);
		for (int cell : cellsAround(impact, 1)) {
			if (Dungeon.level.solid[cell] || Dungeon.level.pit[cell]) continue;
			pool = Blob.seed(cell, 1, WaterPool.class);
		}
		if (pool != null) {
			pool.bossId = caster.id();
			if (!alreadyPresent) GameScene.add(pool);
		}
		for (Char victim : Actor.chars().toArray(new Char[0])) {
			if (!victim.isAlive() || victim.alignment == source.alignment
					|| victim.alignment == Char.Alignment.NEUTRAL || victim.isUntargetable()
					|| Dungeon.level.distance(impact, victim.pos) > 1) continue;
			int origin = victim.pos == impact ? source.pos : impact;
			if (origin != victim.pos) {
				Ballistica aim = new Ballistica(origin, victim.pos, Ballistica.STOP_SOLID);
				if (aim.collisionPos != victim.pos) {
					WandOfBlastWave.throwChar(victim,
							new Ballistica(victim.pos, aim.collisionPos, Ballistica.STOP_SOLID),
							1, false, false, caster);
				}
			}
			if (victim.isAlive() && !HuYin.blocksSpellControl(victim)) {
				Charm charm = Buff.prolong(victim, Charm.class, 3);
				if (victim.buff(Charm.class) == charm) {
					charm.object = source.id();
					charm.ignoreNextHit = true;
				}
			}
		}
	}

	private static int trace(HuYin caster, int destination, boolean reflect) {
		Ballistica trajectory = new Ballistica(caster.pos, destination,
				Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
		Hero hero = Dungeon.hero;
		for (int i = 1; i <= trajectory.dist; i++) {
			int cell = trajectory.path.get(i);
			if (BarrierFieldBuff.interceptStatusProjectile(cell)) return -1;
			if (hero != null && hero.isAlive() && hero.pos == cell
					&& (JianXianTalentFuncs.interceptStatusProjectile(hero, caster)
					|| SwordMasterFuncs.isGuarding(hero))) {
				return reflect ? caster.pos : -1;
			}
		}
		return trajectory.collisionPos != caster.pos ? trajectory.collisionPos : -1;
	}

	private static ArrayList<Integer> cellsAround(int center, int radius) {
		int width = Dungeon.level.width();
		int height = Dungeon.level.height();
		int x = center % width;
		int y = center / width;
		ArrayList<Integer> cells = new ArrayList<>();
		for (int row = Math.max(1, y - radius); row <= Math.min(height - 2, y + radius); row++) {
			for (int col = Math.max(1, x - radius); col <= Math.min(width - 2, x + radius); col++) {
				cells.add(row * width + col);
			}
		}
		return cells;
	}

	public static class WaterPool extends Blob {
		private int bossId;

		@Override
		protected void evolve() {
			Actor owner = Actor.findById(bossId);
			if (!(owner instanceof HuYin) || !((HuYin)owner).isAlive()) {
				java.util.Arrays.fill(off, 0);
				return;
			}
			for (int y = area.top; y < area.bottom; y++) {
				for (int x = area.left; x < area.right; x++) {
					int cell = x + y * Dungeon.level.width();
					off[cell] = cur[cell] > 0 ? 1 : 0;
					volume += off[cell];
					if (off[cell] == 0) continue;
					Char standing = Actor.findChar(cell);
					if (standing != null && standing.isAlive() && !standing.isUntargetable()) {
						standing.heal(Math.max(1, Math.round(standing.HT * 0.02f)));
					}
				}
			}
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put("boss_id", bossId);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			bossId = bundle.getInt("boss_id");
		}
	}
}
