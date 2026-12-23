package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;

/** Temporary health shared by the home defense and raid combat rules. */
public final class HomeRonin {
	private static final float RANGE = 1.5f * DungeonTilemap.SIZE;
	private static final int LIMIT = 12;
	private float health, elapsed;
	private boolean nearAlly;

	public static boolean nearby( float dx, float dy ){
		return dx * dx + dy * dy <= RANGE * RANGE;
	}

	public void update( float dt, boolean nearAlly ){
		if (this.nearAlly != nearAlly){
			this.nearAlly = nearAlly;
			elapsed = 0f;
		}
		float interval = nearAlly ? 3f : 1f;
		elapsed += dt;
		int steps = (int)(elapsed / interval);
		elapsed -= steps * interval;
		health = nearAlly ? Math.max( 0f, health - steps ) : Math.min( LIMIT, health + steps );
		if (nearAlly ? health == 0f : health == LIMIT) elapsed = 0f;
	}

	public float absorb( float damage ){
		float absorbed = Math.min( health, damage );
		health -= absorbed;
		return damage - absorbed;
	}

	public int amount(){ return (int)Math.ceil( health ); }

	public void clear(){ health = elapsed = 0f; nearAlly = false; }
}
