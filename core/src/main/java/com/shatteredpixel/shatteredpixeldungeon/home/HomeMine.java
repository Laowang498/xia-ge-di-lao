package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.utils.Bundle;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Saved state for the first floor of the home mine. Positions are separate from the home map. */
public final class HomeMine {
	public static final int SIZE = 30;
	public static final int EXIT_X = 1, EXIT_Y = SIZE / 2;
	public static final int HOME_X = HomeData.MAP_TILES - 1, HOME_Y = HomeData.MAP_TILES / 2;
	public static final int MONSTER_LEVEL = 1;
	public static final Set<HomeBuilding.Type> BUILDABLE = Collections.unmodifiableSet( EnumSet.of(
			HomeBuilding.Type.MINE, HomeBuilding.Type.WALL, HomeBuilding.Type.TOWER,
			HomeBuilding.Type.ARCHER_TOWER, HomeBuilding.Type.SPEAR_TOWER,
			HomeBuilding.Type.CRYSTAL_TOWER, HomeBuilding.Type.CANNON_TOWER,
			HomeBuilding.Type.WOOD_STORAGE, HomeBuilding.Type.STONE_STORAGE,
			HomeBuilding.Type.FOOD_STORAGE ) );
	private static final int CELLS = SIZE * SIZE;
	private static final long WORK_CYCLE_MS = 5_000L;

	public enum OreType {
		STONE( "stone", 100 ), GOLD( "gold", 100 ), IRON( "iron", 4 );

		public final String resource;
		public final int capacity;
		OreType( String resource, int capacity ){
			this.resource = resource;
			this.capacity = capacity;
		}
	}

	/** 矿洞点（楼梯仓库）默认自带木材初始存量（2026-12-10）。 */
	public static final int DEFAULT_WOOD_STOCK = 300;

	/** 矿洞独立仓库资源；顺序与楼梯仓库面板一致。 */
	public enum Resource {
		STONE( "stone", 500 ), WOOD( "wood", DEFAULT_WOOD_STOCK ), GOLD( "gold", 100 ),
		IRON( "iron", 100 ), FOOD( "food", 200 );

		public final String key;
		public final int baseCapacity;
		Resource( String key, int baseCapacity ){
			this.key = key;
			this.baseCapacity = baseCapacity;
		}

		public static Resource byKey( String key ){
			for (Resource resource : values()) if (resource.key.equals( key )) return resource;
			return null;
		}
	}

	/** 巨型史莱姆掉落在地上的食物堆。 */
	public static final class FoodDrop {
		public final int index;
		public float x, y;
		public int amount;

		private FoodDrop( int index, float x, float y, int amount ){
			this.index = index;
			this.x = x;
			this.y = y;
			this.amount = amount;
		}
	}

	public static final class Ore {
		public final int cell;
		public final OreType type;
		public int remaining;

		private Ore( int cell, OreType type, int remaining ){
			this.cell = cell;
			this.type = type;
			this.remaining = remaining;
		}
	}

	public static final class Monster {
		public final int index;
		public final HomeMonsterDef type;
		public float x, y, hp;
		public boolean awake;

		private Monster( int index, HomeMonsterDef type, int cell ){
			this.index = index;
			this.type = type;
			x = center( cell % SIZE );
			y = center( cell / SIZE );
			hp = type.hpAtLevel( MONSTER_LEVEL );
		}
	}

	public static final class Explorer {
		public final long id;
		public float x, y, hp;
		/** 身上携带的食物；每单位最多携带一堆。 */
		public int carriedFood;
		private Explorer( HomeData.TroopUnit troop, int cell ){
			id = troop.id;
			x = center( cell % SIZE );
			y = center( cell / SIZE );
			hp = troop.troop.effHp( troop.level );
		}
	}

	public static final class MineBuilding {
		public final HomeBuilding data;
		public int hp = -1;
		private int assignedOre = -1;
		private long workAt;

		private MineBuilding( HomeBuilding data ){
			this.data = data;
		}

		public int assignedOre(){ return assignedOre; }
	}

