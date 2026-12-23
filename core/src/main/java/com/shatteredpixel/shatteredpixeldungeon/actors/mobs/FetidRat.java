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

import com.shatteredpixel.shatteredpixeldungeon.ChessKit;
import com.shatteredpixel.shatteredpixeldungeon.ChessUnit;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Corrosion;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.StenchGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Ooze;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.FetidRatSprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class FetidRat extends Rat {

	{
		spriteClass = FetidRatSprite.class;

		HP = HT = 20;
		defenseSkill = 5;

		EXP = 4;

		WANDERING = new Wandering();
		state = WANDERING;

		properties.add(Property.MINIBOSS);
		properties.add(Property.DEMONIC);
	}

	// 旧档可能在战斗中保存了三星普通鼠的旧实体。波末会正常换回白老鼠棋子。
	private boolean legacyAlbino() {
		return chessUnit != null && chessUnit.kind == ChessUnit.KIND_RAT;
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (chessUnit != null) properties.remove(Property.MINIBOSS);
		if (legacyAlbino()) {
			spriteClass = ChessUnit.spriteClass(chessUnit);
			immunities.remove(StenchGas.class);
			properties.remove(Property.DEMONIC);
		}
	}

	@Override
	public void makeChessUnit(ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null) properties.remove(Property.MINIBOSS);
	}

	public static int chessGasDamage(int magicPercent) {
		return 1 + Math.max(0, magicPercent) / 5;
	}

	static boolean absorbs(Object src) {
		return src instanceof Poison || src instanceof ToxicGas || src instanceof ChessKit.ChessPoisonDamage
				|| src instanceof Corrosion || src instanceof Ooze || src instanceof CorrosiveGas
				|| src instanceof ChessCorrosiveGas
				|| (src instanceof CorrodingSlime && ((CorrodingSlime) src).applyingChessCorrosion());
	}

	@Override
	public int attackSkill( Char target ) {
		return legacyAlbino() ? super.attackSkill(target) : 12;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + (legacyAlbino() ? 0 : Random.NormalIntRange(0, 2));
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (chessUnit != null && !isChessOpponent(enemy)) return damage;
		if (legacyAlbino()) return Albino.applyBleed(enemy, damage);
		if (Random.Int(3) == 0) {
			Ooze ooze = Buff.affect(enemy, Ooze.class);
			if (ooze == null) return damage;
			ooze.set( Ooze.DURATION );
			if (chessUnit != null) ooze.chessSourceSide = chessUnit.side;
			//score loss is on-hit instead of on-attack because it's tied to ooze
			if (enemy == Dungeon.hero && !Dungeon.level.water[enemy.pos]){
				Statistics.questScores[0] -= 50;
			}
		}

		return damage;
	}

	@Override
	public int defenseProc( Char enemy, int damage ) {

		if (chessUnit == null) {
			GameScene.add(Blob.seed(pos, 20, StenchGas.class));
		} else if (chessUnit.kind == ChessUnit.KIND_FETID_RAT && isChessOpponent(enemy)) {
			int magic = chessUnit.kit.stats(chessUnit, this, false).magicBonus();
			GameScene.add(StenchGas.seedChess(this, chessGasDamage(magic)));
		}

		return super.defenseProc(enemy, damage);
	}

	@Override
	public void die( Object cause ) {
		super.die( cause );

		if (chessUnit == null) Ghost.Quest.process();
	}

	protected class Wandering extends Mob.Wandering{
		@Override
		protected int randomDestination() {
			//of two potential wander positions, picks the one closest to the hero
			int pos1 = super.randomDestination();
			int pos2 = super.randomDestination();
			PathFinder.buildDistanceMap(Dungeon.hero.pos, Dungeon.level.passable);
			if (PathFinder.distance[pos2] < PathFinder.distance[pos1]){
				return pos2;
			} else {
				return pos1;
			}
		}
	}
	
	{
		immunities.add( StenchGas.class );
	}
}
