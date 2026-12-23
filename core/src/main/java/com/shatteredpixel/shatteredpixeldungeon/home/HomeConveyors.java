package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Bundle;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Ground transport. Each belt owns its cargo until the next belt or warehouse accepts it. */
public final class HomeConveyors {

	private static final int SIZE = HomeData.MAP_TILES;
	private static final int[] COST = {5, 5, 0, 0, 2, 0};
	private static final int[][] UPGRADES = {{5, 5, 0, 0, 3, 5}, {10, 10, 0, 0, 3, 8}};
	private static final long[] TRAVEL_MS = {1000, 741, 606};
	private static final long REPAIR_MS = 60_000;
	private static final String KEY = "home_conveyors";

	public enum Direction {
		NORTH(0, -1), EAST(1, 0), SOUTH(0, 1), WEST(-1, 0);
		public final int dx, dy;
		Direction( int dx, int dy ){ this.dx = dx; this.dy = dy; }
	}

	public enum Result { OK, INVALID, OCCUPIED, LEVEL, MATERIALS, LOADED, LOOP }

	public static final class Belt {
		public final int x, y;
		private Direction direction;
		private Direction alternate;
		private Direction entry;
		private Direction source;
		private HomeMine.Resource filter;
		private HomeMine.Resource cargo;
		private Store origin;
		private int level = 1, amount;
		private long readyAt, repairAt;
		private boolean damaged;

		private Belt( int x, int y, Direction direction ){
			this.x = x;
			this.y = y;
			this.direction = direction;
		}

		public Direction direction(){ return direction; }
		public Direction alternate(){ return alternate; }
		public Direction entry(){ return entry; }
		public HomeMine.Resource cargo(){ return cargo; }
		public Direction source(){ return source; }
		public HomeMine.Resource filter(){ return filter; }
		public int level(){ return level; }
		public int amount(){ return amount; }
		public int capacity(){ return 10 * level; }
		public boolean damaged(){ return damaged; }
		public boolean repairing(){ return repairAt > 0; }

		public float progress( long now ){
			return Math.max( 0f, Math.min( 1f, 1f - (readyAt - now) / (float)TRAVEL_MS[level - 1] ) );
		}

		private void receive( HomeMine.Resource resource, Store from, Direction side, int count, long at ){
			if (amount == 0){
				cargo = resource;
				origin = from;
				entry = side;
				readyAt = at + TRAVEL_MS[level - 1];
			}
			amount += count;
		}

		private void send( int count ){
			amount -= count;
			if (amount == 0){
				cargo = null;
				origin = null;
				readyAt = 0;
			}
		}
	}

	public static final class Upgrade {
		private final List<Belt> belts = new ArrayList<>();
		public final int[] cost = new int[6];
		public int count(){ return belts.size(); }
	}

	public static final class Transfer {
		public int toHome, toMine;
		public boolean changed;
	}

	private enum Store {
		HOME, MINE;
		int withdraw( HomeMine.Resource resource, int count ){
			return this == HOME ? HomeData.withdrawForBelt( resource.key, count )
					: HomeData.mine().withdrawForBelt( resource, count );
		}
		int deposit( HomeMine.Resource resource, int count ){
			return this == HOME ? HomeData.gain( resource.key, count ) : HomeData.mine().gainStorage( resource, count );
		}
		int space( HomeMine.Resource resource ){
			return this == HOME ? HomeData.capacity( resource.key ) - HomeData.amount( resource.key )
					: HomeData.mine().capacity( resource ) - HomeData.mine().storageAmount( resource );
		}
		int amount( HomeMine.Resource resource ){
			return this == HOME ? HomeData.amount( resource.key ) : HomeData.mine().storageAmount( resource );
		}
	}

	private final Map<Integer, Belt> belts = new LinkedHashMap<>();
	private long settledAt;
	private boolean raid;
	private int mineX = -1, mineY = -1;
	private int mergeStart;

