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

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;

public class Terror extends FlavourBuff {

	public int object = 0;

	private static final String OBJECT    = "object";

	public static final float DURATION = 20f;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	@Override
	public boolean attachTo( Char target ) {
		//悟心之拳·无心：免疫恐惧（2026-11-19）
		if (target instanceof Hero
				&& com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.heroHasWuxin((Hero) target)) {
			return false;
		}
		if (super.attachTo( target )) {
			//与麻痹同级：计入硬控触发（狂徒之心等）
			BerserkerHeartRegen.tryHardCcTrigger( target );
			return true;
		}
		return false;
	}

	/**
	 * 玩家恐惧回合：自动向远离最近敌人的方向移动一格，并消耗本回合。
	 * 由 Hero.act 在麻痹检查之后调用；返回 true 表示已接管本回合。
	 */
	public static boolean heroFleeTurn( Hero hero ) {
		if (hero == null || Dungeon.level == null) return false;

		Char nearest = null;
		int nearestDist = Integer.MAX_VALUE;
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == null || !m.isAlive() || m.alignment != Char.Alignment.ENEMY) continue;
			int d = Dungeon.level.distance( hero.pos, m.pos );
			if (d < nearestDist) {
				nearestDist = d;
				nearest = m;
			}
		}

		if (nearest != null) {
			int bestCell = -1;
			int bestDist = nearestDist;
			for (int off : PathFinder.NEIGHBOURS8) {
				int cell = hero.pos + off;
				if (cell < 0 || cell >= Dungeon.level.length()) continue;
				if (!Dungeon.level.passable[cell] || Dungeon.level.solid[cell]) continue;
				if (Dungeon.level.pit[cell] && !hero.flying) continue;
				if (Dungeon.level.map[cell] == Terrain.DOOR
						|| Dungeon.level.map[cell] == Terrain.OPEN_DOOR
						|| Dungeon.level.map[cell] == Terrain.LOCKED_DOOR
						|| Dungeon.level.map[cell] == Terrain.CRYSTAL_DOOR
						|| Dungeon.level.map[cell] == Terrain.SECRET_DOOR) continue;
				if (Actor.findChar( cell ) != null) continue;
				int d = Dungeon.level.distance( cell, nearest.pos );
				if (d > bestDist) {
					bestDist = d;
					bestCell = cell;
				}
			}
			if (bestCell >= 0) {
				int oldPos = hero.pos;
				hero.move( bestCell, true );
				if (hero.pos != oldPos) {
					if (hero.sprite != null) {
						hero.sprite.move( oldPos, hero.pos );
					}
					Dungeon.level.occupyCell( hero );
				}
				Dungeon.observe();
			}
		}

		if (hero.isAlive()) {
			//固定消耗 1 回合并交出执行权，避免被 0 耗时/免消耗机制变成同回合无限循环。
			hero.busy();
			hero.spend( Actor.TICK );
			hero.next();
		}
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(OBJECT, object);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		object = bundle.getInt( OBJECT );
	}

	@Override
	public int icon() {
		return BuffIndicator.TERROR;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - visualcooldown()) / DURATION);
	}

	public boolean ignoreNextHit = false;

	public void recover() {
		if (ignoreNextHit){
			ignoreNextHit = false;
			return;
		}
		spend(-5f);
		if (cooldown() <= 0){
			detach();
		}
	}
}