	public enum Placement { OK, BLOCKED, OUT_OF_RANGE, NO_RESOURCES, LIMIT_REACHED }

	private final boolean[] walls = new boolean[CELLS];
	private final boolean[] explored = new boolean[CELLS];
	private final boolean[] visible = new boolean[CELLS];
	private final ArrayList<Ore> ores = new ArrayList<>();
	private final ArrayList<Monster> monsters = new ArrayList<>();
	private final ArrayList<Explorer> explorers = new ArrayList<>();
	private final ArrayList<MineBuilding> buildings = new ArrayList<>();
	private final int[] storage = new int[Resource.values().length];
	private final ArrayList<FoodDrop> foodDrops = new ArrayList<>();
	private int nextFoodDropIndex = 1;
	private boolean unlocked, expedition, defaultWoodGranted;
	private int seed;

	public boolean unlocked(){ return unlocked; }
	public boolean expedition(){ return expedition; }
	public List<Ore> ores(){ return Collections.unmodifiableList( ores ); }
	public List<Monster> monsters(){ return Collections.unmodifiableList( monsters ); }
	public List<Explorer> explorers(){ return Collections.unmodifiableList( explorers ); }
	public List<MineBuilding> buildings(){ return Collections.unmodifiableList( buildings ); }
	public List<FoodDrop> foodDrops(){ return Collections.unmodifiableList( foodDrops ); }

	/** 矿洞仓库当前余量。 */
	public int storageAmount( Resource resource ){
		return resource == null ? 0 : storage[resource.ordinal()];
	}

	public int loseStorage( Resource resource, int amount ){
		int removed = withdrawForBelt( resource, amount );
		if (removed > 0 && this == HomeData.mine()) HomeData.conveyors().spent( true, resource, removed );
		return removed;
	}

	int withdrawForBelt( Resource resource, int amount ){
		if (resource == null || amount <= 0) return 0;
		int removed = Math.min( amount, storage[resource.ordinal()] );
		storage[resource.ordinal()] -= removed;
		return removed;
	}

	/** 矿洞仓库容量 = 楼梯基础容量 + 已完工存储建筑加成。 */
	public int capacity( Resource resource ){
		if (resource == null) return 0;
		int cap = resource.baseCapacity;
		for (MineBuilding building : buildings){
			HomeBuilding data = building.data;
			if (data == null || !data.storage() || !resource.key.equals( data.storageKey() )) continue;
			cap += data.storageBonus();
		}
		return cap;
	}

	/** 入仓；返回实际入库数量。 */
	public int gainStorage( Resource resource, int amount ){
		if (resource == null || amount <= 0) return 0;
		int space = Math.max( 0, capacity( resource ) - storage[resource.ordinal()] );
		int add = Math.min( amount, space );
		if (add <= 0) return 0;
		storage[resource.ordinal()] += add;
		return add;
	}

	/** 在指定位置生成一堆地面食物。 */
	public FoodDrop addFoodDrop( float x, float y, int amount ){
		if (amount <= 0) return null;
		float cx = Math.max( 8f, Math.min( SIZE * 16f - 8f, x ) );
		float cy = Math.max( 8f, Math.min( SIZE * 16f - 8f, y ) );
		FoodDrop drop = new FoodDrop( nextFoodDropIndex++, cx, cy, amount );
		foodDrops.add( drop );
		return drop;
	}

	/** 单位拾取脚下的食物堆；身上已有食物时不拾取。返回拾取数量。 */
	public int pickupFood( Explorer explorer, float x, float y ){
		if (explorer == null || explorer.carriedFood > 0) return 0;
		FoodDrop nearest = null;
		float best = 12f * 12f;
		for (FoodDrop drop : foodDrops){
			float dx = drop.x - x, dy = drop.y - y;
			float d2 = dx * dx + dy * dy;
			if (d2 <= best){
				best = d2;
				nearest = drop;
			}
		}
		if (nearest == null) return 0;
		int amount = nearest.amount;
		explorer.carriedFood = amount;
		foodDrops.remove( nearest );
		return amount;
	}

