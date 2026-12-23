/*
 * 家园进攻系统：快照战斗。
 *
 * 负责建筑战斗态、防守驻军、进攻单位、塔索敌与弹道。
 * 只读写快照/RaidBuilding，不触碰 HomeData 的世界数据。
 *
 * 塔的口径（简化自 HomeScene.Defense）：
 *  - 基础塔/投矛塔/弓箭塔按各自冷却发射弹道；
 *  - 水晶塔按「蓄力 + 冷却」周期直接结算一次激光伤害并播放光束特效，
 *    不再逐跳 0.2 秒结算（阶段 1 取舍，见 docs/TASK_家园进攻系统.md）。
 */

package com.shatteredpixel.shatteredpixeldungeon.home.raid;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeRonin;

import com.watabou.glwrap.Texture;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuildingArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeGarrison;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeExplosionFx;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeMine;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeMonsterDef;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattlePotion;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTerrain;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTrapBattle;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeYSortGroup;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitOps;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleTech;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeDamage;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeStatus;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFlySplit;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTechnology;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Camera;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.Point;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

public final class RaidCombat {

	public interface Listener {
		void onBattleEnd();
	}

	public static final float TIME_LIMIT = 600f;
	private static final float CENTER = RaidTerrain.TILES * 8f;

	private final HomeSnapshot snapshot;
	private final HomeMine mine;
	private final RaidTerrain terrain;
	private final Group buildingLayer, unitLayer, fxLayer;
	private final HomeTrapBattle traps;
	private final RaidPotions potions;
	private final HashMap<HomeBuilding, Image> trapViews = new HashMap<>();
	final HomeBattleTech attackResearch, defenseResearch;
	private final HashMap<RaidBuilding, HomeBattleTech.MagicTower> magicTowers = new HashMap<>();

	private final ArrayList<RaidBuilding> buildings = new ArrayList<>();
	/** 塔列表缓存：updateTowers 不再逐帧遍历全部建筑（含大量城墙）。 */
	private final ArrayList<RaidBuilding> towers = new ArrayList<>();
	private final HashMap<RaidBuilding, BuildingView> views = new HashMap<>();
	private final BuildingView[][] wallViews;
	private final ArrayList<RaidUnit> attackers = new ArrayList<>();
	private final ArrayList<RaidUnit> defenders = new ArrayList<>();
	private final HomeGarrison.Muster<RaidBuilding, Integer> reinforcements = new HomeGarrison.Muster<>();
	private int waitingInfantry;
	private final ArrayList<RaidUnit> pendingFlyCopies = new ArrayList<>();

	private final ArrayList<Projectile> projectiles = new ArrayList<>();
	private final com.shatteredpixel.shatteredpixeldungeon.home.HomeCrowd crowd =
			new com.shatteredpixel.shatteredpixeldungeon.home.HomeCrowd();
	final com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleSound sound =
			new com.shatteredpixel.shatteredpixeldungeon.home.HomeBattleSound();
	private final ArrayList<HomeExplosionFx> explosions = new ArrayList<>();
	private final ArrayList<PuffFx> puffs = new ArrayList<>();
	private final ArrayList<BeamFx> beams = new ArrayList<>();
	private final HashMap<RaidBuilding, float[]> towerCds = new HashMap<>();
	/** 炮塔 0.48 秒开火前摇。 */
	private final HashMap<RaidBuilding, CannonShot> cannonShots = new HashMap<>();
	/** DM-200 导弹标记圈（按发射者索引；2026-12-10）。 */
	private final HashMap<RaidUnit, Image> missileMarkers = new HashMap<>();

	private final ArrayList<HomeBuilding> destroyed = new ArrayList<>();
	private long brewingDestroyedAt;
	private final ArrayList<Integer> defenderDeaths = new ArrayList<>();
	private final ArrayList<HomeData.TroopUnit> fallenAttackers = new ArrayList<>();

	private final Listener listener;
	private final RaidPath.Blocked blocked = new RaidPath.Blocked() {
		@Override
		public boolean blocked( int x, int y ){
			return isBlocked( x, y );
		}
	};

	/**
	 * 2026-12-06 性能修复：阻挡格缓存 + 连通域。
	 * 原来每次 isBlocked() 都要遍历全部建筑，且索敌/每次 A* 都重复全图搜索；
	 * 防守方单位被建筑堵住时，每 0.5 秒会对每个候选进攻单位跑一次全图 A*，
	 * 单位一多就产生严重卡顿。现在寻路只查缓存，索敌只查连通域。
	 */
	private boolean[] blockedCells;
	private boolean blockedCellsDirty = true;
	private RaidPath.ReachMap reachMap;

	private boolean started, finished, campDestroyed;
	private int deployedAttackers;
	private float timeLeft = TIME_LIMIT;

	public HomeUnitOps unitOps;

	public RaidCombat( HomeSnapshot snapshot, RaidTerrain terrain,
			Group buildingLayer, Group unitLayer, Group fxLayer, Listener listener ){
		this( snapshot, terrain, buildingLayer, unitLayer, fxLayer, listener, null );
	}

	public RaidCombat( HomeMine mine, Group buildingLayer, Group unitLayer, Group fxLayer ){
		this( new HomeSnapshot(), RaidTerrain.forMine( mine ), buildingLayer, unitLayer, fxLayer, null, mine );
	}

	private RaidCombat( HomeSnapshot snapshot, RaidTerrain terrain,
			Group buildingLayer, Group unitLayer, Group fxLayer, Listener listener, HomeMine mine ){
		this.snapshot = snapshot;
		this.mine = mine;
		this.terrain = terrain;
		this.buildingLayer = buildingLayer;
		this.unitLayer = unitLayer;
		this.fxLayer = fxLayer;
		this.listener = listener;
		wallViews = new BuildingView[terrain.tiles()][terrain.tiles()];
		attackResearch = new HomeBattleTech( HomeData.research().technologies() );
		defenseResearch = new HomeBattleTech( mine == null ? snapshot.technologies : HomeData.research().technologies() );

		for (int i = 0; i < snapshot.buildings.size(); i++){
			HomeBuilding hb = snapshot.buildings.get( i );
			if (hb == null || hb.type == null) continue;
			RaidBuilding rb = new RaidBuilding( hb, i, defenseResearch );
			buildings.add( rb );
			if (hb.tower()) towers.add( rb );
			BuildingView view = new BuildingView( rb );
			views.put( rb, view );
			if (hb.type == HomeBuilding.Type.WALL && terrain.inBounds( hb.x, hb.y )) wallViews[hb.y][hb.x] = view;
			HomeYSortGroup.addSorted( buildingLayer, view, () -> rb.data.worldY() + rb.data.worldH() );
		}
		for (BuildingView view : views.values()){
			if (view.rb.data.type == HomeBuilding.Type.WALL) view.refreshWall();
		}
		potions = new RaidPotions( this, fxLayer );
		for (HomeBuilding trap : snapshot.traps){
			Image art = new Image( HomeBuildingArt.texture( trap.type ) );
			art.frame( HomeBuildingArt.frameFilm( trap.type ).get( HomeBuildingArt.levelFrame( trap.type, trap.level ) ) );
			art.x = trap.worldX();
			art.y = trap.worldY();
			if (!trap.operational()) art.alpha( 0.5f );
			art.visible = mine != null || !trap.operational();
			trapViews.put( trap, art );
			//陷阱铺在地面，排序键置最低，永远画在建筑与单位之下
			HomeYSortGroup.addSorted( buildingLayer, art, () -> Float.NEGATIVE_INFINITY );
		}
		traps = new HomeTrapBattle( snapshot.traps, fxLayer, this::isBlocked,
				(x, y) -> !isBlocked( x, y ) && terrain.get( x, y ) != HomeTerrain.Ground.WATER,
				trap -> trapViews.remove( trap ).destroy() );
		if (mine == null) prepareDefenders();
		sortWorldLayers();
	}

	private void sortWorldLayers(){
		HomeYSortGroup.sortIfNeeded( buildingLayer );
		if (unitLayer != buildingLayer) HomeYSortGroup.sortIfNeeded( unitLayer );
	}

	boolean mineMode(){ return mine != null; }

	boolean validPotionCell( int x, int y ){
		return x >= 0 && y >= 0 && x < terrain.tiles() && y < terrain.tiles();
	}

	private BuildingView wallViewAt( int x, int y ){
		return terrain.inBounds( x, y ) ? wallViews[y][x] : null;
	}

	private boolean hasConnectedWall( int x, int y ){
		BuildingView view = wallViewAt( x, y );
		return view != null && view.rb.alive() && view.rb.data.operational();
	}

	private void refreshWallAt( int x, int y ){
		BuildingView view = wallViewAt( x, y );
		if (view != null) view.refreshWall();
	}

	private void refreshWallNeighborhood( int x, int y ){
		refreshWallAt( x, y );
		refreshWallAt( x, y - 1 );
		refreshWallAt( x + 1, y );
		refreshWallAt( x, y + 1 );
		refreshWallAt( x - 1, y );
	}

	private RaidBuilding potionTower( int x, int y ){
		for (RaidBuilding building : buildings){
			if (building.tower() && building.data.operational() && building.occupied( x, y )) return building;
		}
		return null;
	}

	boolean canThrow( HomeBattlePotion potion, int x, int y ){
		return started && !finished && validPotionCell( x, y )
				&& (potion != HomeBattlePotion.DISRUPTION || potionTower( x, y ) != null);
	}

	void throwPotion( HomeBattlePotion potion, int x, int y ){
		potions.toss( potion, x, y, potion == HomeBattlePotion.DISRUPTION ? potionTower( x, y ) : null );
	}
	int worldSize(){ return terrain.tiles() * 16; }

	public RaidUnit addMineExplorer( HomeData.TroopUnit source, HomeMine.Explorer state ){
		RaidUnit unit = new RaidUnit( this, false, source.troop, source.level, state.x, state.y, -1, source );
		unit.hp = Math.min( unit.maxHp, state.hp );
		defenders.add( unit );
		HomeYSortGroup.addSorted( unitLayer, unit, () -> unit.y );
		return unit;
	}

	public RaidUnit addMineEnemy( HomeMine.Monster state ){
		HomeTroop shape;
		switch (state.type){
			case CRAB: shape = HomeTroop.CRAB; break;
			case SHIELD_BEARER: shape = HomeTroop.GNOLL_SHIELD; break;
			case CORRUPT_RAT: shape = HomeTroop.CORROSIVE_SLIME; break;
			case SNOW_SPEAR_GOBLIN: shape = HomeTroop.ARCHER; break;
			case GNOLL: shape = HomeTroop.CHEETAH_PATROL; break;
			case MINE_BAT: shape = HomeTroop.BAT; break;
			case MINE_SHIELD_SKELETON: shape = HomeTroop.SKELETON_SHIELD; break;
			case MINE_GIANT_SLIME: shape = HomeTroop.SLIME; break;
			default: shape = HomeTroop.RAT;
		}
		RaidUnit unit = new RaidUnit( this, true, shape, HomeMine.MONSTER_LEVEL, state.x, state.y, -1, null );
		unit.useMineEnemy( state );
		attackers.add( unit );
		HomeYSortGroup.addSorted( unitLayer, unit, () -> unit.y );
		return unit;
	}