	// Delivered units are spendable inventory, not a second balance. Only fresh local stock
	// may make the reverse trip automatically. Explicitly selecting a pickup authorizes a return.
	private final int[][] received = new int[Store.values().length][HomeMine.Resource.values().length];

	private int available( Store store, HomeMine.Resource resource ){
		int held = received[store.ordinal()][resource.ordinal()];
		return Math.max( 0, store.amount( resource ) - held );
	}

	void spent( boolean mine, HomeMine.Resource resource, int amount ){
		if (resource == null || amount <= 0) return;
		int[] row = received[(mine ? Store.MINE : Store.HOME).ordinal()];
		int i = resource.ordinal();
		row[i] = Math.max( 0, row[i] - amount );
	}

	private Store source( Belt belt ){
		return belt == null || belt.source == null ? null
				: terminal( belt.x + belt.source.dx, belt.y + belt.source.dy, belt.filter );
	}

	public int pickupStock( Belt belt ){
		Store store = source( belt );
		return store == null ? 0 : store.amount( belt.filter );
	}

	public int pickupAvailable( Belt belt ){
		Store store = source( belt );
		return store == null ? 0 : available( store, belt.filter );
	}

	public Collection<Belt> all(){ return Collections.unmodifiableCollection( belts.values() ); }

	public Belt at( int x, int y ){
		return x < 0 || y < 0 || x >= SIZE || y >= SIZE ? null : belts.get( y * SIZE + x );
	}

	public boolean smallEntrance(){
		return mineX < 0 && HomeData.mine().unlocked();
	}

	public boolean entranceAt( int x, int y ){
		if (mineX < 0) return smallEntrance() && x == HomeMine.HOME_X && y == HomeMine.HOME_Y;
		return x >= mineX && x < mineX + 3 && y >= mineY && y < mineY + 3;
	}

	/** Keep the access cells available for building, but not for random respawns. */
	boolean reservedForTransport( int x, int y ){
		if (at( x, y ) != null || entranceAt( x, y )) return true;
		if (!HomeData.mine().unlocked()) return false;
		int dx = Math.abs( x - entranceCenterX() ), dy = Math.abs( y - entranceCenterY() );
		return (dx == 0 || dy == 0) && dx + dy == (smallEntrance() ? 1 : 2);
	}

	public int entranceCenterX(){ return mineX < 0 ? HomeMine.HOME_X : mineX + 1; }
	public int entranceCenterY(){ return mineY < 0 ? HomeMine.HOME_Y : mineY + 1; }

	/** Leave a buildable tile in front of the center of each side. */
	public boolean findEntrance(){
		if (mineX >= 0 || !HomeData.mine().unlocked()) return false;
		Belt connected = at( HomeMine.HOME_X - 1, HomeMine.HOME_Y );
		if (connected != null && (connected.source == Direction.EAST || connected.direction == Direction.EAST
				|| connected.alternate == Direction.EAST)) return false;
		for (int offset = 0; offset < SIZE; offset++){
			int y = HomeMine.HOME_Y - 1 + (offset % 2 == 0 ? offset / 2 : -(offset + 1) / 2);
			for (int x = SIZE - 5; x >= Math.max( 2, SIZE - 13 ); x--){
				if (placeEntrance( x, y )) return true;
			}
		}
		return false;
	}

	private boolean placeEntrance( int x, int y ){
		for (int dy = 0; dy < 3; dy++){
			for (int dx = 0; dx < 3; dx++){
				if (!clearGround( x + dx, y + dy )) return false;
			}
		}
		if (!clearGround( x + 1, y - 1 ) || !clearGround( x + 1, y + 3 )
				|| !clearGround( x - 1, y + 1 ) || !clearGround( x + 3, y + 1 )) return false;
		mineX = x;
		mineY = y;
		return true;
	}

	public boolean overlaps( int x, int y, int w, int h ){
		for (int cy = y; cy < y + h; cy++){
			for (int cx = x; cx < x + w; cx++){
				if (at( cx, cy ) != null || entranceAt( cx, cy )) return true;
			}
		}
		return false;
	}

