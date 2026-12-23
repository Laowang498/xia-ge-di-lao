package com.shatteredpixel.shatteredpixeldungeon.home;

import java.util.ArrayList;

/** Uses one grid for both teams so separation only checks nearby units. */
public final class HomeCrowd {
	private static final int SIZE = 64;
	private static final float CELL = 16f;
	private static final float GAP = 8f;

	public interface Body {
		float centerX();
		float centerY();
		boolean crowdActive();
		boolean crowdAirborne();
		void crowdShift( float dx, float dy );
	}

	private final ArrayList<ArrayList<Body>> buckets = new ArrayList<>( SIZE * SIZE );
	private final int[] occupied = new int[SIZE * SIZE];
	private int count;
	private float maxShift;

	public HomeCrowd(){
		for (int i = 0; i < SIZE * SIZE; i++) buckets.add( null );
	}

	public void begin( float dt ){
		for (int i = 0; i < count; i++) buckets.get( occupied[i] ).clear();
		count = 0;
		maxShift = 30f * Math.min( dt, 0.1f );
	}

	public void add( Body unit ){
		if (!unit.crowdActive()) return;
		int x = cell( unit.centerX() ), y = cell( unit.centerY() );
		for (int row = Math.max( 0, y - 1 ); row <= Math.min( SIZE - 1, y + 1 ); row++){
			for (int col = Math.max( 0, x - 1 ); col <= Math.min( SIZE - 1, x + 1 ); col++){
				ArrayList<Body> neighbours = buckets.get( row * SIZE + col );
				if (neighbours == null) continue;
				for (Body other : neighbours) separate( unit, other );
			}
		}
		int key = cell( unit.centerY() ) * SIZE + cell( unit.centerX() );
		ArrayList<Body> bucket = buckets.get( key );
		if (bucket == null){
			bucket = new ArrayList<>( 4 );
			buckets.set( key, bucket );
		}
		if (bucket.isEmpty()) occupied[count++] = key;
		bucket.add( unit );
	}

	private static int cell( float position ){
		return Math.max( 0, Math.min( SIZE - 1, (int)(position / CELL) ) );
	}

	private void separate( Body unit, Body other ){
		if (unit.crowdAirborne() != other.crowdAirborne()) return;
		float dx = unit.centerX() - other.centerX(), dy = unit.centerY() - other.centerY();
		float squared = dx * dx + dy * dy;
		if (squared >= GAP * GAP) return;
		float dist = (float)Math.sqrt( squared );
		float shift = Math.min( maxShift, (GAP - dist) * 0.5f );
		float sx = dist == 0f ? shift : dx * shift / dist;
		float sy = dist == 0f ? 0f : dy * shift / dist;
		unit.crowdShift( sx, sy );
		other.crowdShift( -sx, -sy );
	}
}