	public RaidBuilding addMineBuilding( HomeMine.MineBuilding state ){
		RaidBuilding building = new RaidBuilding( state.data, buildings.size(), defenseResearch );
		if (state.hp >= 0) building.hp = Math.min( building.maxHp, state.hp );
		buildings.add( building );
		if (state.data != null && state.data.tower()) towers.add( building );
		invalidateNavigation();
		BuildingView view = new BuildingView( building );
		views.put( building, view );
		if (state.data != null && state.data.type == HomeBuilding.Type.WALL && terrain.inBounds( state.data.x, state.data.y )){
			wallViews[state.data.y][state.data.x] = view;
		}
		HomeYSortGroup.addSorted( buildingLayer, view, () -> building.data.worldY() + building.data.worldH() );
		if (state.data != null && state.data.type == HomeBuilding.Type.WALL){
			refreshWallNeighborhood( state.data.x, state.data.y );
		}
		evictUnitsFromBlockedCells();
		sortWorldLayers();
		return building;
	}

	/** 矿洞建筑搬迁后刷新视图、墙体拼接、寻路网格，并将重叠地面单位安全推至最近空格。 */
	public void relocateMineBuilding( RaidBuilding building, int oldX, int oldY ){
		if (building == null || building.data == null) return;
		BuildingView oldView = views.remove( building );
		if (oldView != null){
			if (building.data.type == HomeBuilding.Type.WALL
					&& terrain.inBounds( oldX, oldY ) && wallViews[oldY][oldX] == oldView){
				wallViews[oldY][oldX] = null;
			}
			oldView.killAndErase();
			oldView.destroy();
		}
		invalidateNavigation();
		BuildingView view = new BuildingView( building );
		views.put( building, view );
		if (building.data.type == HomeBuilding.Type.WALL && terrain.inBounds( building.data.x, building.data.y )){
			wallViews[building.data.y][building.data.x] = view;
		}
		HomeYSortGroup.addSorted( buildingLayer, view, () -> building.data.worldY() + building.data.worldH() );
		if (building.data.type == HomeBuilding.Type.WALL){
			refreshWallNeighborhood( oldX, oldY );
			refreshWallNeighborhood( building.data.x, building.data.y );
		}
		evictUnitsFromBlockedCells();
		sortWorldLayers();
	}

	/** 将所有落在阻挡格（建筑/墙体）内的非飞行单位安全移至最近可行走格并清空缓存路径。 */
	public void evictUnitsFromBlockedCells(){
		evictGroupFromBlockedCells( defenders );
		evictGroupFromBlockedCells( attackers );
	}

	private void evictGroupFromBlockedCells( ArrayList<RaidUnit> units ){
		for (RaidUnit u : units){
			if (u == null || u.dead) continue;
			u.clearPath();
			if (u.troop.airborne()) continue;
			int cx = (int)Math.floor( u.x / 16f ), cy = (int)Math.floor( u.y / 16f );
			if (!isBlocked( cx, cy )) continue;
			int[] free = freeCell( cx, cy );
			if (free != null){
				u.evictTo( free[0] * 16f + 8f, free[1] * 16f + 8f );
			}
		}
	}

	//*************************** 对外 ***************************

	public void start(){
		if (started || finished) return;
		if (mine == null && attackResearch.has( HomeTechnology.WAR_WARRIOR )){
			for (int i = 0; i < Math.min( 3, attackers.size() ); i++) attackers.get( i ).setWarrior();
		}
		refreshLastHeroes();
		started = true;
	}

	private void refreshLastHeroes(){
		int alive = waitingInfantry;
		for (RaidUnit defender : defenders) if (!defender.dead && defender.troop.infantry()) alive++;
		boolean active = defenseResearch.lastHero( alive );
		for (RaidUnit defender : defenders) if (!defender.dead) defender.setLastHero( active && defender.troop.infantry() );
	}

	public boolean started(){ return started; }

	public boolean finished(){ return finished; }

	public float timeLeft(){ return Math.max( 0f, timeLeft ); }

	public boolean campDestroyed(){ return campDestroyed; }

	public ArrayList<RaidUnit> attackers(){ return attackers; }

	boolean hasNearbyAlly( RaidUnit unit ){
		for (RaidUnit ally : unit.attacker ? attackers : defenders){
			if (ally != unit && !ally.dead
					&& HomeRonin.nearby( ally.x - unit.x, ally.y - unit.y )){
				return true;
			}
		}
		return false;
	}

	public ArrayList<RaidBuilding> buildings(){ return buildings; }

	public RaidBuilding buildingAt( int cellX, int cellY ){
		for (RaidBuilding b : buildings){
			if (b.alive() && b.occupied( cellX, cellY )) return b;
		}
		return null;
	}

	public int totalIntact(){
		int n = 0;
		for (RaidBuilding b : buildings) if (!b.preDamaged()) n++;
		return n;
	}

	public int destroyedCount(){
		return destroyed.size();
	}

	public ArrayList<HomeBuilding> destroyedData(){
		return destroyed;
	}

	long brewingDestroyedAt(){ return brewingDestroyedAt; }

	public Map<String, HomeBuilding.Type> triggeredTraps(){ return traps.triggered(); }

	public ArrayList<Integer> defenderDeaths(){ return defenderDeaths; }

	public ArrayList<HomeData.TroopUnit> fallenAttackers(){ return fallenAttackers; }

	public RaidUnit attackerAt( float wx, float wy ){
		RaidUnit best = null;
		float minDistance = Math.max( 12f, Math.min( 26f, 6f * PixelScene.defaultZoom / Camera.main.zoom ) );
		for (RaidUnit unit : attackers){
			if (!unit.selectable()) continue;
			float distance = Math.min( (float)Math.hypot( unit.x - wx, unit.y - wy ),
					(float)Math.hypot( unit.x - wx, unit.selectionY() - wy ) );
			if (distance <= minDistance){
				minDistance = distance;
				best = unit;
			}
		}
		return best;
	}

	//*************************** 矿洞查询（MineScene） ***************************

	/** Mine mode: the exploration party is stored in the defenders list. */
	public List<RaidUnit> explorers(){
		return java.util.Collections.unmodifiableList( defenders );
	}

	public RaidUnit explorerAt( float wx, float wy ){
		return unitAt( defenders, wx, wy, 22f, 8f );
	}

	public RaidUnit mineEnemyAt( float wx, float wy ){
		return unitAt( attackers, wx, wy, 22f, 8f );
	}

	RaidUnit inspectAt( float wx, float wy ){
		RaidUnit friendly = unitAt( attackers, wx, wy, 16f, 6f );
		float distance = friendly == null ? 16f : (float)Math.hypot( friendly.x - wx, friendly.y - 6f - wy );
		RaidUnit enemy = unitAt( defenders, wx, wy, distance, 6f );
		return enemy == null ? friendly : enemy;
	}

	private static RaidUnit unitAt( ArrayList<RaidUnit> units, float wx, float wy, float bestD, float yOffset ){
		RaidUnit best = null;
		for (RaidUnit u : units){
			if (!u.targetable()) continue;
			float d = (float)Math.hypot( u.x - wx, u.y - yOffset - wy );
			if (d <= bestD){
				bestD = d;
				best = u;
			}
		}
		return best;
	}

	/** 部署合法性：2 格边界带、非建筑格、未被占用。 */
	public boolean canDeploy( int cellX, int cellY ){
		return canDeploy( cellX, cellY, null );
	}

	public boolean canDeploy( int cellX, int cellY, HomeTroop troop ){
		if (cellX < 0 || cellY < 0 || cellX >= RaidTerrain.TILES || cellY >= RaidTerrain.TILES) return false;
		boolean border = cellX < 2 || cellY < 2
				|| cellX >= RaidTerrain.TILES - 2 || cellY >= RaidTerrain.TILES - 2;
		if ((!border && troop != HomeTroop.HERMIT_CRAB) || isBlocked( cellX, cellY )) return false;
		float wx = cellX * 16f + 8f, wy = cellY * 16f + 8f;
		for (RaidUnit u : attackers){
			if (u.occupiesDeployment( wx, wy )) return false;
		}
		return true;
	}

	public RaidUnit addAttacker( HomeTroop troop, int level, float x, float y,
			HomeData.TroopUnit source ){
		RaidUnit u = new RaidUnit( this, true, troop, level, x, y, -1, source );
		deployedAttackers++;
		if (started && mine == null && deployedAttackers <= 3 && attackResearch.has( HomeTechnology.WAR_WARRIOR )){
			u.setWarrior();
		}
		if (troop == HomeTroop.HERMIT_CRAB) u.markBurrow();
		attackers.add( u );
		HomeYSortGroup.addSorted( unitLayer, u, () -> u.y );
		if (unitOps != null) unitOps.register( u );
		return u;
	}

	boolean waterAt( float x, float y ){
		return terrain.get( (int)(x / 16f), (int)(y / 16f) ) == HomeTerrain.Ground.WATER;
	}

	void emerge( RaidUnit unit, float travelX, float travelY ){
		spawnPuff( unit.x, unit.y, 22f, 0.35f, 0.8f, 0xFFC5A37F, HomeBuildingArt.FX_PUFF );
		int x = (int)(unit.x / 16f), y = (int)(unit.y / 16f);
		for (RaidUnit enemy : defenders){
			if (!enemy.targetable() || !enemy.troop.infantry()
					|| (int)(enemy.x / 16f) != x || (int)(enemy.y / 16f) != y) continue;
			float dx = enemy.x - unit.x, dy = enemy.y - unit.y;
			if (Math.hypot( dx, dy ) < 0.1f){ dx = travelX; dy = travelY; }
			float distance = (float)Math.hypot( dx, dy );
			if (distance < 0.01f){ dx = 0f; dy = 1f; distance = 1f; }
			enemy.knockback( dx * 16f / distance, dy * 16f / distance );
			enemy.status.apply( HomeStatus.Type.PARALYSIS, 5f, 0f, unit );
		}
	}

	/** 移除一个尚未开战的部署单位（清空部署用）。 */
	public void removeAttacker( RaidUnit u ){
		attackers.remove( u );
		if (unitOps != null) unitOps.unregister( u );
		unitLayer.remove( u );
		u.destroy();
	}

	//*************************** 每帧 ***************************

	public void update( float dt ){
		update( dt, null );
	}