	private boolean clearGround( int x, int y ){
		if (x < 1 || y < 1 || x >= SIZE - 1 || y >= SIZE - 1 || at( x, y ) != null
				|| entranceAt( x, y ) || HomeTerrain.get( x, y ) == HomeTerrain.Ground.WATER
				|| HomeData.nodeAtCell( x, y ) != null
				|| HomeData.chessChestOverlaps( x, y, 1, 1 )) return false;
		for (HomeBuilding b : HomeData.buildings()){
			if (x >= b.x && x < b.x + b.w && y >= b.y && y < b.y + b.h) return false;
		}
		for (HomeFarmPlot plot : HomeData.farmPlots()){
			if (x >= plot.x && x < plot.x + HomeFarmPlot.SIZE && y >= plot.y && y < plot.y + HomeFarmPlot.SIZE) return false;
		}
		return true;
	}

	/** Lay a straight line. Its end keeps the direction of the stroke. */
	public Result place( int x, int y, int endX, int endY, Direction singleDirection ){
		if (raid || x < 1 || y < 1 || endX < 1 || endY < 1
				|| x >= SIZE - 1 || y >= SIZE - 1 || endX >= SIZE - 1 || endY >= SIZE - 1
				|| (x != endX && y != endY)) return Result.INVALID;
		if (HomeData.campLevel() < 5) return Result.LEVEL;
		int dx = Integer.compare( endX, x ), dy = Integer.compare( endY, y );
		int count = 1 + Math.abs( endX - x ) + Math.abs( endY - y );
		Direction direction = singleDirection;
		for (Direction candidate : Direction.values()){
			if (candidate.dx == dx && candidate.dy == dy) direction = candidate;
		}
		if (direction == null) return Result.INVALID;
		for (int i = 0; i < count; i++){
			if (!clearGround( x + i * dx, y + i * dy )) return Result.OCCUPIED;
		}
		int[] cost = new int[COST.length];
		addCost( cost, COST, count );
		if (!HomeData.canAfford( cost )) return Result.MATERIALS;
		List<Belt> placed = new ArrayList<>( count );
		for (int i = 0; i < count; i++){
			int bx = x + i * dx, by = y + i * dy;
			Belt belt = new Belt( bx, by, direction );
			placed.add( belt );
			belts.put( by * SIZE + bx, belt );
		}
		for (Belt belt : placed){
			if (!wouldLoop( belt, direction )) continue;
			for (Belt added : placed) belts.remove( added.y * SIZE + added.x );
			return Result.LOOP;
		}
		HomeData.spend( cost );
		for (Belt belt : placed){
			if (HomeTerrain.get( belt.x, belt.y ) == HomeTerrain.Ground.TALL_GRASS){
				HomeTerrain.set( belt.x, belt.y, HomeTerrain.Ground.LAWN );
			}
		}
		return Result.OK;
	}

	public Result turn( Belt belt, Direction direction ){
		if (!editable( belt ) || belt.damaged || direction == null || direction == belt.source) return Result.INVALID;
		if (wouldLoop( belt, direction )) return Result.LOOP;
		belt.direction = direction;
		if (belt.alternate == direction) belt.alternate = null;
		return Result.OK;
	}

	public Result alternate( Belt belt, Direction direction ){
		if (!editable( belt ) || belt.damaged || direction == belt.direction
				|| (direction != null && direction == belt.source)) return Result.INVALID;
		if (direction != null && wouldLoop( belt, direction )) return Result.LOOP;
		belt.alternate = direction;
		return Result.OK;
	}

	public boolean intakeAvailable( Belt belt, Direction side, HomeMine.Resource resource ){
		return side != null && belt != null && side != belt.direction && side != belt.alternate
				&& terminal( belt.x + side.dx, belt.y + side.dy, resource ) != null;
	}