	/** 在楼梯口把携带食物入库；返回实际入库数量。 */
	public int depositFood( Explorer explorer, float x, float y ){
		if (explorer == null || explorer.carriedFood <= 0) return 0;
		float sx = center( EXIT_X ), sy = center( EXIT_Y );
		if (Math.hypot( x - sx, y - sy ) > 14f) return 0;
		int accepted = gainStorage( Resource.FOOD, explorer.carriedFood );
		explorer.carriedFood -= accepted;
		return accepted;
	}

	/** 离开矿洞时把探索队身上食物集中到楼梯口；仓库满则掉在楼梯格。 */
	public void collectCarriedAtStairs(){
		float sx = center( EXIT_X ), sy = center( EXIT_Y );
		for (Explorer explorer : explorers){
			if (explorer.carriedFood <= 0) continue;
			int accepted = gainStorage( Resource.FOOD, explorer.carriedFood );
			explorer.carriedFood -= accepted;
			if (explorer.carriedFood > 0){
				addFoodDrop( sx, sy, explorer.carriedFood );
				explorer.carriedFood = 0;
			}
		}
	}

	/** 单位阵亡时把携带食物掉在阵亡位置。 */
	public void dropCarriedFood( Explorer explorer, float x, float y ){
		if (explorer == null || explorer.carriedFood <= 0) return;
		addFoodDrop( x, y, explorer.carriedFood );
		explorer.carriedFood = 0;
	}

	//*************************** 存储建筑 ***************************

	/** 该类存储建筑数量上限，与家园同规则。 */
	public int storageLimit( HomeBuilding.Type type ){
		return HomeBuilding.storageLimit( HomeData.campLevel() );
	}

	public int storageCount( HomeBuilding.Type type ){
		int count = 0;
		for (MineBuilding building : buildings){
			if (building.data != null && building.data.type == type) count++;
		}
		return count;
	}

	/** Monster state is kept in the list after death (hp = 0) so save/restore stays index-stable. */
	public static boolean alive( Monster monster ){ return monster != null && monster.hp > 0; }

	public boolean hasLivingMonsters(){
		for (Monster monster : monsters) if (alive( monster )) return true;
		return false;
	}

	public int livingMonsterCount(){
		int count = 0;
		for (Monster monster : monsters) if (alive( monster )) count++;
		return count;
	}

	public int remainingOreCount(){
		int count = 0;
		for (Ore ore : ores) if (ore.remaining > 0) count++;
		return count;
	}

	/** Battle → save state: explorer position/health/carried food. Dead explorers must be removed by the caller. */
	public void syncExplorer( long id, float x, float y, float hp, int carriedFood ){
		for (Explorer explorer : explorers){
			if (explorer.id != id) continue;
			explorer.x = x;
			explorer.y = y;
			explorer.hp = Math.max( 0f, hp );
			explorer.carriedFood = Math.max( 0, carriedFood );
			return;
		}
	}

	public void removeExplorer( long id ){
		for (int i = explorers.size() - 1; i >= 0; i--){
			if (explorers.get( i ).id == id) explorers.remove( i );
		}
	}

	/** Battle → save state: monster position/health/awake flag. */
	public void syncMonster( Monster monster, float x, float y, float hp, boolean awake ){
		if (monster == null) return;
		monster.x = x;
		monster.y = y;
		monster.hp = Math.max( 0f, hp );
		monster.awake = awake;
	}

	public void removeBuilding( MineBuilding building ){
		// New deposits use the reduced capacity while existing stock remains spendable.
		buildings.remove( building );
	}

	/** Leave the floor without discarding the party; survivors keep their positions for the next trip. */
	public void leaveExpedition(){
		expedition = !explorers.isEmpty();
	}
	public static float center( int tile ){ return tile * 16f + 8f; }
	public static int tile( float position ){ return (int)Math.floor( position / 16f ); }
	public static boolean inBounds( int x, int y ){ return x >= 0 && x < SIZE && y >= 0 && y < SIZE; }
	public boolean wall( int x, int y ){ return !inBounds( x, y ) || walls[y * SIZE + x]; }
	public boolean explored( int cell ){ return explored[cell]; }
	public boolean visible( float x, float y ){
		int tx = tile( x ), ty = tile( y );
		return inBounds( tx, ty ) && visible[ty * SIZE + tx];
	}