	void update( float dt, BooleanSupplier hasReinforcements ){
		updateFx( dt );

		if (!started || finished){
			for (RaidUnit u : attackers) if (!u.dead) u.update( dt );
			sortWorldLayers();
			return;
		}

		timeLeft -= dt;
		if (mine == null && timeLeft <= 0f){
			finish();
			return;
		}
		if (mine == null && reinforcements.advance( dt, this::releaseDefender )) refreshLastHeroes();
		crowd.begin( dt );
		for (RaidUnit unit : attackers) crowd.add( unit );
		for (RaidUnit unit : defenders) crowd.add( unit );

		//炮塔预判：记录进攻单位本帧位移，换算成 px/秒；异常值归零
		float inv = 1f / Math.max( 0.001f, dt );
		for (RaidUnit u : attackers){
			u.prevX = u.x;
			u.prevY = u.y;
		}
		for (RaidUnit u : attackers){
			u.update( dt );
			if (campDestroyed){ finish(); return; }
		}
		for (RaidUnit u : defenders) u.update( dt );
		traps.update( dt, attackers, defenders );
		for (RaidUnit u : attackers){
			u.velX = (u.x - u.prevX) * inv;
			u.velY = (u.y - u.prevY) * inv;
			if (Math.abs( u.velX ) > 240f) u.velX = 0f;
			if (Math.abs( u.velY ) > 240f) u.velY = 0f;
		}
		updateTowers( dt );
		potions.update( dt, attackers, defenders, trapViews );
		updateProjectiles( dt );
		if (campDestroyed){ finish(); return; }

		for (RaidUnit copy : pendingFlyCopies){
			(copy.attacker ? attackers : defenders).add( copy );
			HomeYSortGroup.addSorted( unitLayer, copy, () -> copy.y );
		}
		pendingFlyCopies.clear();
		removeFlyCopies( attackers, false );
		removeFlyCopies( defenders, false );
		sortWorldLayers();

		boolean anyAlive = false;
		for (RaidUnit u : attackers) if (!u.dead) anyAlive = true;
		if (mine == null && !anyAlive && (hasReinforcements == null || !hasReinforcements.getAsBoolean())) finish();
	}

	void splitFly( RaidUnit parent ){
		if (!started || finished || mineMode()) return;
		Point cell = HomeFlySplit.freeNeighbor( parent.x, parent.y, terrain.tiles(), this::occupiedFlyCell );
		if (cell == null) return;
		RaidUnit copy = new RaidUnit( this, parent.attacker, parent.troop, parent.level,
				cell.x * 16f + 8f, cell.y * 16f + 8f, -1, null );
		copy.initializeFlyCopy( parent );
		pendingFlyCopies.add( copy );
	}

	/** 矿洞巨型史莱姆分裂：在相邻空格生成两只小史莱姆（生命取 splitHp，战斗内临时单位）。 */
	void splitGiantSlime( RaidUnit parent ){
		if (!started || finished || !mineMode()) return;
		HomeMonsterDef type = parent.mineType();
		if (type == null || type.splitCount <= 0) return;
		for (int i = 0; i < type.splitCount; i++){
			Point cell = HomeFlySplit.freeNeighbor( parent.x, parent.y, terrain.tiles(), this::occupiedFlyCell );
			if (cell == null) break;
			RaidUnit copy = new RaidUnit( this, true, HomeTroop.SLIME, parent.level,
					cell.x * 16f + 8f, cell.y * 16f + 8f, -1, null );
			copy.initializeGiantSlimeSplit( parent );
			pendingFlyCopies.add( copy );
		}
	}

	private boolean occupiedFlyCell( int x, int y ){
		return isBlocked( x, y ) || containsUnit( attackers, x, y ) || containsUnit( defenders, x, y )
				|| containsUnit( pendingFlyCopies, x, y );
	}

	private static boolean containsUnit( List<RaidUnit> units, int x, int y ){
		for (RaidUnit unit : units){
			if (!unit.dead && (int)(unit.x / 16f) == x && (int)(unit.y / 16f) == y) return true;
		}
		return false;
	}

	private void removeFlyCopies( ArrayList<RaidUnit> units, boolean all ){
		for (int i = units.size() - 1; i >= 0; i--){
			RaidUnit unit = units.get( i );
			if (all ? unit.isFlyCopy() : unit.expiredFlyCopy()){
				units.remove( i );
				unitLayer.remove( unit );
				unit.destroy();
			}
		}
	}

	private void updateFx( float dt ){
		for (BuildingView v : views.values()){
			v.updateFlash( dt );
			v.updateCannon( dt );
			v.updateParts( dt );
		}
		for (int i = puffs.size() - 1; i >= 0; i--){
			PuffFx p = puffs.get( i );
			if (!p.update( dt )){
				p.destroy();
				puffs.remove( i );
			}
		}
		Iterator<HomeExplosionFx> it = explosions.iterator();
		while (it.hasNext()){
			HomeExplosionFx fx = it.next();
			fx.update( dt );
			if (fx.done){
				fx.destroy();
				it.remove();
			}
		}
		Iterator<BeamFx> bit = beams.iterator();
		while (bit.hasNext()){
			BeamFx b = bit.next();
			b.t -= dt;
			if (b.t <= 0f){
				b.block.destroy();
				bit.remove();
			}
		}
	}

	private void updateTowers( float dt ){
		for (RaidBuilding b : towers){
			if (!b.alive() || mine != null && !b.data.operational()) continue;
			if (b.disruption > 0f){
				b.disruption -= dt;
				if (b.disruption > 0f) continue;
			}
			float[] cds = towerCds.get( b );
			if (cds == null){
				cds = new float[]{0f, 0f};
				towerCds.put( b, cds );
			}
			HomeBuilding d = b.data;
			float cx = b.centerX(), cy = b.centerY();

			if (d.type == HomeBuilding.Type.ARCHER_TOWER){
				BuildingView bv = views.get( b );
				int count = Math.max( 1, Math.min( 2, d.archerCount() ) );
				for (int i = 0; i < count; i++){
					cds[i] = Math.max( 0f, cds[i] - dt );
					if (cds[i] > 0f) continue;
					RaidUnit target = nearestAttacker( cx, cy, d.archerAttackRangePx(), d.type );
					if (target == null) continue;
					if (bv != null) bv.faceArcher( i, target.x );
					int dmg = Random.Int( d.archerDamageMin(), d.archerDamageMax() + 1 );
					//箭矢从塔顶弓箭手出手（无视图时退回塔中心）
					float sx = bv != null ? bv.archerX( i ) : cx;
					float sy = bv != null ? bv.archerY( i ) : cy;
					fireTowerShot( sx, sy, target, defenseResearch.archerDamage( dmg ), false );
					if (bv != null) bv.shootArcher( i );
					cds[i] = d.archerInterval();
				}
			} else if (d.type == HomeBuilding.Type.SPEAR_TOWER){
				cds[0] = Math.max( 0f, cds[0] - dt );
				if (cds[0] > 0f) continue;
				RaidUnit target = nearestAttacker( cx, cy, d.attackRangePx(), d.type );
				if (target == null) continue;
				int dmg = d.spearDamageMin()
						+ Random.Int( d.spearDamageMax() - d.spearDamageMin() + 1 );
				BuildingView bv = views.get( b );
				if (bv != null) bv.startThrow( target.x >= cx );
				//长矛从投手出手位置发射（无视图时退回塔中心）
				float sx = bv != null ? bv.handX : cx;
				float sy = bv != null ? bv.handY : cy;
				fireTowerShot( sx, sy, target, dmg, true );
				cds[0] = d.spearInterval();
			} else if (d.type == HomeBuilding.Type.CRYSTAL_TOWER){
				cds[0] = Math.max( 0f, cds[0] - dt );
				if (cds[0] > 0f) continue;
				RaidUnit target = nearestAttacker( cx, cy, d.attackRangePx(), d.type );
				if (target == null) continue;
				float multiplier = magicTowers.computeIfAbsent( b, key -> new HomeBattleTech.MagicTower() )
						.attack( defenseResearch, target, TIME_LIMIT - timeLeft );
				target.takeDamage( Math.round( d.crystalLaserDamage() * multiplier ), HomeDamage.MAGIC, false );
				if (!target.dead) target.status.apply( HomeStatus.Type.SLOW, 2f, 0.30f, b );
				sound.play( Assets.Sounds.RAY, cx, cy, 0.75f, 1f );
				showBeam( cx, cy - 12f, target.x, target.y - 8f );
				cds[0] = d.crystalChargeTime() + 1.5f + d.crystalCooldown();
			} else if (d.type == HomeBuilding.Type.CANNON_TOWER){
				CannonShot shot = cannonShots.get( b );
				if (shot != null){
					shot.releaseT -= dt;
					if (shot.releaseT <= 0f){
						cannonShots.remove( b );
						if (shot.target != null && !shot.target.dead){
							fireCannonShot( b, shot.target, shot.damage );
						}
					}
				}
				cds[0] = Math.max( 0f, cds[0] - dt );
				if (shot == null && cds[0] <= 0f){
					RaidUnit target = nearestAttacker( cx, cy, defenseResearch.cannonRange( d.attackRangePx() ), d.type );
					if (target != null){
						BuildingView bv = views.get( b );
						if (bv != null) bv.startCannonAttack();
						CannonShot next = new CannonShot();
						next.target = target;
						next.releaseT = HomeBuildingArt.CANNON_RELEASE_DELAY;
						next.damage = d.cannonDamageMin()
								+ Random.Int( d.cannonDamageMax() - d.cannonDamageMin() + 1 );
						cannonShots.put( b, next );
						cds[0] = d.cannonInterval();
					}
				}
			} else {
				cds[0] = Math.max( 0f, cds[0] - dt );
				if (cds[0] > 0f) continue;
				RaidUnit target = nearestAttacker( cx, cy, d.attackRangePx(), d.type );
				if (target == null) continue;
				fireTowerShot( cx, cy, target, d.towerDamage(), false );
				cds[0] = d.towerCooldown();
			}
		}
	}

	private void updateProjectiles( float dt ){
		for (int i = 0; i < projectiles.size(); ){
			Projectile p = projectiles.get( i );
			if (!p.update( dt )){
				projectiles.remove( i );
				p.destroy();
				p.hit();
				if (campDestroyed) return;
			} else i++;
		}
	}

	//*************************** 目标 ***************************

	RaidUnit nearestDefender( float wx, float wy, float range, RaidUnit seeker ){
		return nearestOpponent( defenders, wx, wy, range, seeker, false );
	}

	RaidUnit nearestMineEnemy( float wx, float wy, float range, RaidUnit seeker ){
		return nearestOpponent( attackers, wx, wy, range, seeker, true );
	}

	private RaidUnit nearestOpponent( List<RaidUnit> candidates, float wx, float wy, float range,
			RaidUnit seeker, boolean onlyVisible ){
		RaidUnit best = null;
		float bestD2 = range * range;
		for (RaidUnit u : candidates){
			if (!u.targetable() || !seeker.canTargetUnit( u ) || onlyVisible && !u.visible) continue;
			//平方距离比较，热路径不再调用 hypot
			float dx = u.x - wx, dy = u.y - wy;
			float d2 = dx * dx + dy * dy;
			if (d2 <= bestD2){
				bestD2 = d2;
				best = u;
			}
		}
		return best;
	}

	private RaidUnit nearestAttacker( float wx, float wy, float range, HomeBuilding.Type tower ){
		RaidUnit best = null;
		float bestD2 = range * range;
		for (RaidUnit u : attackers){
			if (!u.targetable() || u.troop.airborne() && !tower.targetsAir()) continue;
			float dx = u.x - wx, dy = u.y - wy;
			float d2 = dx * dx + dy * dy;
			if (d2 <= bestD2){
				bestD2 = d2;
				best = u;
			}
		}
		return best;
	}