	public Result intake( Belt belt, Direction side, HomeMine.Resource resource ){
		if (!editable( belt ) || belt.damaged || side != null && !intakeAvailable( belt, side, resource )) return Result.INVALID;
		belt.source = side;
		belt.filter = side == null ? null : resource;
		Store from = source( belt );
		if (from != null) received[from.ordinal()][resource.ordinal()] = 0;
		return Result.OK;
	}

	public Result remove( Belt belt ){
		if (!editable( belt )) return Result.INVALID;
		if (belt.amount > 0) return Result.LOADED;
		belts.remove( belt.y * SIZE + belt.x );
		return Result.OK;
	}

	private boolean editable( Belt belt ){
		return !raid && belt != null && at( belt.x, belt.y ) == belt;
	}

	public Upgrade quote( int x, int y, int endX, int endY ){
		Upgrade upgrade = new Upgrade();
		for (Belt belt : belts.values()){
			if (belt.x < Math.min( x, endX ) || belt.x > Math.max( x, endX )
					|| belt.y < Math.min( y, endY ) || belt.y > Math.max( y, endY )
					|| belt.damaged || belt.level >= 3 || HomeData.campLevel() < 5 + belt.level) continue;
			upgrade.belts.add( belt );
			addCost( upgrade.cost, UPGRADES[belt.level - 1], 1 );
		}
		return upgrade;
	}

	public Result upgrade( int x, int y, int endX, int endY ){
		Upgrade upgrade = quote( x, y, endX, endY );
		if (raid || upgrade.count() == 0) return Result.LEVEL;
		if (!HomeData.canAfford( upgrade.cost )) return Result.MATERIALS;
		HomeData.spend( upgrade.cost );
		for (Belt belt : upgrade.belts) belt.level++;
		return Result.OK;
	}

	private static void addCost( int[] total, int[] cost, int count ){
		for (int i = 0; i < total.length; i++) total[i] += cost[i] * count;
	}

	public int[] repairCost( Belt belt ){ return new int[]{0, belt.level * 10, 0, 0, belt.level, 0}; }

	public Result repair( Belt belt, long at ){
		if (!editable( belt ) || !belt.damaged || belt.repairing()) return Result.INVALID;
		int[] cost = repairCost( belt );
		if (!HomeData.canAfford( cost )) return Result.MATERIALS;
		HomeData.spend( cost );
		belt.repairAt = at + REPAIR_MS;
		return Result.OK;
	}

	public boolean blast( float x, float y, float radius ){
		boolean changed = false;
		for (Belt belt : belts.values()){
			float dx = Math.max( 0, Math.abs( belt.x * 16 + 8 - x ) - 8 );
			float dy = Math.max( 0, Math.abs( belt.y * 16 + 8 - y ) - 8 );
			if (!belt.damaged && dx * dx + dy * dy <= radius * radius){
				belt.damaged = true;
				changed = true;
			}
		}
		return changed;
	}

	private Store terminal( int x, int y, HomeMine.Resource resource ){
		if (resource == null) return null;
		if (entranceAt( x, y )) return Store.MINE;
		for (HomeBuilding b : HomeData.buildings()){
			if (x >= b.x && x < b.x + b.w && y >= b.y && y < b.y + b.h && b.operational()
					&& (b.type == HomeBuilding.Type.CAMP || resource.key.equals( b.storageKey() ))) return Store.HOME;
		}
		return null;
	}

	private Store outlet( Belt belt, Direction direction, HomeMine.Resource resource ){
		return terminal( belt.x + direction.dx, belt.y + direction.dy, resource );
	}

	private Belt next( Belt belt, Direction direction ){
		return at( belt.x + direction.dx, belt.y + direction.dy );
	}