	public void unlock( int worldSeed ){
		if (unlocked) return;
		unlocked = true;
		seed = worldSeed;
		//矿洞解锁时，矿洞点默认自带 300 木头存储
		storage[Resource.WOOD.ordinal()] = DEFAULT_WOOD_STOCK;
		defaultWoodGranted = true;
		generate();
	}

	private void generate(){
		Random random = new Random( seed ^ 0x6D696E65L );
		for (int i = 0; i < CELLS; i++){
			int x = i % SIZE, y = i / SIZE;
			walls[i] = x == 0 || y == 0 || x == SIZE - 1 || y == SIZE - 1;
		}
		// Scattered rock formations leave the broad central corridor and entrance clear.
		for (int room = 0; room < 16; room++){
			int x = 3 + random.nextInt( 21 ), y = 3 + random.nextInt( 22 );
			int w = 2 + random.nextInt( 4 ), h = 2 + random.nextInt( 3 );
			if (y <= EXIT_Y + 3 && y + h > EXIT_Y - 3) continue;
			boolean[] before = walls.clone();
			for (int row = y; row < y + h; row++){
				for (int col = x; col < x + w; col++) walls[row * SIZE + col] = true;
			}
			if (!connected()) System.arraycopy( before, 0, walls, 0, CELLS );
		}
		ArrayList<Integer> free = new ArrayList<>();
		for (int i = 0; i < CELLS; i++){
			int x = i % SIZE, y = i / SIZE;
			if (!walls[i] && !entranceZone( x, y )) free.add( i );
		}

		// 矿点与怪物都向右侧倾斜：同一行内越靠右权重越高，左侧明显稀疏。
		ArrayList<Integer> oreOrder = rightBiasedOrder( free, random );
		ores.clear();
		HashSet<Integer> used = new HashSet<>();
		for (int i = 0; i < 60; i++){
			OreType type = i < 30 ? OreType.STONE : i < 42 ? OreType.GOLD : OreType.IRON;
			int cell = oreOrder.get( i );
			used.add( cell );
			ores.add( new Ore( cell, type, type.capacity ) );
		}

		ArrayList<Integer> monsterPool = new ArrayList<>();
		for (int cell : free) if (!used.contains( cell )) monsterPool.add( cell );
		ArrayList<Integer> monsterOrder = rightBiasedOrder( monsterPool, random );
		monsters.clear();
		int count = 30 + random.nextInt( 35 );
		for (int i = 0; i < count; i++){
			monsters.add( new Monster( i, HomeMonsterDef.pickMine( random ), monsterOrder.get( i ) ) );
		}
	}

	/**
	 * 右侧加权的无放回排序：每格按 x 取权重（左 0.35 → 右 3.0），
	 * 用指数竞赛键 -ln(U)/weight 排序，键越小越先被选中。
	 */
	private static ArrayList<Integer> rightBiasedOrder( ArrayList<Integer> cells, Random random ){
		final double[] keys = new double[CELLS];
		for (int cell : cells){
			double x = (cell % SIZE) / (double)(SIZE - 1);
			double weight = 0.35 + 2.65 * Math.pow( x, 1.6 );
			double u = Math.max( 1e-9, random.nextDouble() );
			keys[cell] = -Math.log( u ) / weight;
		}
		ArrayList<Integer> ordered = new ArrayList<>( cells );
		ordered.sort( (a, b) -> Double.compare( keys[a], keys[b] ) );
		return ordered;
	}