	RaidUnit nearestReachableAttacker( RaidUnit defender, float range ){
		RaidUnit best = null;
		float bestD2 = Float.POSITIVE_INFINITY;
		float range2 = range * range;
		float detect2 = defender.troop.detectRangePx() * defender.troop.detectRangePx();
		boolean airborne = defender.troop.airborne();
		for (RaidUnit attacker : attackers){
			if (!attacker.targetable() || !defender.canTargetUnit( attacker )) continue;
			float dx = attacker.x - defender.x, dy = attacker.y - defender.y;
			float d2 = dx * dx + dy * dy;
			if (d2 >= bestD2 || (airborne || defender.troop.trainingGroundTroop()) && d2 > detect2) continue;
			//连通域查询 O(1)，与「A* 是否有路」等价；不再为每个候选敌人跑一次全图 A*。
			if (!airborne && d2 > range2
					&& !reachable( defender.x, defender.y, attacker.x, attacker.y )
					&& !clearLine( defender.x, defender.y, attacker.x, attacker.y )){
				continue;
			}
			best = attacker;
			bestD2 = d2;
		}
		return best;
	}

	public RaidBuilding nearestBuilding( float wx, float wy ){
		RaidBuilding best = null;
		float bestD2 = Float.MAX_VALUE;
		for (RaidBuilding b : buildings){
			if (!b.alive()) continue;
			float d2 = distanceToRectSq( wx, wy, b );
			if (d2 < bestD2){
				bestD2 = d2;
				best = b;
			}
		}
		return best;
	}

	public RaidBuilding nearestBuildingInRange( float wx, float wy, float range ){
		RaidBuilding b = nearestBuilding( wx, wy );
		return b != null && distanceToRectSq( wx, wy, b ) <= range * range ? b : null;
	}

	private static float distanceToRect( float wx, float wy, RaidBuilding b ){
		return (float)Math.sqrt( distanceToRectSq( wx, wy, b ) );
	}

	private static float distanceToRectSq( float wx, float wy, RaidBuilding b ){
		float left = b.data.worldX(), top = b.data.worldY();
		float right = left + b.data.worldW(), bottom = top + b.data.worldH();
		float nx = Math.max( left, Math.min( wx, right ) );
		float ny = Math.max( top, Math.min( wy, bottom ) );
		float dx = wx - nx, dy = wy - ny;
		return dx * dx + dy * dy;
	}

	//*************************** 碰撞/寻路 ***************************

	public RaidPath.Blocked blocked(){ return blocked; }

	public boolean isBlocked( int x, int y ){
		int tiles = terrain.tiles();
		if (x < 0 || y < 0 || x >= tiles || y >= tiles) return true;
		if (blockedCellsDirty) rebuildBlockedCells();
		return blockedCells[y * tiles + x];
	}

	private void rebuildBlockedCells(){
		int tiles = terrain.tiles();
		int size = tiles * tiles;
		if (blockedCells == null || blockedCells.length != size) blockedCells = new boolean[size];
		else Arrays.fill( blockedCells, false );
		for (int y = 0; y < tiles; y++){
			for (int x = 0; x < tiles; x++){
				blockedCells[y * tiles + x] = !terrain.walkable( x, y );
			}
		}
		for (RaidBuilding b : buildings){
			//快照时就损坏的建筑仍然立在地上，照常阻挡
			if (b.data == null || (!b.preDamaged() && b.destroyed)) continue;
			int x0 = Math.max( 0, b.data.x ), y0 = Math.max( 0, b.data.y );
			int x1 = Math.min( tiles, b.data.x + b.data.w ), y1 = Math.min( tiles, b.data.y + b.data.h );
			for (int y = y0; y < y1; y++){
				for (int x = x0; x < x1; x++){
					blockedCells[y * tiles + x] = true;
				}
			}
		}
		blockedCellsDirty = false;
		reachMap = null;
	}

	/** 阻挡状态变化（建筑被摧毁/新增）后调用，下次查询时按需重建。 */
	private void invalidateNavigation(){
		blockedCellsDirty = true;
		reachMap = null;
	}

	/** 两个世界坐标所在格是否属于同一可通行连通域。 */
	boolean reachable( float sx, float sy, float tx, float ty ){
		if (reachMap == null) reachMap = new RaidPath.ReachMap( blocked );
		return reachMap.reachable( sx, sy, tx, ty );
	}

	public boolean clearLine( float x0, float y0, float x1, float y1 ){
		float dx = x1 - x0, dy = y1 - y0;
		float len = (float)Math.hypot( dx, dy );
		if (len <= 1f) return true;
		int steps = (int)( len / 6f ) + 1;
		for (int i = 1; i < steps; i++){
			float t = i / (float)steps;
			int cx = (int)( (x0 + dx * t) / 16f );
			int cy = (int)( (y0 + dy * t) / 16f );
			if (isBlocked( cx, cy )) return false;
		}
		return true;
	}

	/** 地面单位直线行走校验：同时检查起点、沿途采样点与终点，绝不允许直线走进建筑占格。 */
	public boolean clearWalkLine( float x0, float y0, float x1, float y1 ){
		if (isBlocked( (int)Math.floor( x0 / 16f ), (int)Math.floor( y0 / 16f ) )) return false;
		if (isBlocked( (int)Math.floor( x1 / 16f ), (int)Math.floor( y1 / 16f ) )) return false;
		float dx = x1 - x0, dy = y1 - y0;
		float len = (float)Math.hypot( dx, dy );
		if (len <= 1f) return true;
		int steps = Math.max( 2, (int)( len / 4f ) + 1 );
		for (int i = 1; i <= steps; i++){
			float t = i / (float)steps;
			int cx = (int)Math.floor( (x0 + dx * t) / 16f );
			int cy = (int)Math.floor( (y0 + dy * t) / 16f );
			if (isBlocked( cx, cy )) return false;
		}
		return true;
	}

	/** 矿洞墙体判定：飞行单位只挡墙，不挡建筑与矿点。 */
	boolean mineWallAt( float wx, float wy ){
		if (mine == null) return false;
		return mine.wall( (int)(wx / 16f), (int)(wy / 16f) );
	}

	/** 矿洞飞行直线：只检查墙体，允许越过建筑、矿点与单位。 */
	boolean clearMineFlightLine( float x0, float y0, float x1, float y1 ){
		if (mine == null) return true;
		float dx = x1 - x0, dy = y1 - y0;
		float len = (float)Math.hypot( dx, dy );
		if (len <= 1f) return true;
		int steps = (int)( len / 6f ) + 1;
		for (int i = 1; i <= steps; i++){
			float t = i / (float)steps;
			if (mineWallAt( x0 + dx * t, y0 + dy * t )) return false;
		}
		return true;
	}

	/** 返回 (gx,gy) 附近最近的可通行格；找不到返回 null。 */
	public int[] freeCell( int gx, int gy ){
		if (!isBlocked( gx, gy )) return new int[]{gx, gy};
		for (int r = 1; r <= 12; r++){
			int[] best = null;
			int bestDist = Integer.MAX_VALUE;
			for (int dx = -r; dx <= r; dx++){
				for (int dy = -r; dy <= r; dy++){
					if (Math.abs( dx ) != r && Math.abs( dy ) != r) continue;
					int nx = gx + dx, ny = gy + dy;
					if (!isBlocked( nx, ny )){
						int d2 = dx * dx + dy * dy;
						if (d2 < bestDist){
							bestDist = d2;
							best = new int[]{nx, ny};
						}
					}
				}
			}
			if (best != null) return best;
		}
		return null;
	}

	//*************************** 伤害 ***************************

	void hitUnit( RaidUnit from, RaidUnit target, int damage ){
		if (target == null || !target.targetable() || damage <= 0) return;
		if (from != null) target.lastAttacker = from;
		//矿洞蝙蝠的空中撕咬仍按近战结算；其余沿用“飞行=非近战”的旧口径。
		boolean mineBatMelee = from != null && from.mineType() == com.shatteredpixel.shatteredpixeldungeon.home.HomeMonsterDef.MINE_BAT;
		boolean melee = from != null && !from.rangedAttack() && (mineBatMelee || !from.troop.airborne());
		if (melee && !from.troop.airborne() && target.troop.trait == HomeTroop.Trait.SNAKE_DODGE_POISON
				&& (!enemyAdjacent( target ) || Random.Float() < 0.5f)){
			sound.play( Assets.Sounds.MISS, target.x, target.y, 0.65f, 1f );
			return;
		}
		//老鹰（2026-12-10）：飞行期间对远程物理弹道（含塔箭）50% 闪避；魔法/毒/爆炸/近战不闪避
		if (!melee && target.troop == HomeTroop.EAGLE && Random.Float() < HomeTroop.EAGLE_DODGE_CHANCE){
			sound.play( Assets.Sounds.MISS, target.x, target.y, 0.65f, 1f );
			return;
		}
		sound.play( melee ? Assets.Sounds.HIT
				: Assets.Sounds.HIT_ARROW, target.x, target.y, 0.7f, 1f );
		target.takeDamage( damage, HomeDamage.PHYSICAL, melee );
		if (from == null || target.dead) return;
		if (from.troop.trait == HomeTroop.Trait.SNAKE_DODGE_POISON
				&& !target.troop.ranged() && !target.troop.airborne()){
			int bonus = Random.IntRange( from.troop.poisonBonusMin( from.level ), from.troop.poisonBonusMax( from.level ) );
			target.takeDamage( bonus, HomeDamage.POISON, false );
			if (!target.dead && !target.status.poisoned() && Random.Float() < 0.35f){
				target.status.apply( HomeStatus.Type.POISON, 4f, 1f, from );
			}
		}
		if (!target.dead && from.troop.trait == HomeTroop.Trait.SHIELD_BEARER && Random.Float() < 0.5f){
			float dx = target.x - from.x, dy = target.y - from.y;
			float distance = (float)Math.hypot( dx, dy );
			if (distance > 0f) target.knockback( 8f * dx / distance, 8f * dy / distance );
		}
	}

	private boolean enemyAdjacent( RaidUnit target ){
		for (RaidUnit enemy : target.attacker ? defenders : attackers){
			if (!enemy.dead && Math.hypot( enemy.x - target.x, enemy.y - target.y ) <= 16f) return true;
		}
		return false;
	}

	void damageBuilding( RaidBuilding b, int dmg, HomeDamage type ){
		if (finished || b == null || !b.alive()) return;
		int real = b.damage( dmg, type == HomeDamage.EXPLOSION );
		BuildingView view = views.get( b );
		if (view != null) view.refresh( real > 0 );
		if (b.destroyed){
			invalidateNavigation();
			destroyed.add( b.data );
			if (b.data.type == HomeBuilding.Type.BATTLE_POTION_ROOM) brewingDestroyedAt = System.currentTimeMillis();
			if (view != null) view.showDestroyed();
			if (b.data.type == HomeBuilding.Type.WALL) refreshWallNeighborhood( b.data.x, b.data.y );
			// The current attack may still have splash targets or a self-destruct casualty to record.
			if (b.camp()) campDestroyed = true;
		}
	}