	private boolean wouldLoop( Belt source, Direction direction ){
		Belt neighbor = next( source, direction );
		if (neighbor == null) return false;
		ArrayDeque<Belt> pending = new ArrayDeque<>();
		HashSet<Belt> checked = new HashSet<>();
		pending.add( neighbor );
		checked.add( neighbor );
		while (!pending.isEmpty()){
			Belt belt = pending.removeFirst();
			if (belt == source) return true;
			Belt main = next( belt, belt.direction );
			if (main != null && checked.add( main )) pending.addLast( main );
			Belt alternate = belt.alternate == null ? null : next( belt, belt.alternate );
			if (alternate != null && checked.add( alternate )) pending.addLast( alternate );
		}
		return false;
	}

	private boolean reachesWarehouse( Belt start, Direction first, HomeMine.Resource resource, Store origin, boolean open ){
		Belt neighbor = next( start, first );
		if (neighbor == null) return acceptingOutlet( start, first, resource, origin, open );
		if (neighbor.damaged) return false;
		HashSet<Belt> visited = new HashSet<>();
		visited.add( start );
		ArrayDeque<Belt> pending = new ArrayDeque<>();
		pending.add( neighbor );
		visited.add( neighbor );
		while (!pending.isEmpty()){
			Belt belt = pending.removeFirst();
			if (searchOutput( belt, belt.direction, resource, origin, open, visited, pending )
					|| belt.alternate != null && searchOutput( belt, belt.alternate, resource, origin, open, visited, pending )){
				return true;
			}
		}
		return false;
	}

	private boolean searchOutput( Belt belt, Direction direction, HomeMine.Resource resource, Store origin,
			boolean open, HashSet<Belt> visited, ArrayDeque<Belt> pending ){
		Belt next = next( belt, direction );
		if (next == null) return acceptingOutlet( belt, direction, resource, origin, open );
		if (!next.damaged && (!open || next.amount < next.capacity()
				&& (next.cargo == null || next.cargo == resource && next.origin == origin)) && visited.add( next )){
			pending.addLast( next );
		}
		return false;
	}

	private boolean acceptingOutlet( Belt belt, Direction direction, HomeMine.Resource resource, Store origin, boolean open ){
		Store destination = outlet( belt, direction, resource );
		return destination != null && destination != origin && (!open || destination.space( resource ) > 0);
	}

	private boolean accepts( Belt next, Belt from, long at ){
		return !next.damaged && next.amount < next.capacity()
				&& (next.amount == 0 || next.cargo == from.cargo && next.origin == from.origin
				&& next.readyAt == at + TRAVEL_MS[next.level - 1]);
	}

	private boolean usable( Belt belt, Direction direction, long at, boolean open ){
		Belt next = next( belt, direction );
		if (next != null && !accepts( next, belt, at )) return false;
		return reachesWarehouse( belt, direction, belt.cargo, belt.origin, open );
	}

	/** Single routing decision for both the cargo icon and real movement. Null means wait here. */
	public Direction cargoDirection( Belt belt, long at ){
		if (belt == null || belt.damaged || belt.amount == 0) return null;
		if (belt.alternate != null){
			if (usable( belt, belt.direction, at, true )) return belt.direction;
			if (usable( belt, belt.alternate, at, true )) return belt.alternate;
		}
		// Only the main route may queue toward a full warehouse. Never queue on a closed bypass.
		return usable( belt, belt.direction, at, false ) ? belt.direction : null;
	}

	public void pauseForRaid( long at ){
		settle( at );
		raid = true;
	}

	/** Shipments keep their remaining travel time after returning from an attack. */
	public boolean resumeAfterRaid( long at ){
		if (!raid) return false;
		long paused = Math.max( 0, at - settledAt );
		for (Belt belt : belts.values()){
			if (belt.readyAt > settledAt) belt.readyAt += paused;
		}
		settledAt = Math.max( at, settledAt );
		raid = false;
		return true;
	}