	private boolean connected(){
		int[] queue = new int[CELLS];
		boolean[] reached = new boolean[CELLS];
		int start = EXIT_Y * SIZE + EXIT_X, tail = 1;
		queue[0] = start;
		reached[start] = true;
		int[] directions = {-1, 1, -SIZE, SIZE};
		for (int head = 0; head < tail; head++){
			for (int direction : directions){
				int next = queue[head] + direction;
				if (!walls[next] && !reached[next]){
					reached[next] = true;
					queue[tail++] = next;
				}
			}
		}
		for (int i = 0; i < CELLS; i++) if (!walls[i] && !reached[i]) return false;
		return true;
	}

	private boolean entranceZone( int x, int y ){
		return x >= 1 && x <= 6 && y >= EXIT_Y - 2 && y < EXIT_Y + 4;
	}

	public void begin( List<HomeData.TroopUnit> roster ){
		if (!unlocked || expedition || roster.isEmpty()) return;
		explorers.clear();
		ArrayList<Integer> spawnCells = collectExplorerSpawnCells( roster.size() );
		for (int i = 0; i < roster.size(); i++){
			HomeData.TroopUnit soldier = roster.get( i );
			int cell = spawnCells.get( i % spawnCells.size() );
			explorers.add( new Explorer( soldier, cell ) );
		}
		expedition = true;
	}

	/** 优先在入口区挑选无墙/无建筑的可行走格作为探索队出生点，避免重进矿洞时兵卡进建筑里。 */
	private ArrayList<Integer> collectExplorerSpawnCells( int needed ){
		ArrayList<Integer> cells = new ArrayList<>();
		for (int slot = 0; slot < 24; slot++){
			int x = 2 + slot % 4;
			int y = EXIT_Y - 2 + slot / 4;
			if (!wall( x, y ) && buildingAt( x, y ) == null){
				cells.add( y * SIZE + x );
			}
		}
		if (cells.size() < Math.min( 24, Math.max( 1, needed ) )){
			for (int r = 1; r <= 12 && cells.size() < Math.max( 24, needed ); r++){
				for (int dy = -r; dy <= r; dy++){
					for (int dx = -r; dx <= r; dx++){
						if (Math.max( Math.abs( dx ), Math.abs( dy ) ) != r) continue;
						int x = EXIT_X + 1 + dx;
						int y = EXIT_Y + dy;
						if (wall( x, y ) || buildingAt( x, y ) != null) continue;
						int cell = y * SIZE + x;
						if (!cells.contains( cell )) cells.add( cell );
					}
				}
			}
		}
		if (cells.isEmpty()){
			cells.add( EXIT_Y * SIZE + EXIT_X );
		}
		return cells;
	}

	public void returnHome(){
		explorers.clear();
		expedition = false;
	}

	public void beginVisibility(){
		Arrays.fill( visible, false );
	}

	public void reveal( float x, float y, float range ){
		int tx = tile( x ), ty = tile( y ), radius = (int)Math.ceil( range / 16f );
		float rangeSquared = range * range;
		for (int ry = Math.max( 0, ty - radius ); ry <= Math.min( SIZE - 1, ty + radius ); ry++){
			for (int rx = Math.max( 0, tx - radius ); rx <= Math.min( SIZE - 1, tx + radius ); rx++){
				float dx = center( rx ) - x, dy = center( ry ) - y;
				int cell = ry * SIZE + rx;
				if ((rx == tx && ry == ty) || dx * dx + dy * dy <= rangeSquared && sight( tx, ty, rx, ry )){
					visible[cell] = explored[cell] = true;
				}
			}
		}
	}

	private boolean sight( int sx, int sy, int tx, int ty ){
		int steps = Math.max( Math.abs( tx - sx ), Math.abs( ty - sy ) );
		for (int i = 1; i < steps; i++){
			int x = sx + Math.round( (tx - sx) * (i / (float)steps) );
			int y = sy + Math.round( (ty - sy) * (i / (float)steps) );
			if (wall( x, y )) return false;
		}
		return true;
	}

	public Ore oreAt( int x, int y ){
		int cell = y * SIZE + x;
		for (Ore ore : ores) if (ore.cell == cell && ore.remaining > 0) return ore;
		return null;
	}