	void onUnitDied( RaidUnit u ){
		if (unitOps != null) unitOps.unregister( u );
		if (mine != null && u.source != null){
			HomeData.troopUnitDied( u.source );
			return;
		}
		if (mine != null && u.attacker){
			HomeMonsterDef type = u.mineType();
			if (type != null && !u.isGiantSlimeSplit()){
				if (type.foodDrop > 0) mine.addFoodDrop( u.x, u.y, type.foodDrop );
				if (type.splitCount > 0) splitGiantSlime( u );
				RaidUnit killer = u.lastAttacker;
				if (type.xp > 0 && killer != null && !killer.dead
						&& !killer.attacker && killer.source != null){
					HomeData.awardFlatKillExp( killer.source, type.xp );
				}
			}
			return;
		}
		if (u.attacker){
			if (u.source != null && !fallenAttackers.contains( u.source )){
				fallenAttackers.add( u.source );
			}
		} else if (u.defenderIndex >= 0 && !defenderDeaths.contains( u.defenderIndex )){
			defenderDeaths.add( u.defenderIndex );
			if (u.troop.infantry()) refreshLastHeroes();
		}
	}

	public void explode( RaidUnit source, float radius, int dmg ){
		sound.play( Assets.Sounds.BLAST, source.x, source.y, 1f, 1f );
		HomeExplosionFx fx = new HomeExplosionFx( source.x, source.y, radius, true );
		fxLayer.add( fx );
		explosions.add( fx );

		for (RaidBuilding b : buildings){
			if (!b.alive()) continue;
			if (distanceToRect( source.x, source.y, b ) <= radius){
				damageBuilding( b, source.troop.damageAgainstBuilding( dmg, b.data.type ), HomeDamage.EXPLOSION );
			}
		}
		for (RaidUnit u : new ArrayList<>( defenders )){
			if (u.dead || u.troop.airborne()) continue;
			if (Math.hypot( u.x - source.x, u.y - source.y ) <= radius){
				u.takeDamage( dmg, HomeDamage.EXPLOSION, false );
			}
		}
		//进攻方自爆不误伤友军
	}

	public void fireProjectile( RaidUnit from, RaidUnit target, int dmg, boolean arc ){
		if (from.troop == HomeTroop.CORROSIVE_SLIME){
			fireCorrosiveBolt( from, target, null, dmg );
			return;
		}
		boolean spear = from.troop == HomeTroop.SPEAR_GOBLIN;
		sound.play( spear ? Assets.Sounds.ATK_CROSSBOW : Assets.Sounds.ATK_SPIRITBOW, from.x, from.y, 0.85f, 1f );
		float dist = (float)Math.hypot( target.x - from.x, target.y - from.y );
		Projectile shot = new Projectile( from.x, from.y - 12f, target, null, dmg,
				spear ? 160f : 170f, spear, spear ? 0xFFFFFFFF : 0xFFFFF0C0, arc ? 0.28f * dist : 0f );
		shot.source = from;
		projectiles.add( shot );
	}

	public void fireProjectile( RaidUnit from, RaidBuilding target, int dmg, boolean arc ){
		if (from.troop == HomeTroop.CORROSIVE_SLIME){
			fireCorrosiveBolt( from, null, target, dmg );
			return;
		}
		boolean spear = from.troop == HomeTroop.SPEAR_GOBLIN;
		sound.play( spear ? Assets.Sounds.ATK_CROSSBOW : Assets.Sounds.ATK_SPIRITBOW, from.x, from.y, 0.85f, 1f );
		float dist = distanceToRect( from.x, from.y, target );
		projectiles.add( new Projectile( from.x, from.y - 12f, null, target, dmg,
				spear ? 160f : 170f, spear, spear ? 0xFFFFFFFF : 0xFFFFF0C0, arc ? 0.28f * dist : 0f ) );
	}

	private void fireCorrosiveBolt( RaidUnit from, RaidUnit target, RaidBuilding building, int damage ){
		Projectile bolt = new Projectile( from.x, from.y, target, building, damage,
				140f, true, 0xFF8ED344, 0f );
		bolt.fixedLanding = true;
		bolt.corrosionSource = from;
		bolt.source = from;
		projectiles.add( bolt );
	}

	private void fireTowerShot( float x, float y, RaidUnit target, int dmg, boolean spear ){
		sound.play( spear ? Assets.Sounds.ATK_CROSSBOW
				: Assets.Sounds.ATK_SPIRITBOW, x, y, 0.75f, 1f );
		projectiles.add( new Projectile( x, y - 12f, target, null, dmg, 300f, spear, 0xFFFFFFFF, 0f ) );
	}

	/** 炮塔开火：固定预判落点 + 落地范围伤害（照搬精灵保卫战普通炮塔）。 */
	private void fireCannonShot( RaidBuilding b, RaidUnit target, int dmg ){
		BuildingView v = views.get( b );
		float mx = v != null ? v.cannonMuzzleX() : b.centerX();
		float my = v != null ? v.cannonMuzzleY() : b.centerY();
		Sample.INSTANCE.play( Assets.Sounds.CANNON_SHOT, 0.55f, 1f );
		spawnPuff( mx, my, 16f * 1.1f, 0.16f, 0.5f, 0xFFFFAA44, "sprites/elfdefense/fx_spark.png" );

		HomeBuilding d = b.data;
		float distPx = (float)Math.hypot( target.x - mx, target.y - my );
		float distCells = distPx / 16f;
		float flight = d.cannonFlightTime( distCells );
		float speed = distPx / Math.max( 0.01f, flight );
		float arcH = d.cannonArcHeight( distCells ) * 16f;

		float errX = target.velX == 0f ? 0f : Random.Float( 0f, 0.10f * 16f );
		float errY = target.velY == 0f ? 0f : Random.Float( -0.10f * 16f, 0f );
		float landX = target.x + target.velX * flight + errX;
		float landY = target.y + target.velY * flight + errY;

		projectiles.add( new Projectile( mx, my - 12f, target, dmg, speed, arcH, true,
				landX, landY, d.cannonSplashRadiusCells() * 16f,
				d.cannonCenterRadiusCells() * 16f, d.cannonSplashRatio() ) );
	}

	/** 炮塔落地：中心全额，外围按比例。 */
	private void cannonExplode( float wx, float wy, int dmg,
			float outer, float inner, float ratio ){
		sound.play( Assets.Sounds.CANNON_BOOM, wx, wy, 0.5f, 0.85f );
		HomeExplosionFx fx = new HomeExplosionFx( wx, wy, outer );
		fxLayer.add( fx );
		explosions.add( fx );

		for (RaidUnit u : new ArrayList<>( attackers )){
			if (u.dead || u.troop.airborne()) continue;
			float dd = (float)Math.hypot( u.x - wx, u.y - wy );
			if (dd > outer) continue;
			int damage = dd <= inner ? dmg : Math.max( 1, Math.round( dmg * ratio ) );
			if (u.troop == HomeTroop.SLIME) damage = Math.max( 1, Math.round( damage * 0.8f ) );
			u.takeDamage( damage, HomeDamage.EXPLOSION, false );
		}
	}

	private void spawnPuff( float x, float y, float size, float life, float alpha, int tint, String texture ){
		puffs.add( new PuffFx( x, y, size, life, alpha, tint, texture ) );
	}

	private void showBeam( float x0, float y0, float x1, float y1 ){
		float len = (float)Math.hypot( x1 - x0, y1 - y0 );
		if (len <= 1f) return;
		ColorBlock beam = new ColorBlock( 1, 2, 0xCC66CCFF );
		beam.origin.set( 0f, 1f );
		beam.x = x0;
		beam.y = y0;
		beam.angle = (float)Math.toDegrees( Math.atan2( y1 - y0, x1 - x0 ) );
		beam.scale.set( len, 1f );
		fxLayer.add( beam );
		beams.add( new BeamFx( beam, 0.18f ) );
	}

	private void finish(){
		if (finished) return;
		finished = true;
		//清理残留的 DM-200 导弹标记圈（2026-12-10）
		for (Image ring : missileMarkers.values()){
			ring.killAndErase();
			ring.destroy();
		}
		missileMarkers.clear();
		removeFlyCopies( attackers, true );
		removeFlyCopies( defenders, true );
		for (RaidUnit copy : pendingFlyCopies) copy.destroy();
		pendingFlyCopies.clear();
		for (RaidUnit unit : attackers){
			unit.status.clear();
			if (unit.ronin != null) unit.ronin.clear();
		}
		for (RaidUnit unit : defenders){
			unit.status.clear();
			if (unit.ronin != null) unit.ronin.clear();
		}
		traps.end();
		potions.end();
		for (Projectile p : projectiles) p.destroy();
		projectiles.clear();
		cannonShots.clear();
		if (listener != null) listener.onBattleEnd();
	}

	//*************************** 2026-12-10 新增单位武器（DM-200 导弹 / 骷髅热气球炸弹） ***************************

	/** DM-200 导弹索敌：射程内完好建筑（含防御塔），跳过上次标记目标（每次不重复标记同一目标）。 */
	RaidBuilding missileTargetFor( float wx, float wy, float range, RaidBuilding exclude ){
		RaidBuilding best = null;
		float bestD2 = range * range;
		for (RaidBuilding b : buildings){
			if (!b.alive() || b == exclude) continue;
			float dx = wx - b.centerX(), dy = wy - b.centerY();
			float d2 = dx * dx + dy * dy;
			if (d2 <= bestD2){
				bestD2 = d2;
				best = b;
			}
		}
		return best;
	}

	/** DM-200 导弹标记圈：跟踪建筑中心，1 秒倒计时后发射；被打断/目标被毁/死亡时由发射方移除。 */
	void addMissileMarker( RaidUnit owner, RaidBuilding target ){
		Image ring = new Image( "sprites/home/select_ring.png" );
		float size = Math.max( target.data.worldW(), target.data.worldH() ) + 8f;
		ring.scale.set( size / 16f );
		ring.x = target.centerX() - 8f * ring.scale.x;
		ring.y = target.centerY() - 8f * ring.scale.y;
		ring.hardlight( 0xFFFF5544 );
		fxLayer.add( ring );
		missileMarkers.put( owner, ring );
	}

	/** 移除指定单位的导弹标记圈。 */
	void removeMissileMarker( RaidUnit owner ){
		Image ring = missileMarkers.remove( owner );
		if (ring != null){
			ring.killAndErase();
			ring.destroy();
		}
	}

	/** DM-200 发射导弹：炮弹外观弹道直飞建筑中心（锁定落点），命中后溅射爆炸（不吃建筑减免）。 */
	void fireMissile( RaidUnit from, RaidBuilding target, int dmg ){
		sound.play( Assets.Sounds.BLAST, from.x, from.y, 0.6f, 1.6f );
		Projectile missile = new Projectile( from.x, from.y - 12f, null, dmg,
				240f, 0f, true, target.centerX(), target.centerY(),
				from.troop.missileRadiusPx(), from.troop.missileCenterPx(), HomeTroop.SPLASH_RATIO );
		missile.splashExplode = true;
		missile.splashSource = from;
		projectiles.add( missile );
	}

	/** 骷髅热气球扔弹：标记落点指示圈 + 抛物线炸弹，0.5 秒后落地爆炸（中心 0.5 格全额、1 格内 50%）。 */
	void fireBomb( RaidUnit from, float landX, float landY, int dmg ){
		float dist = (float)Math.hypot( landX - from.x, landY - from.y );
		Projectile bomb = new Projectile( from.x, from.y - 14f, null, dmg,
				Math.max( 48f, dist / HomeTroop.BALLOON_BOMB_FUSE_SECONDS ),
				20f, true, landX, landY,
				from.troop.balloonRadiusPx(), from.troop.balloonCenterPx(), HomeTroop.SPLASH_RATIO );
		bomb.splashExplode = true;
		bomb.splashSource = from;
		projectiles.add( bomb );
		//落点圆形指示圈：与炸弹飞行同步 0.5 秒
		spawnPuff( landX, landY, 26f, HomeTroop.BALLOON_BOMB_FUSE_SECONDS, 0.85f, 0xFFFF6644,
				"sprites/home/select_ring.png" );
	}