	/**
	 * 返回所有处于「有效连通链路」上的完好运输带（供场景绘制呼吸绿色描边）：
	 * 1) 已配置取货口且顺着主/备用方向能到达对侧仓库（家园↔矿洞）的完整路径；
	 * 2) 正在运送货物且能到达目标仓库的路径。
	 */
	public java.util.Set<Belt> connectedBelts(){
		HashSet<Belt> connected = new HashSet<>();
		for (Belt belt : belts.values()){
			if (belt.damaged) continue;
			if (belt.source != null && belt.filter != null){
				Store from = terminal( belt.x + belt.source.dx, belt.y + belt.source.dy, belt.filter );
				if (from != null) collectConnectedRoute( belt, belt.filter, from, connected );
			}
			if (belt.amount > 0 && belt.cargo != null && belt.origin != null){
				collectConnectedRoute( belt, belt.cargo, belt.origin, connected );
			}
		}
		return connected;
	}

	private void collectConnectedRoute( Belt start, HomeMine.Resource resource, Store origin, HashSet<Belt> connected ){
		if (start == null || start.damaged || resource == null || origin == null) return;
		java.util.HashMap<Belt, ArrayList<Belt>> reverse = new java.util.HashMap<>();
		HashSet<Belt> reachable = new HashSet<>();
		ArrayDeque<Belt> forward = new ArrayDeque<>();
		ArrayDeque<Belt> goals = new ArrayDeque<>();
		reachable.add( start );
		forward.add( start );
		while (!forward.isEmpty()){
			Belt cur = forward.removeFirst();
			Direction[] outs = cur.alternate == null
					? new Direction[]{ cur.direction }
					: new Direction[]{ cur.direction, cur.alternate };
			for (Direction dir : outs){
				if (dir == null) continue;
				Belt nxt = next( cur, dir );
				if (nxt == null){
					if (acceptingOutlet( cur, dir, resource, origin, false )){
						goals.addLast( cur );
					}
				} else if (!nxt.damaged){
					reverse.computeIfAbsent( nxt, k -> new ArrayList<>() ).add( cur );
					if (reachable.add( nxt )) forward.addLast( nxt );
				}
			}
		}
		if (goals.isEmpty()) return;
		HashSet<Belt> onRoute = new HashSet<>( goals );
		while (!goals.isEmpty()){
			Belt cur = goals.removeFirst();
			ArrayList<Belt> parents = reverse.get( cur );
			if (parents == null) continue;
			for (Belt p : parents){
				if (onRoute.add( p )) goals.addLast( p );
			}
		}
		connected.addAll( onRoute );
	}