	public MineBuilding buildingAt( int x, int y ){
		for (MineBuilding building : buildings){
			HomeBuilding b = building.data;
			if (x >= b.x && x < b.x + b.w && y >= b.y && y < b.y + b.h) return building;
		}
		return null;
	}

	public Placement build( HomeBuilding.Type type, int x, int y, long now ){
		if (!expedition || !BUILDABLE.contains( type )) return Placement.BLOCKED;
		if (type.storage() && storageCount( type ) >= storageLimit( type )) return Placement.LIMIT_REACHED;
		for (int ry = y; ry < y + type.h(); ry++){
			for (int rx = x; rx < x + type.w(); rx++){
				int dx = Math.abs( rx - EXIT_X ), dy = Math.abs( ry - EXIT_Y );
				// 入口 6 格按棋盘距离判定，避免圆形范围在 2×2 建筑下几乎无处可放
				if (dx > 6 || dy > 6) return Placement.OUT_OF_RANGE;
				// 只保护楼梯格本身，楼梯行其余位置允许放置
				if (rx == EXIT_X && ry == EXIT_Y) return Placement.BLOCKED;
				if (wall( rx, ry ) || buildingAt( rx, ry ) != null || oreAt( rx, ry ) != null)
					return Placement.BLOCKED;
			}
		}
		int[] cost = HomeData.buildCost( type );
		if (!canAffordConstruction( cost )) return Placement.NO_RESOURCES;
		HomeBuilding data = new HomeBuilding( type, x, y, type.w(), type.h(), 0, 0 );
		data.construction = HomeConstruction.start( type, 1, now );
		spendConstruction( cost );
		buildings.add( new MineBuilding( data ) );
		return Placement.OK;
	}

	/** 校验矿洞内建筑搬迁的目标位置（排除自身当前占地）。 */
	public Placement relocateCheck( MineBuilding building, int x, int y ){
		if (!expedition || building == null || building.data == null || !buildings.contains( building ))
			return Placement.BLOCKED;
		HomeBuilding data = building.data;
		for (int ry = y; ry < y + data.h; ry++){
			for (int rx = x; rx < x + data.w; rx++){
				int dx = Math.abs( rx - EXIT_X ), dy = Math.abs( ry - EXIT_Y );
				if (dx > 6 || dy > 6) return Placement.OUT_OF_RANGE;
				if (rx == EXIT_X && ry == EXIT_Y) return Placement.BLOCKED;
				if (wall( rx, ry ) || oreAt( rx, ry ) != null) return Placement.BLOCKED;
				MineBuilding other = buildingAt( rx, ry );
				if (other != null && other != building) return Placement.BLOCKED;
			}
		}
		return Placement.OK;
	}

	/** 移动矿洞内既有建筑（保留等级、血量、施工进度与开采目标）。 */
	public Placement relocate( MineBuilding building, int x, int y ){
		Placement check = relocateCheck( building, x, y );
		if (check != Placement.OK) return check;
		building.data.x = x;
		building.data.y = y;
		return Placement.OK;
	}

	private static final Resource[] CONSTRUCTION_RESOURCES = {
			Resource.WOOD, Resource.STONE, Resource.FOOD, null, Resource.IRON, Resource.GOLD
	};

	public boolean canAffordConstruction( int[] cost ){
		for (int i = 0; i < cost.length; i++){
			Resource resource = i < CONSTRUCTION_RESOURCES.length ? CONSTRUCTION_RESOURCES[i] : null;
			if (cost[i] > storageAmount( resource )) return false;
		}
		return true;
	}

	private void spendConstruction( int[] cost ){
		for (int i = 0; i < Math.min( cost.length, CONSTRUCTION_RESOURCES.length ); i++){
			loseStorage( CONSTRUCTION_RESOURCES[i], cost[i] );
		}
	}

	public boolean settleConstruction( long now ){
		boolean changed = false;
		for (MineBuilding building : buildings){
			HomeBuilding data = building.data;
			if (data.construction != null && data.construction.complete( now )){
				data.level = data.construction.targetLevel;
				data.construction = null;
				changed = true;
			}
		}
		return changed;
	}