	/**
	 * 溅射爆炸（DM-200 导弹 / 骷髅热气球炸弹，2026-12-10）：
	 * 中心半径内全额、溅射半径内按比例；命中地面单位与建筑，飞行单位免疫；
	 * 只伤发射方的敌方阵营（不误伤友军），伤害不吃对建筑减免。
	 */
	void explodeSplash( RaidUnit source, float wx, float wy, int dmg, float inner, float outer, float ratio ){
		sound.play( Assets.Sounds.BLAST, wx, wy, 1f, 1f );
		HomeExplosionFx fx = new HomeExplosionFx( wx, wy, outer, true );
		fxLayer.add( fx );
		explosions.add( fx );
		for (RaidBuilding b : buildings){
			if (!b.alive()) continue;
			float dx = wx - b.centerX(), dy = wy - b.centerY();
			//以建筑外接矩形近似：中心距减去半宽半高的最大分量
			float edgeDist = Math.max( Math.abs( dx ) - b.data.worldW() / 2f, Math.abs( dy ) - b.data.worldH() / 2f );
			float d = Math.max( 0f, Math.max( edgeDist, (float)Math.hypot( dx, dy ) - Math.min( b.data.worldW(), b.data.worldH() ) / 2f ) );
			if (d > outer) continue;
			int val = d <= inner ? dmg : Math.max( 1, Math.round( dmg * ratio ) );
			damageBuilding( b, val, HomeDamage.EXPLOSION );
		}
		//骷髅热气球只能攻击建筑，不伤害任何步兵/单位
		if (source != null && source.troop == HomeTroop.SKELETON_BALLOON) return;
		ArrayList<RaidUnit> pool = source != null && source.attacker ? defenders : attackers;
		for (RaidUnit unit : new ArrayList<>( pool )){
			if (unit.dead || unit.troop.airborne()) continue;
			float d = (float)Math.hypot( unit.x - wx, unit.y - wy );
			if (d > outer) continue;
			int val = d <= inner ? dmg : Math.max( 1, Math.round( dmg * ratio ) );
			unit.takeDamage( val, HomeDamage.EXPLOSION, false );
		}
	}

	//*************************** 防守驻军 ***************************

	private void prepareDefenders(){
		ArrayList<RaidBuilding> shelters = new ArrayList<>();
		HashMap<String, RaidBuilding> byId = new HashMap<>();
		RaidBuilding camp = null;
		for (RaidBuilding building : buildings){
			if (building.camp()) camp = building;
			if (!garrisonAvailable( building )) continue;
			shelters.add( building );
			byId.put( building.data.garrisonId(), building );
		}
		shelters.sort( (a, b) -> Boolean.compare( a.camp(), b.camp() ) );
		HashMap<RaidBuilding, Integer> counts = new HashMap<>();
		RaidBuilding[] assigned = new RaidBuilding[snapshot.units.size()];
		ArrayList<Integer> order = new ArrayList<>();
		for (int i = 0; i < snapshot.units.size(); i++){
			HomeSnapshot.UnitEntry entry = snapshot.units.get( i );
			//2026-12-10：老鹰/骷髅热气球不参与防守——不出场、不占驻军容量、不进出场次序
			if (entry == null || entry.troop == null || !entry.troop.joinsDefense()) continue;
			order.add( i );
			RaidBuilding building = byId.get( entry.garrisonId );
			if (building == null || counts.getOrDefault( building, 0 ) >= HomeGarrison.capacity( building.data )) continue;
			assigned[i] = building;
			counts.merge( building, 1, Integer::sum );
		}
		order.sort( (a, b) -> Long.compare( snapshot.units.get( a ).garrisonSince, snapshot.units.get( b ).garrisonSince ) );
		for (int index : order){
			HomeSnapshot.UnitEntry entry = snapshot.units.get( index );
			RaidBuilding building = assigned[index];
			if (building == null && !"".equals( entry.garrisonId )){
				for (RaidBuilding candidate : shelters){
					if (counts.getOrDefault( candidate, 0 ) < HomeGarrison.capacity( candidate.data )){
						building = candidate;
						counts.merge( building, 1, Integer::sum );
						break;
					}
				}
			}
			if (building != null){
				reinforcements.add( building, index );
				if (entry.troop.infantry()) waitingInfantry++;
			} else {
				HashSet<Integer> occupied = occupiedSpawnCells( entry.troop );
				int[] cell = nearbySpawnCell( camp, occupied );
				if (cell != null) spawnDefender( index, cell );
			}
		}
	}

	private boolean garrisonAvailable( RaidBuilding building ){
		return building.alive() && HomeGarrison.available( building.data );
	}

	private boolean releaseDefender( RaidBuilding origin, int index ){
		HomeSnapshot.UnitEntry entry = snapshot.units.get( index );
		HashSet<Integer> occupied = occupiedSpawnCells( entry.troop );
		int[] cell;
		if (garrisonAvailable( origin )){
			cell = defenderExit( origin, occupied );
		} else {
			cell = null;
			float nearest = Float.MAX_VALUE;
			for (RaidBuilding building : buildings){
				if (!garrisonAvailable( building )) continue;
				float distance = Math.abs( building.centerX() - origin.centerX() ) + Math.abs( building.centerY() - origin.centerY() );
				if (distance >= nearest) continue;
				int[] exit = defenderExit( building, occupied );
				if (exit != null){
					cell = exit;
					nearest = distance;
				}
			}
			if (cell == null) cell = nearbySpawnCell( origin, occupied );
		}
		if (cell == null) return false;
		spawnDefender( index, cell );
		if (entry.troop.infantry()) waitingInfantry--;
		return true;
	}

	private void spawnDefender( int index, int[] cell ){
		HomeSnapshot.UnitEntry entry = snapshot.units.get( index );
		RaidUnit unit = new RaidUnit( this, false, entry.troop, entry.level,
				cell[0] * 16f + 8f, cell[1] * 16f + 8f, index, null );
		defenders.add( unit );
		HomeYSortGroup.addSorted( unitLayer, unit, () -> unit.y );
	}

	private HashSet<Integer> occupiedSpawnCells( HomeTroop troop ){
		HashSet<Integer> occupied = new HashSet<>();
		for (RaidUnit unit : defenders) recordSpawnOccupancy( troop, occupied, unit );
		for (RaidUnit unit : attackers) recordSpawnOccupancy( troop, occupied, unit );
		return occupied;
	}

	private void recordSpawnOccupancy( HomeTroop troop, HashSet<Integer> occupied, RaidUnit unit ){
		if (!unit.dead && troop.airborne() == unit.troop.airborne()){
			occupied.add( (int)(unit.y / 16f) * terrain.tiles() + (int)(unit.x / 16f) );
		}
	}

	private int[] defenderExit( RaidBuilding building, HashSet<Integer> occupied ){
		return HomeGarrison.exit( building.data, building.centerX(), building.centerY(),
				(x, y) -> !isBlocked( x, y ) && !occupied.contains( y * terrain.tiles() + x ) );
	}

	private int[] nearbySpawnCell( RaidBuilding building, HashSet<Integer> occupied ){
		int gx = building == null ? terrain.tiles() / 2 : (int)(building.centerX() / 16f);
		int gy = building == null ? terrain.tiles() / 2 : (int)(building.centerY() / 16f);
		for (int radius = 0; radius < terrain.tiles(); radius++){
			for (int y = Math.max( 0, gy - radius ); y <= Math.min( terrain.tiles() - 1, gy + radius ); y++){
				for (int x = Math.max( 0, gx - radius ); x <= Math.min( terrain.tiles() - 1, gx + radius ); x++){
					if (Math.max( Math.abs( x - gx ), Math.abs( y - gy ) ) != radius || isBlocked( x, y )) continue;
					if (!occupied.contains( y * terrain.tiles() + x )) return new int[]{x, y};
				}
			}
		}
		return null;
	}

	//*************************** 内部类 ***************************

	private static final class CannonShot {
		RaidUnit target;
		int damage;
		float releaseT;
	}

	private static final class BeamFx {
		final ColorBlock block;
		float t;
		BeamFx( ColorBlock block, float t ){
			this.block = block;
			this.t = t;
		}
	}

	/** 炮塔烟尘/炮口火花。 */
	private final class PuffFx {
		final Image img;
		final float cx, cy, size, life, alpha;
		float t;

		PuffFx( float x, float y, float size, float life, float alpha, int tint, String texture ){
			this.cx = x;
			this.cy = y;
			this.size = size;
			this.life = Math.max( 0.01f, life );
			this.alpha = alpha;
			img = new Image( texture );
			img.origin.set( img.width / 2f, img.height / 2f );
			float s = size / Math.max( 1f, img.width );
			img.scale.set( s, s );
			img.x = cx - img.width * s / 2f;
			img.y = cy - img.height * s / 2f;
			if (tint != 0xFFFFFFFF) img.hardlight( tint );
			fxLayer.add( img );
		}

		boolean update( float dt ){
			t += dt;
			float k = Math.min( 1f, t / life );
			float s = size / Math.max( 1f, img.width ) * (0.75f + 0.5f * k);
			img.scale.set( s, s );
			img.x = cx - img.width * s / 2f;
			img.y = cy - img.height * s / 2f;
			img.alpha( Math.max( 0f, alpha * (1f - k) ) );
			return t < life;
		}

		void destroy(){
			img.killAndErase();
			img.destroy();
		}
	}

	private final class Projectile {
		final Image img;
		float x, y;
		final RaidUnit targetUnit;
		final RaidBuilding targetBuilding;
		final float damage;
		float speed;
		float arcH;
		final float startX, startY;
		float traveled;
		float lockX, lockY;
		/** 炮塔炮弹：固定落点、落地范围伤害。 */
		boolean cannonShell, fixedLanding;
		float splashOuter, splashInner, splashRatio, trailTimer;
		/** DM-200 导弹 / 骷髅热气球炸弹（2026-12-10）：锁定落点溅射爆炸，落点标记后必爆。 */
		boolean splashExplode;
		RaidUnit splashSource;
		/** 弓箭手的箭矢：参考精灵保卫战，开火即锁定预判落点，飞行中不再追踪。 */
		boolean ballisticArrow;
		RaidUnit corrosionSource;
		boolean blockedBolt;
		/** 开火瞬间的朝向（度），飞行中保持不变。 */
		float aimAngle;
		/** 开火单位：用于矿洞击杀经验归属；塔与炮塔为空。 */
		RaidUnit source;
		/** 箭矢命中判定半径（px）：参考精灵保卫战 arrow.hit_distance = 0.45 格。 */
		static final float ARROW_HIT_RADIUS = 0.45f * 16f;

