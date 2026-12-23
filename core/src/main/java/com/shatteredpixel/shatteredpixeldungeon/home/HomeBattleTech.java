package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Random;

import java.util.EnumSet;

/** A side's completed research at the start of a battle. */
public final class HomeBattleTech {
	private final EnumSet<HomeTechnology> technologies;

	public HomeBattleTech( EnumSet<HomeTechnology> technologies ){
		this.technologies = technologies.clone();
	}

	public boolean has( HomeTechnology technology ){ return technologies.contains( technology ); }

	public int buildingHp( HomeBuilding building ){
		int hp = building.defenseHp();
		if (building.tower() && has( HomeTechnology.TOWER_HEALTH )) hp += 20;
		if (building.type == HomeBuilding.Type.WALL && has( HomeTechnology.COMPOSITES )) hp += 20;
		return hp;
	}

	public float buildingDefense( HomeBuilding building ){
		return building.defenseRate() + (building.type == HomeBuilding.Type.WALL && has( HomeTechnology.COMPOSITES ) ? 0.05f : 0f);
	}

	public float cannonRange( float original ){
		return original + (has( HomeTechnology.RIFLING ) ? 0.5f * DungeonTilemap.SIZE : 0f);
	}

	public int archerDamage( int damage ){
		return has( HomeTechnology.PRECISION ) && Random.Float() < 0.05f ? Math.round( damage * 1.5f ) : damage;
	}

	public int bonusHp( HomeTroop troop, int level, boolean lastHero, boolean warrior ){
		int hp = troop.infantry() && has( HomeTechnology.INFANTRY_HEALTH ) ? 5 : 0;
		if (troop.infantry() && has( HomeTechnology.TOUGH_HIDE )) hp += Math.round( troop.effHp( level ) * 0.1f );
		return hp + (lastHero ? 20 : warrior ? 12 : 0);
	}

	public int rollDamage( HomeTroop troop, int level, boolean lastHero, boolean warrior ){
		int min = troop.effMinDamage( level ) + (lastHero ? 5 : warrior ? 2 : 0);
		int max = troop.effMaxDamage( level ) + (lastHero ? 6 : warrior ? 4 : 0);
		if (troop.infantry() && has( HomeTechnology.FORGING )) max++;
		return Random.IntRange( min, max );
	}

	public int flatReduction( HomeTroop troop, boolean warrior, float hp, float maxHp ){
		int reduction = troop.infantry() && has( HomeTechnology.FORGING ) ? 1 : 0;
		if (warrior && maxHp > 0f) reduction += (int)(5f * Math.max( 0f, maxHp - hp ) / maxHp);
		return reduction;
	}

	public boolean lastHero( int infantryAlive ){
		return has( HomeTechnology.LAST_HERO ) && infantryAlive > 0 && infantryAlive < 5;
	}

	public static float speedMultiplier( boolean lastHero, boolean warrior ){
		return lastHero ? 1.25f : warrior ? 1.5f : 1f;
	}

	public static final class MagicTower {
		private Object previousTarget;
		private int focus;
		private float convergence = 1f;
		private boolean started;

		public float attack( HomeBattleTech tech, Object target, float battleSeconds ){
			if (tech.has( HomeTechnology.CONVERGENCE )){
				if (!started) convergence = battleSeconds >= 20f ? 1.15f : 1f;
				started = true;
				return convergence;
			}
			if (!tech.has( HomeTechnology.FOCUS )) return 1f;
			focus = previousTarget == target ? Math.min( 4, focus + 1 ) : 0;
			previousTarget = target;
			return 1f + 0.05f * focus;
		}
	}
}