	public boolean assign( MineBuilding building, Ore ore, long now ){
		if (building == null || building.data.type != HomeBuilding.Type.MINE || !building.data.operational()
				|| ore == null || ore.remaining <= 0 || !explored[ore.cell]) return false;
		for (MineBuilding other : buildings) if (other.assignedOre == ore.cell && other != building) return false;
		building.assignedOre = ore.cell;
		building.workAt = now;
		return true;
	}

	/** Settles work by elapsed cycles and only removes ore that fits the mine warehouse. */
	public boolean settleMining( long now ){
		boolean changed = false;
		for (MineBuilding building : buildings){
			if (building.assignedOre < 0 || !building.data.operational()) continue;
			long cycles = Math.max( 0L, now - building.workAt ) / WORK_CYCLE_MS;
			if (cycles == 0) continue;
			building.workAt += cycles * WORK_CYCLE_MS;
			Ore ore = oreAt( building.assignedOre % SIZE, building.assignedOre / SIZE );
			if (ore == null){
				building.assignedOre = -1;
				changed = true;
				continue;
			}
			Resource resource = Resource.byKey( ore.type.resource );
			ore.remaining -= gainStorage( resource, (int)Math.min( ore.remaining, cycles ) );
			if (ore.remaining == 0) building.assignedOre = -1;
			changed = true;
		}
		return changed;
	}

	void store( Bundle bundle ){
		bundle.put( "seed", seed );
		bundle.put( "explored", explored );
		int[] stock = new int[ores.size()];
		for (int i = 0; i < stock.length; i++) stock[i] = ores.get( i ).remaining;
		bundle.put( "stock", stock );
		bundle.put( "storage", storage.clone() );
		bundle.put( "default_wood_granted", defaultWoodGranted );
		int[] dropAmounts = new int[foodDrops.size()];
		float[] dropPositions = new float[foodDrops.size() * 2];
		for (int i = 0; i < dropAmounts.length; i++){
			FoodDrop drop = foodDrops.get( i );
			dropAmounts[i] = drop.amount;
			dropPositions[i * 2] = drop.x;
			dropPositions[i * 2 + 1] = drop.y;
		}
		bundle.put( "drop_amounts", dropAmounts );
		bundle.put( "drop_positions", dropPositions );
		Bundle enemies = new Bundle();
		for (Monster monster : monsters){
			enemies.put( Integer.toString( monster.index ),
					new float[]{monster.x, monster.y, monster.hp, monster.awake ? 1 : 0} );
		}
		bundle.put( "enemies", enemies );
		String[] structures = new String[buildings.size()];
		Bundle details = new Bundle();
		for (int i = 0; i < structures.length; i++){
			MineBuilding building = buildings.get( i );
			structures[i] = building.data.encode();
			Bundle state = new Bundle();
			state.put( "hp", building.hp );
			state.put( "ore", building.assignedOre );
			state.put( "work_at", building.workAt );
			details.put( Integer.toString( i ), state );
		}
		bundle.put( "buildings", structures );
		bundle.put( "details", details );
		bundle.put( "expedition", expedition );
		String[] party = new String[explorers.size()];
		Bundle positions = new Bundle();
		for (int i = 0; i < party.length; i++){
			Explorer soldier = explorers.get( i );
			party[i] = Long.toString( soldier.id );
			positions.put( party[i], new float[]{soldier.x, soldier.y, soldier.hp, soldier.carriedFood} );
		}
		bundle.put( "party", party );
		bundle.put( "positions", positions );
	}

