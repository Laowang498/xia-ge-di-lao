package com.shatteredpixel.shatteredpixeldungeon.home;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.function.BiPredicate;

/** Shared capacity and reinforcement pacing for local and snapshot battles. */
public final class HomeGarrison {

	private HomeGarrison(){}

	public static int capacity( HomeBuilding building ){
		if (building.type == HomeBuilding.Type.BARRACKS) return 10;
		if (building.type == HomeBuilding.Type.CAMP) return 20;
		return 0;
	}

	public static boolean available( HomeBuilding building ){
		return building != null && capacity( building ) > 0 && building.operational();
	}

	/** Visit the tiles immediately surrounding the footprint, closest to the origin first. */
	public static int[] exit( HomeBuilding building, float fromX, float fromY, BiPredicate<Integer, Integer> free ){
		int[] best = null;
		float nearest = Float.MAX_VALUE;
		for (int y = building.y - 1; y <= building.y + building.h; y++){
			for (int x = building.x - 1; x <= building.x + building.w; x++){
				if (x >= building.x && x < building.x + building.w && y >= building.y && y < building.y + building.h) continue;
				float dx = x * 16f + 8f - fromX;
				float dy = y * 16f + 8f - fromY;
				float distance = dx * dx + dy * dy;
				if (distance < nearest && free.test( x, y )){
					nearest = distance;
					best = new int[]{x, y};
				}
			}
		}
		return best;
	}

	/** FIFO within a building, round-robin across buildings, with a single battle clock. */
	public static final class Muster<K, V> {
		private final LinkedHashMap<K, ArrayDeque<V>> queues = new LinkedHashMap<>();
		private final ArrayDeque<K> rotation = new ArrayDeque<>();
		private float remaining = 1f;

		public void add( K building, V unit ){
			ArrayDeque<V> queue = queues.get( building );
			if (queue == null){
				queue = new ArrayDeque<>();
				queues.put( building, queue );
				rotation.addLast( building );
			}
			queue.addLast( unit );
		}

		public boolean advance( float dt, BiPredicate<K, V> release ){
			remaining -= dt;
			if (remaining > 0.00001f) return false;
			remaining = 0f;
			for (int attempts = rotation.size(); attempts > 0; attempts--){
				K building = rotation.removeFirst();
				ArrayDeque<V> queue = queues.get( building );
				boolean released = release.test( building, queue.getFirst() );
				if (released) queue.removeFirst();
				if (queue.isEmpty()) queues.remove( building );
				else rotation.addLast( building );
				if (released){
					remaining = 1f;
					return true;
				}
			}
			// A blocked exit is checked periodically without running a search every frame.
			if (!queues.isEmpty()) remaining = 0.25f;
			return false;
		}
	}
}