	/** Advance only to a delivery or repair event, so an idle or blocked network can skip ahead. */
	public Transfer settle( long now ){
		Transfer transfer = new Transfer();
		if (raid) return transfer;
		if (now < settledAt){
			//系统时钟回拨保护：重置结算锚点并钳制未来时间，避免运输带永久冻结
			settledAt = Math.max( 0L, now );
			for (Belt belt : belts.values()){
				long maxTravel = TRAVEL_MS[Math.max( 0, Math.min( TRAVEL_MS.length - 1, belt.level - 1 ) )];
				if (belt.readyAt > now + maxTravel) belt.readyAt = now + maxTravel;
				if (belt.repairAt > now + REPAIR_MS) belt.repairAt = now + REPAIR_MS;
			}
			return transfer;
		}
		if (settledAt <= 0 || belts.isEmpty()){
			settledAt = now;
			return transfer;
		}
		List<Belt> ordered = new ArrayList<>( belts.values() );
		List<Belt> sources = new ArrayList<>();
		for (Belt belt : ordered) if (belt.source != null && belt.filter != null) sources.add( belt );
		// A warehouse may ship its opening stock. Deliveries in this pass cannot
		// feed a reverse route indefinitely during a long offline settlement.
		HomeMine.Resource[] resources = HomeMine.Resource.values();
		Store[] stores = Store.values();
		int[][] available = new int[stores.length][resources.length];
		for (Store store : stores){
			for (HomeMine.Resource resource : resources){
				available[store.ordinal()][resource.ordinal()] = available( store, resource );
			}
		}
		long cursor = settledAt;
		while (cursor <= now){
			long nextEvent = Long.MAX_VALUE;
			for (Belt belt : ordered){
				if (belt.repairAt > 0 && belt.repairAt <= cursor){
					belt.repairAt = 0;
					belt.damaged = false;
					transfer.changed = true;
				}
				if (belt.repairAt > cursor) nextEvent = Math.min( nextEvent, belt.repairAt );
			}
			boolean advanced, movedAtEvent = false;
			do {
				advanced = false;
				for (int i = 0; i < ordered.size(); i++){
					Belt belt = ordered.get( (mergeStart + i) % ordered.size() );
					if (belt.amount == 0 || belt.damaged) continue;
					if (belt.readyAt > cursor){
						nextEvent = Math.min( nextEvent, belt.readyAt );
						continue;
					}
					advanced |= move( belt, cursor, transfer ) > 0;
				}
				for (Belt belt : sources){
					if (belt.amount > 0 || belt.damaged) continue;
					Store from = terminal( belt.x + belt.source.dx, belt.y + belt.source.dy, belt.filter );
					if (from == null) continue;
					int[] stock = available[from.ordinal()];
					int resource = belt.filter.ordinal();
					int request = Math.min( belt.capacity(), stock[resource] );
					if (request == 0 || !reachesWarehouse( belt, belt.direction, belt.filter, from, false )
							&& (belt.alternate == null || !reachesWarehouse( belt, belt.alternate, belt.filter, from, false ))) continue;
					int count = from.withdraw( belt.filter, request );
					if (count == 0) continue;
					stock[resource] -= count;
					belt.receive( belt.filter, from, belt.source, count, cursor );
					advanced = true;
				}
				movedAtEvent |= advanced;
			} while (advanced);
			transfer.changed |= movedAtEvent;
			if (movedAtEvent) mergeStart = (mergeStart + 1) % ordered.size();
			if (nextEvent == Long.MAX_VALUE || nextEvent > now) break;
			cursor = nextEvent;
		}
		settledAt = now;
		return transfer;
	}

	private int move( Belt belt, long at, Transfer transfer ){
		Direction direction = cargoDirection( belt, at );
		if (direction == null) return 0;
		Belt next = next( belt, direction );
		int moved;
		if (next != null){
			Direction entry = Direction.values()[(direction.ordinal() + 2) % 4];
			if (next.amount == 0 && entry == next.entry && hasWaitingInput( next, entry, at )) return 0;
			moved = Math.min( belt.amount, next.capacity() - next.amount );
			if (moved == 0) return 0;
			next.receive( belt.cargo, belt.origin, entry, moved, at );
		} else {
			Store to = outlet( belt, direction, belt.cargo );
			moved = to.deposit( belt.cargo, belt.amount );
			received[to.ordinal()][belt.cargo.ordinal()] += moved;
			if (to == Store.HOME) transfer.toHome += moved;
			else transfer.toMine += moved;
		}
		belt.send( moved );
		return moved;
	}

	private boolean hasWaitingInput( Belt receiving, Direction lastInput, long at ){
		for (Direction side : Direction.values()){
			if (side == lastInput) continue;
			Belt other = next( receiving, side );
			if (other != null && !other.damaged && other.amount > 0 && other.readyAt <= at){
				Direction output = cargoDirection( other, at );
				if (output != null && next( other, output ) == receiving) return true;
			}
		}
		return false;
	}