	void restore( Bundle bundle, List<HomeData.TroopUnit> roster ){
		unlock( bundle.getInt( "seed" ) );
		boolean[] revealed = bundle.getBooleanArray( "explored" );
		if (revealed.length == CELLS) System.arraycopy( revealed, 0, explored, 0, CELLS );
		int[] stock = bundle.getIntArray( "stock" );
		for (int i = 0; i < Math.min( stock.length, ores.size() ); i++){
			Ore ore = ores.get( i );
			ore.remaining = Math.max( 0, Math.min( stock[i], ore.type.capacity ) );
		}
		int[] savedStorage = bundle.contains( "storage" ) ? bundle.getIntArray( "storage" ) : null;
		if (savedStorage != null){
			for (int i = 0; i < Math.min( savedStorage.length, storage.length ); i++){
				storage[i] = Math.max( 0, savedStorage[i] );
			}
		}
		//旧档一次性迁移：若之前解锁矿洞时尚未发放默认 300 木头，则补足至至少 300 并记录标记
		defaultWoodGranted = bundle.contains( "default_wood_granted" ) && bundle.getBoolean( "default_wood_granted" );
		if (!defaultWoodGranted){
			int woodIdx = Resource.WOOD.ordinal();
			if (storage[woodIdx] < DEFAULT_WOOD_STOCK) storage[woodIdx] = DEFAULT_WOOD_STOCK;
			defaultWoodGranted = true;
		}
		foodDrops.clear();
		nextFoodDropIndex = 1;
		int[] dropAmounts = bundle.contains( "drop_amounts" ) ? bundle.getIntArray( "drop_amounts" ) : null;
		float[] dropPositions = bundle.contains( "drop_positions" ) ? bundle.getFloatArray( "drop_positions" ) : null;
		int dropCount = dropAmounts == null || dropPositions == null ? 0
				: Math.min( dropAmounts.length, dropPositions.length / 2 );
		for (int i = 0; i < dropCount; i++){
			float x = dropPositions[i * 2], y = dropPositions[i * 2 + 1];
			if (dropAmounts[i] <= 0 || !inBounds( tile( x ), tile( y ) )) continue;
			foodDrops.add( new FoodDrop( nextFoodDropIndex++, x, y, dropAmounts[i] ) );
		}
		Bundle enemies = bundle.getBundle( "enemies" );
		for (Monster monster : monsters){
			String key = Integer.toString( monster.index );
			if (!enemies.contains( key )) continue;
			float[] state = enemies.getFloatArray( key );
			if (state.length != 4 || !inBounds( tile( state[0] ), tile( state[1] ) )) continue;
			monster.x = state[0];
			monster.y = state[1];
			monster.hp = Math.max( 0, Math.min( state[2], monster.hp ) );
			monster.awake = state[3] != 0f;
		}
		String[] structures = bundle.getStringArray( "buildings" );
		Bundle details = bundle.getBundle( "details" );
		for (int i = 0; i < structures.length; i++){
			HomeBuilding data = HomeBuilding.decode( structures[i] );
			if (data == null || !BUILDABLE.contains( data.type ) || wall( data.x, data.y )) continue;
			MineBuilding building = new MineBuilding( data );
			Bundle state = details.getBundle( Integer.toString( i ) );
			building.hp = state.contains( "hp" ) ? state.getInt( "hp" ) : -1;
			building.assignedOre = state.contains( "ore" ) ? state.getInt( "ore" ) : -1;
			building.workAt = Math.max( 0L, state.getLong( "work_at" ) );
			buildings.add( building );
		}
		expedition = bundle.getBoolean( "expedition" );
		if (!expedition) return;
		Bundle positions = bundle.getBundle( "positions" );
		HashSet<String> party = new HashSet<>( Arrays.asList( bundle.getStringArray( "party" ) ) );
		for (HomeData.TroopUnit troop : roster){
			String key = Long.toString( troop.id );
			if (!party.contains( key ) || !positions.contains( key )) continue;
			float[] state = positions.getFloatArray( key );
			if (state.length < 3 || state[2] <= 0) continue;
			Explorer explorer = new Explorer( troop, EXIT_Y * SIZE + EXIT_X + 1 );
			if (inBounds( tile( state[0] ), tile( state[1] ) )){
				explorer.x = state[0];
				explorer.y = state[1];
			}
			explorer.hp = Math.min( explorer.hp, state[2] );
			explorer.carriedFood = state.length >= 4 ? Math.max( 0, (int)state[3] ) : 0;
			explorers.add( explorer );
		}
	}
}
