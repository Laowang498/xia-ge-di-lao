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

package com.shatteredpixel.shatteredpixeldungeon.actors.blobs;

import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FetidRat;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.BlobEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public class StenchGas extends Blob {

	@Override
	protected void evolve() {
		super.evolve();

		Char ch;
		int cell;

		boolean fetidRatSpawned = false;
		for (Mob m : Dungeon.level.mobs){
			if (m instanceof FetidRat){
				fetidRatSpawned = true;
				break;
			}
		}

		for (int i = area.left; i < area.right; i++){
			for (int j = area.top; j < area.bottom; j++){
				cell = i + j*Dungeon.level.width();
				if (cur[cell] > 0 && (ch = Actor.findChar( cell )) != null) {
					if (affects(ch) && !ch.isImmune(StenchGas.class)) {
						if (ch == Dungeon.hero && ch.buff(Paralysis.class) == null && fetidRatSpawned){
							Statistics.questScores[0] -= 100;
						}
						Buff.prolong(ch, Paralysis.class, Paralysis.DURATION / 5);
					}
				}
			}
		}
	}

	protected boolean affects(Char target) {
		return true;
	}

	public static ChessGas seedChess(Mob rat, int damage) {
		ChessGas gas = rat.chessUnit.side == ChessUnit.SIDE_RED
				? Blob.seed(rat.pos, 20, RedChessGas.class) : Blob.seed(rat.pos, 20, BlueChessGas.class);
		gas.ensurePower();
		if (damage >= gas.power[rat.pos]) {
			gas.power[rat.pos] = damage;
			gas.caster[rat.pos] = rat.id();
		}
		return gas;
	}

	/** 两阵营独立保存释放时的伤害。沿气体扩散的四邻域传递，同格只结算最强一份。 */
	public abstract static class ChessGas extends StenchGas {
		private int[] power, caster;

		private void ensurePower() {
			if (power == null || power.length != cur.length || caster == null || caster.length != cur.length) {
				power = new int[cur.length];
				caster = new int[cur.length];
			}
		}

		@Override
		protected void evolve() {
			super.evolve();
			ensurePower();
			if (DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE) {
				for (Mob target : Dungeon.level.mobs) {
					int p = target.pos;
					if (!target.isAlive() || !affects(target) || p < 0 || p >= cur.length || cur[p] <= 0) continue;
					Actor source = caster[p] > 0 ? Actor.findById(caster[p]) : null;
					int side = target.chessUnit.side == ChessUnit.SIDE_RED ? ChessUnit.SIDE_BLUE : ChessUnit.SIDE_RED;
					Mob rat = source instanceof Mob ? (Mob) source : null;
					if (target.chessUnit.kind != ChessUnit.KIND_FETID_RAT) ChessKit.recordCombatDamage(rat, target);
					ChessKit.poisonHit(rat, side, target, Math.max(1, power[p]));
				}
			}
			int[] next = new int[cur.length], owners = new int[cur.length];
			for (int p = 0; p < off.length; p++) {
				if (off[p] <= 0) continue;
				int best = p;
				for (int d : PathFinder.NEIGHBOURS4) {
					int q = p + d;
					if (q >= 0 && q < cur.length && cur[q] > 0 && !Dungeon.level.solid[q]
							&& power[q] > power[best]) best = q;
				}
				next[p] = power[best];
				owners[p] = caster[best];
			}
			power = next;
			caster = owners;
		}

		@Override
		public void clear(int cell) {
			super.clear(cell);
			if (power != null) power[cell] = caster[cell] = 0;
		}

		@Override
		public void fullyClear() {
			super.fullyClear();
			power = caster = null;
		}

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			if (volume > 0 && power != null) {
				bundle.put("rat_power", power);
				bundle.put("rat_caster", caster);
			}
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			if (cur != null) {
				power = bundle.getIntArray("rat_power");
				caster = bundle.getIntArray("rat_caster");
				ensurePower();
			}
		}
	}

	public static class RedChessGas extends ChessGas {
		@Override
		protected boolean affects(Char target) {
			return targetsChessSide(target, ChessUnit.SIDE_BLUE);
		}
	}

	public static class BlueChessGas extends ChessGas {
		@Override
		protected boolean affects(Char target) {
			return targetsChessSide(target, ChessUnit.SIDE_RED);
		}
	}

	private static boolean targetsChessSide(Char target, int side) {
		if (!(target instanceof Mob)) return false;
		Mob mob = (Mob) target;
		return mob.dueling && mob.chessUnit != null && mob.chessUnit.side == side
				&& !mob.chessShopDisplay && !mob.chessIntro;
	}

	@Override
	public void use( BlobEmitter emitter ) {
		super.use( emitter );

		emitter.pour( Speck.factory(Speck.STENCH), 0.4f );
	}

	@Override
	public String tileDesc() {
		return Messages.get(StenchGas.class, "desc");
	}
}