	void save( Bundle root ){
		Bundle state = new Bundle();
		state.put( "settled_at", settledAt );
		state.put( "raid", raid );
		state.put( "mine_x", mineX );
		state.put( "mine_y", mineY );
		state.put( "merge_start", mergeStart );
		state.put( "count", belts.size() );
		for (Store store : Store.values()){
			state.put( "received_" + store.name(), received[store.ordinal()].clone() );
		}
		int i = 0;
		for (Belt belt : belts.values()){
			Bundle entry = new Bundle();
			entry.put( "x", belt.x );
			entry.put( "y", belt.y );
			entry.put( "direction", belt.direction.ordinal() );
			entry.put( "alternate", belt.alternate == null ? -1 : belt.alternate.ordinal() );
			entry.put( "entry", belt.entry == null ? -1 : belt.entry.ordinal() );
			entry.put( "origin", belt.origin == null ? -1 : belt.origin.ordinal() );
			entry.put( "level", belt.level );
			entry.put( "amount", belt.amount );
			entry.put( "ready", belt.readyAt );
			entry.put( "damaged", belt.damaged );
			entry.put( "repair_at", belt.repairAt );
			if (belt.cargo != null) entry.put( "cargo", belt.cargo.key );
			if (belt.source != null && belt.filter != null){
				entry.put( "source", belt.source.ordinal() );
				entry.put( "filter", belt.filter.key );
			}
			state.put( "belt_" + i++, entry );
		}
		root.put( KEY, state );
	}

	void load( Bundle root ){
		if (!root.contains( KEY )) return;
		Bundle state = root.getBundle( KEY );
		settledAt = Math.max( 0, state.getLong( "settled_at" ) );
		for (Store store : Store.values()){
			String key = "received_" + store.name();
			if (!state.contains( key )) continue;
			int[] saved = state.getIntArray( key );
			for (HomeMine.Resource resource : HomeMine.Resource.values()){
				int i = resource.ordinal();
				if (i < saved.length) received[store.ordinal()][i] = Math.max( 0, Math.min( saved[i], store.amount( resource ) ) );
			}
		}
		raid = state.getBoolean( "raid" );
		int x = state.getInt( "mine_x" ), y = state.getInt( "mine_y" );
		if (x >= 2 && x <= SIZE - 5 && y >= 2 && y <= SIZE - 5){
			mineX = x;
			mineY = y;
		}
		mergeStart = Math.max( 0, state.getInt( "merge_start" ) ) % (SIZE * SIZE);
		Direction[] directions = Direction.values();
		int count = Math.min( state.getInt( "count" ), SIZE * SIZE );
		for (int i = 0; i < count; i++){
			Bundle entry = state.getBundle( "belt_" + i );
			x = entry.getInt( "x" );
			y = entry.getInt( "y" );
			int out = entry.getInt( "direction" );
			if (x < 1 || y < 1 || x >= SIZE - 1 || y >= SIZE - 1 || out < 0 || out >= directions.length) continue;
			Belt belt = new Belt( x, y, directions[out] );
			int alternate = entry.getInt( "alternate" ), input = entry.getInt( "entry" ), origin = entry.getInt( "origin" );
			if (entry.contains( "alternate" ) && alternate >= 0 && alternate < directions.length && alternate != out){
				belt.alternate = directions[alternate];
			}
			if (entry.contains( "entry" ) && input >= 0 && input < directions.length) belt.entry = directions[input];
			if (entry.contains( "origin" ) && origin >= 0 && origin < Store.values().length) belt.origin = Store.values()[origin];
			belt.level = Math.max( 1, Math.min( 3, entry.getInt( "level" ) ) );
			belt.cargo = HomeMine.Resource.byKey( entry.getString( "cargo" ) );
			belt.amount = belt.cargo == null ? 0 : Math.max( 0, Math.min( belt.capacity(), entry.getInt( "amount" ) ) );
			belt.readyAt = Math.max( 0, entry.getLong( "ready" ) );
			belt.repairAt = Math.max( 0, entry.getLong( "repair_at" ) );
			belt.damaged = entry.getBoolean( "damaged" );
			int source = entry.getInt( "source" );
			belt.filter = HomeMine.Resource.byKey( entry.getString( "filter" ) );
			if (belt.filter != null && source >= 0 && source < directions.length) belt.source = directions[source];
			belts.put( y * SIZE + x, belt );
		}
	}
}