		/** 炮塔炮弹构造：固定预判落点。 */
		Projectile( float x, float y, RaidUnit targetUnit, float damage, float speed, float arcH,
				boolean cannonShell, float landX, float landY,
				float splashOuter, float splashInner, float splashRatio ){
			this.x = x;
			this.y = y;
			this.targetUnit = targetUnit;
			this.targetBuilding = null;
			this.damage = damage;
			this.speed = speed;
			this.arcH = arcH;
			this.startX = x;
			this.startY = y;
			this.cannonShell = cannonShell;
			this.fixedLanding = cannonShell;
			this.splashOuter = splashOuter;
			this.splashInner = splashInner;
			this.splashRatio = splashRatio;
			this.lockX = landX;
			this.lockY = landY;

			img = new Image( HomeBuildingArt.CANNON_PROJECTILE );
			img.origin.set( img.width / 2f, img.height / 2f );
			img.scale.set( 0.40f );
			fxLayer.add( img );
			sync();
		}

		Projectile( float x, float y, RaidUnit targetUnit, RaidBuilding targetBuilding,
				float damage, float speed, boolean spear, int tint, float arcH ){
			this.x = x;
			this.y = y;
			this.targetUnit = targetUnit;
			this.targetBuilding = targetBuilding;
			this.damage = damage;
			this.speed = speed;
			this.arcH = arcH;
			this.startX = x;
			this.startY = y;
			this.lockX = targetX();
			this.lockY = targetY();

			img = new Image( spear ? "sprites/elfdefense/proj_spear.png"
					: "sprites/elfdefense/proj_arrow.png" );
			img.origin.set( img.width / 2f, img.height / 2f );
			img.scale.set( spear ? 0.6f : 1.25f );
			if (tint != 0xFFFFFFFF) img.hardlight( tint );
			if (!spear) aimArrow();
			fxLayer.add( img );
			sync();
		}

		/**
		 * 参考精灵保卫战箭矢弹道：开火瞬间按目标速度算提前量并锁定落点，
		 * 飞行时长 = 0.30 + 0.10×距离（上限 0.75 秒），
		 * 弧高 = 0.20 + 0.08×距离（上限 0.9 格），箭头朝向固定为开火方向。
		 */
		private void aimArrow(){
			ballisticArrow = true;
			float distCells = (float)Math.hypot( lockX - startX, lockY - startY ) / 16f;
			float time = Math.min( 0.75f, 0.30f + 0.10f * distCells );
			float vx = targetUnit != null ? targetUnit.velX : 0f;
			float vy = targetUnit != null ? targetUnit.velY : 0f;
			if (vx != 0f) lockX += vx * time + Random.Float( 0f, 0.10f * 16f );
			if (vy != 0f) lockY += vy * time + Random.Float( -0.10f * 16f, 0f );
			arcH = Math.min( 0.9f, 0.20f + 0.08f * distCells ) * 16f;
			speed = (float)Math.hypot( lockX - startX, lockY - startY ) / time;
			aimAngle = (float)Math.toDegrees( Math.atan2( lockY - startY, lockX - startX ) );
		}

		float targetX(){
			return targetUnit != null ? targetUnit.x : targetBuilding.centerX();
		}

		float targetY(){
			return targetUnit != null ? targetUnit.y : targetBuilding.centerY();
		}

		boolean targetAlive(){
			return targetUnit != null ? targetUnit.targetable() : targetBuilding.alive();
		}

		boolean update( float dt ){
			if (!fixedLanding && !ballisticArrow && targetAlive()){
				lockX = targetX();
				lockY = targetY();
			}
			float dx = lockX - x, dy = lockY - y;
			float len = (float)Math.hypot( dx, dy );

			if (arcH > 0f){
				float totalLen = (float)Math.hypot( lockX - startX, lockY - startY );
				traveled += speed * dt;
				float p = totalLen > 0f ? Math.min( 1f, traveled / totalLen ) : 1f;
				x = startX + (lockX - startX) * p;
				y = startY + (lockY - startY) * p - arcH * 4f * p * (1f - p);
				if (ballisticArrow) img.angle = aimAngle;
				else if (!cannonShell){
					float vertical = lockY - startY - 4f * arcH * (1f - 2f * p);
					img.angle = (float)Math.toDegrees( Math.atan2( vertical, lockX - startX ) );
				}
				if (cannonShell){
					trailTimer += dt;
					if (trailTimer >= 0.055f){
						trailTimer -= 0.055f;
						spawnPuff( x, y, 16f * 0.30f, 0.20f, 0.6f, 0xFFFFFFFF,
								HomeBuildingArt.FX_PUFF );
					}
				}
				sync();
				return p < 1f;
			}

			float step = speed * dt;
			if (corrosionSource != null && len > 0f){
				float distance = Math.min( step + 4f, len );
				int slices = Math.max( 1, (int)Math.ceil( distance / 3f ) );
				for (int i = 1; i <= slices; i++){
					float progress = distance * i / (len * slices);
					int cx = (int)((x + dx * progress) / 16f), cy = (int)((y + dy * progress) / 16f);
					if (isBlocked( cx, cy ) && (targetBuilding == null || !targetBuilding.occupied( cx, cy ))){
						blockedBolt = true;
						return false;
					}
				}
			}
			if (len <= step + 4f){
				return false;
			}
			x += dx / len * step;
			y += dy / len * step;
			img.angle = (float)Math.toDegrees( Math.atan2( dy, dx ) );
			sync();
			return true;
		}

		void destroy(){
			img.killAndErase();
			img.destroy();
		}

		void hit(){
			if (blockedBolt) return;
			//DM-200 导弹 / 骷髅热气球炸弹（2026-12-10）：按锁定落点溅射爆炸（目标中途死亡也照爆）
			if (splashExplode){
				explodeSplash( splashSource, lockX, lockY, Math.round( damage ),
						splashInner, splashOuter, splashRatio );
				return;
			}
			if (cannonShell){
				cannonExplode( lockX, lockY, Math.round( damage ),
						splashOuter, splashInner, splashRatio );
				return;
			}
			if (!targetAlive()) return;
			if (corrosionSource != null && targetUnit != null){
				if (Math.hypot( targetUnit.x - lockX, targetUnit.y - lockY ) > ARROW_HIT_RADIUS) return;
				boolean splash = targetUnit.troop.infantry();
				hitUnit( corrosionSource, targetUnit, Math.round( damage ) );
				if (splash){
					for (RaidUnit unit : corrosionSource.attacker ? defenders : attackers){
						if (unit.targetable() && !unit.troop.airborne() && Math.hypot( unit.x - lockX, unit.y - lockY ) <= 8f){
							unit.status.applyCorrosiveSlime( corrosionSource );
						}
					}
				}
				return;
			}
			if (ballisticArrow && targetUnit != null){
				// 参考精灵保卫战：箭矢只命中落点 0.45 格内的目标，目标走开即射空
				float ax = targetUnit.x - lockX, ay = targetUnit.y - lockY;
				if (ax * ax + ay * ay > ARROW_HIT_RADIUS * ARROW_HIT_RADIUS) return;
			}
			if (targetUnit != null) hitUnit( source, targetUnit, Math.round( damage ) );
			else damageBuilding( targetBuilding, Math.round( damage ),
					corrosionSource == null ? HomeDamage.PHYSICAL : HomeDamage.CORROSION );
		}

		void sync(){
			img.x = x - img.width * img.scale.x / 2f;
			img.y = y - img.height * img.scale.y / 2f;
		}
	}

	private final class BuildingView extends Group {
		final RaidBuilding rb;
		final Image art;
		final ColorBlock shade;
		final ColorBlock hpBg, hpFg;
		float flashT;
		/** 炮塔开火动画。 */
		boolean cannonAttacking;
		float cannonAnimT;

		/** 塔顶可动部件：投矛塔投手 / 弓箭塔弓箭手（否则进攻时防守方塔上单位不可见）。 */
		Image thrower;
		Image[] archers;
		float[] archerShotT;
		float archerAnimT;
		final float[] archerX = new float[2];
		final float[] archerY = new float[2];
		boolean throwing;
		float throwT;
		boolean throwRight = true;
		float handX, handY;
		float artX, artY, artScale;

		BuildingView( RaidBuilding rb ){
			this.rb = rb;
			HomeBuilding hb = rb.data;
			float x = hb.worldX(), y = hb.worldY(), w = hb.worldW(), h = hb.worldH();

			art = buildArt( hb, x, y, w, h );
			if (art != null) add( art );
			if (art != null){
				artX = art.x;
				artY = art.y;
				artScale = art.scale.x;
				if (hb.type == HomeBuilding.Type.SPEAR_TOWER){
					setupThrower( hb );
				} else if (hb.type == HomeBuilding.Type.ARCHER_TOWER){
					setupArchers( hb );
				}
			}

			shade = new ColorBlock( (int)w, (int)h, 0x99000000 );
			shade.x = x;
			shade.y = y;
			shade.visible = false;
			add( shade );

			hpBg = new ColorBlock( 24, 4, 0xFF161616 );
			hpFg = new ColorBlock( 22, 2, 0xFFE0C040 );
			hpBg.visible = false;
			hpFg.visible = false;
			add( hpBg );
			add( hpFg );

			if (rb.preDamaged()) showDestroyed();
		}

