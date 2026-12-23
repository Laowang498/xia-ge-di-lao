package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.Point;

import java.util.function.BiPredicate;

/** Battle-only lifetime and placement rules for a fly's copy. */
public final class HomeFlySplit {

	private static final int[][] NEIGHBORS = {
			{0, -1}, {-1, 0}, {1, 0}, {0, 1}, {-1, -1}, {1, -1}, {-1, 1}, {1, 1}
	};
	private double elapsed;
	private int decayTicks;

	public int decayDamage( float dt ){
		elapsed += dt;
		int ticks = (int)Math.max( 0, Math.floor( elapsed - 8d + 1e-6 ) );
		int damage = ticks - decayTicks;
		decayTicks = ticks;
		return damage;
	}

	public static int attackDamage( int damage ){
		return Math.round( damage * 0.25f );
	}

	public static Point freeNeighbor( float x, float y, int tiles, BiPredicate<Integer, Integer> occupied ){
		int cx = (int)(x / DungeonTilemap.SIZE), cy = (int)(y / DungeonTilemap.SIZE);
		for (int[] offset : NEIGHBORS){
			int tx = cx + offset[0], ty = cy + offset[1];
			if (tx >= 0 && tx < tiles && ty >= 0 && ty < tiles && !occupied.test( tx, ty )){
				return new Point( tx, ty );
			}
		}
		return null;
	}
}