		private Image buildArt( HomeBuilding hb, float x, float y, float w, float h ){
			Image img;
			if (hb.type == HomeBuilding.Type.WALL){
				img = new Image( HomeBuildingArt.WALL );
				HomeBuildingArt.fitWall( img, hb, 0 );
				return img;
			}
			if (hb.type == HomeBuilding.Type.CAMP || hb.type == HomeBuilding.Type.POTION_ROOM
					|| hb.type == HomeBuilding.Type.LIBRARY
					|| hb.type == HomeBuilding.Type.UNIVERSITY){
				img = new Image( HomeBuildingArt.texture( hb.type ) );
				if (hb.type == HomeBuilding.Type.CAMP){
					img.frame( HomeBuildingArt.frameFilm( hb.type ).get(
							HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				}
				img.x = x;
				img.y = y;
				if (img.width != w || img.height != h){
					img.scale.set( w / img.width, h / img.height );
				}
				return img;
			}
			if (hb.type == HomeBuilding.Type.TOWER){
				img = new Image( HomeBuildingArt.TOWER_BODY );
				img.frame( HomeBuildingArt.towerBodyFilm().get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				img.x = x;
				img.y = y + h - HomeBuildingArt.TOWER_BODY_H;
				return img;
			}
			if (hb.type == HomeBuilding.Type.CRYSTAL_TOWER || hb.type == HomeBuilding.Type.SPEAR_TOWER){
				img = new Image( HomeBuildingArt.texture( hb.type ) );
				img.texture.filter( Texture.LINEAR, Texture.LINEAR );
				img.frame( HomeBuildingArt.film( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				float scale = HomeBuildingArt.referenceTowerScale( hb.type );
				img.scale.set( scale );
				img.x = hb.centerWorldX() - img.width * scale / 2f;
				img.y = y + h - HomeBuildingArt.TOWER_DISPLAY_H;
				return img;
			}
			if (hb.type == HomeBuilding.Type.ARCHER_TOWER){
				img = new Image( HomeBuildingArt.texture( hb.type ) );
				img.texture.filter( Texture.LINEAR, Texture.LINEAR );
				img.frame( HomeBuildingArt.film( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				float scale = HomeBuildingArt.referenceTowerScale( hb.type );
				img.scale.set( scale );
				img.x = hb.centerWorldX()
						- HomeBuildingArt.ARCHER_TOWER_FRAME_W * scale * HomeBuildingArt.ARCHER_TOWER_BODY_CX;
				img.y = y + h - HomeBuildingArt.TOWER_DISPLAY_H;
				return img;
			}
			if (hb.type == HomeBuilding.Type.CANNON_TOWER){
				img = new Image( HomeBuildingArt.texture( hb.type ) );
				img.texture.filter( Texture.LINEAR, Texture.LINEAR );
				img.frame( HomeBuildingArt.film( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				float scale = HomeBuildingArt.referenceTowerScale( hb.type );
				img.scale.set( scale );
				img.x = hb.centerWorldX() - HomeBuildingArt.CANNON_FRAME_W * scale / 2f;
				img.y = y + h - HomeBuildingArt.TOWER_DISPLAY_H;
				return img;
			}
			if (hb.type == HomeBuilding.Type.BARRACKS){
				img = new Image( HomeBuildingArt.texture( hb.type ) );
				img.texture.filter( Texture.LINEAR, Texture.LINEAR );
				img.frame( HomeBuildingArt.frameFilm( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				float scale = HomeBuildingArt.BARRACKS_DISPLAY_H / HomeBuildingArt.BARRACKS_FRAME_H;
				img.scale.set( scale );
				img.x = hb.centerWorldX() - img.width * scale / 2f;
				img.y = y + h - HomeBuildingArt.BARRACKS_DISPLAY_H;
				return img;
			}
			if (HomeBuildingArt.texture( hb.type ) != null){
				img = new Image( HomeBuildingArt.texture( hb.type ) );
				img.frame( HomeBuildingArt.frameFilm( hb.type ).get(
						HomeBuildingArt.levelFrame( hb.type, hb.level ) ) );
				if (HomeBuildingArt.highResolution( hb.type )){
					HomeBuildingArt.fitFootprint( img, hb );
				} else if (hb.type == HomeBuilding.Type.MILL){
					img.texture.filter( Texture.NEAREST, Texture.NEAREST );
					img.x = hb.centerWorldX() - img.width / 2f;
					img.y = y + h - img.height;
				} else if (hb.type == HomeBuilding.Type.ALCHEMY){
					//与 HomeScene 一致：1×1 占格，32×32 贴图水平居中、底边贴格底向上溢出
					img.x = hb.centerWorldX() - img.width / 2f;
					img.y = y + h - img.height;
				} else {
					img.x = x;
					img.y = y;
				}
				return img;
			}
			ColorBlock block = new ColorBlock( (int)w, (int)h, 0xCC1A1208 );
			block.x = x;
			block.y = y;
			add( block );
			return null;
		}

		void refreshWall(){
			HomeBuilding hb = rb.data;
			int mask = rb.alive() && hb.operational()
					? HomeBuildingArt.wallConnections( hb.x, hb.y, RaidCombat.this::hasConnectedWall ) : 0;
			HomeBuildingArt.fitWall( art, hb, mask );
		}

		/** 投矛塔：建立独立投手层（4 帧投掷动画），与家园渲染口径一致。 */
		private void setupThrower( HomeBuilding hb ){
			thrower = new Image( HomeBuildingArt.SPEAR_UNIT );
			thrower.texture.filter( Texture.LINEAR, Texture.LINEAR );
			add( thrower );
			layoutThrower( hb );
		}

		private void layoutThrower( HomeBuilding hb ){
			if (thrower == null) return;
			int idx = Math.min( Math.max( 1, hb.level ), 3 ) - 1;
			int[][] at = {{100, 67}, {99, 56}, {98, 142}};
			float feetX = artX + at[idx][0] * artScale;
			float feetY = artY + at[idx][1] * artScale;
			//与家园场景一致：投手帧缩放 = 塔身缩放 × 2.56
			float usc = artScale * 2.56f;
			float anchorX = throwRight ? 27.5f : 85f - 27.5f;
			thrower.scale.set( usc );
			thrower.flipHorizontal = !throwRight;
			thrower.frame( HomeBuildingArt.spearUnitFilm().get(
					idx * HomeBuildingArt.SPEAR_UNIT_FRAMES ) );
			thrower.x = feetX - anchorX * usc;
			thrower.y = feetY - 52.5f * usc;
			float handOffset = (throwRight ? 41.35f - 27.5f : -(41.35f - 27.5f)) * usc;
			handX = feetX + handOffset;
			handY = feetY - (52.5f - 32.96f) * usc;
		}

		/** 投矛塔：开始一次 4 帧投掷动画。 */
		void startThrow( boolean right ){
			if (thrower == null) return;
			throwRight = right;
			throwing = true;
			throwT = 0f;
			layoutThrower( rb.data );
		}

		/** 弓箭塔：塔顶弓箭手（L1 一个，L2 起两个）。 */
		private void setupArchers( HomeBuilding hb ){
			HomeUnitArt ua = HomeUnitArt.ELF_ARCHER;
			archers = new Image[2];
			archerShotT = new float[2];
			for (int i = 0; i < 2; i++){
				Image a = new Image( ua.texture );
				a.frame( ua.film().get( ua.idle[0] ) );
				a.scale.set( ua.scale );
				add( a );
				archers[i] = a;
			}
			layoutArchers( hb );
		}

		private void layoutArchers( HomeBuilding hb ){
			if (archers == null) return;
			HomeUnitArt ua = HomeUnitArt.ELF_ARCHER;
			float feetY = artY + 22f * artScale;
			for (int i = 0; i < archers.length; i++){
				Image a = archers[i];
				a.visible = i < hb.archerCount();
				if (!a.visible) continue;
				a.y = feetY - ua.frameH * ua.scale;
				layoutArcherX( hb, i );
			}
		}

		private void layoutArcherX( HomeBuilding hb, int i ){
			if (archers == null || i < 0 || i >= archers.length) return;
			Image a = archers[i];
			HomeUnitArt ua = HomeUnitArt.ELF_ARCHER;
			int n = hb.archerCount();
			float centerX = hb.centerWorldX();
			float off = 9f;
			float sx = n <= 1 ? centerX : (i == 0 ? centerX - off : centerX + off);
			float anchor = a.flipHorizontal ? ua.frameW - ua.anchorX : ua.anchorX;
			a.x = sx - anchor * ua.scale;
			archerX[i] = sx;
			archerY[i] = artY + 22f * artScale - 10f;
		}

		float archerX( int i ){
			return i >= 0 && i < archerX.length ? archerX[i] : rb.centerX();
		}

		float archerY( int i ){
			return i >= 0 && i < archerY.length ? archerY[i] : rb.centerY();
		}

		void faceArcher( int i, float tx ){
			if (archers == null || i < 0 || i >= archers.length) return;
			boolean left = tx < archerX[i];
			boolean flip = HomeUnitArt.ELF_ARCHER.facesLeft != left;
			if (archers[i].flipHorizontal != flip){
				archers[i].flipHorizontal = flip;
				layoutArcherX( rb.data, i );
			}
		}

		void shootArcher( int i ){
			if (archers == null || i < 0 || i >= archers.length) return;
			archerShotT[i] = HomeUnitArt.ELF_ARCHER.attackDuration();
		}

		/** 塔顶部件动画：投手投掷 12fps，弓箭手待机/射击。 */
		void updateParts( float dt ){
			if (thrower != null && throwing){
				throwT += dt;
				int step = (int)(throwT * 12f);
				if (step >= HomeBuildingArt.SPEAR_UNIT_FRAMES){
					throwing = false;
					step = 0;
				}
				int idx = Math.min( Math.max( 1, rb.data.level ), 3 ) - 1;
				thrower.frame( HomeBuildingArt.spearUnitFilm().get(
						idx * HomeBuildingArt.SPEAR_UNIT_FRAMES + step ) );
			}
			if (archers == null) return;
			HomeUnitArt ua = HomeUnitArt.ELF_ARCHER;
			archerAnimT += dt;
			for (int i = 0; i < archers.length; i++){
				Image a = archers[i];
				if (!a.visible) continue;
				if (archerShotT[i] > 0f){
					archerShotT[i] = Math.max( 0f, archerShotT[i] - dt );
					float elapsed = ua.attackDuration() - archerShotT[i];
					int step = Math.min( ua.attack.length - 1, (int)(elapsed * ua.attackFps) );
					a.frame( ua.film().get( ua.attack[step] ) );
				} else {
					int step = ((int)(archerAnimT * ua.idleFps + i * 1.7f)) % ua.idle.length;
					a.frame( ua.film().get( ua.idle[step] ) );
				}
			}
		}

		/** 炮塔开火：播放 35 帧攻击动画（25fps）。 */
		void startCannonAttack(){
			if (rb.data.type != HomeBuilding.Type.CANNON_TOWER) return;
			cannonAttacking = true;
			cannonAnimT = 0f;
		}

		void updateCannon( float dt ){
			if (!cannonAttacking || art == null) return;
			cannonAnimT += dt;
			int offset = HomeBuildingArt.cannonTierIndex( rb.data.level )
					* HomeBuildingArt.CANNON_FRAMES_PER_LEVEL;
			int f = (int)(cannonAnimT * HomeBuildingArt.CANNON_ATTACK_FPS);
			if (f < HomeBuildingArt.CANNON_ATTACK_FRAMES){
				art.frame( HomeBuildingArt.film( rb.data.type ).get( offset + 1 + f ) );
			} else {
				cannonAttacking = false;
				art.frame( HomeBuildingArt.film( rb.data.type ).get( offset ) );
			}
		}

		/** 炮塔炮口世界坐标（与家园渲染口径一致）。 */
		float cannonMuzzleX(){
			if (art == null) return rb.centerX();
			float[] m = HomeBuildingArt.cannonMuzzle( rb.data.level );
			return art.x + m[0] * art.scale.x;
		}

		float cannonMuzzleY(){
			if (art == null) return rb.centerY();
			float[] m = HomeBuildingArt.cannonMuzzle( rb.data.level );
			return art.y + m[1] * art.scale.y;
		}

		void refresh( boolean flash ){
			if (flash && art != null){
				flashT = 0.09f;
				art.tint( 0xFFFFFF, 0.85f );
			}
			if (rb.maxHp <= 0 || rb.destroyed) return;
			boolean show = rb.hp < rb.maxHp;
			hpBg.visible = show;
			hpFg.visible = show;
			if (show){
				hpBg.x = Math.round( rb.centerX() - 12f );
				hpBg.y = Math.round( rb.data.worldY() - 8f );
				hpFg.x = hpBg.x + 1f;
				hpFg.y = hpBg.y + 1f;
				hpFg.scale.x = 22f * Math.max( 0f, rb.hp / (float)Math.max( 1, rb.maxHp ) );
			}
		}

		void showDestroyed(){
			shade.visible = true;
			hpBg.visible = false;
			hpFg.visible = false;
			if (art != null) art.alpha( 0.35f );
			if (thrower != null) thrower.visible = false;
			if (archers != null){
				for (Image a : archers) a.visible = false;
			}
		}

		void updateFlash( float dt ){
			if (flashT <= 0f) return;
			flashT -= dt;
			if (flashT <= 0f && art != null) art.resetColor();
		}
	}
}
