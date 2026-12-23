/*
 * 宝可梦模式·开放地图关卡
 *
 * 64×64 开放地形；中心出生，四边中点楼梯通往该阶段原版 BOSS 层。
 * 地形由 PokemonTerrainGenerator 生成，房间由 PokemonRoomPlacer 放置，
 * 刷怪由 PokemonSpawnTable 按环取池，掉落由 PokemonLootAdapter 填充。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Rat;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonLootAdapter;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonMapRoute;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonRoomPlacer;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonSpawnTable;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonTerrainGenerator;
import com.shatteredpixel.shatteredpixeldungeon.levels.pokemon.PokemonTheme;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CagedGululuRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.BArray;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class PokemonOpenLevel extends RegularLevel {

	/** 动态补刷上限：初始 46 只，补刷到 50 为止。 */
	private static final int MOB_LIMIT = 50;
	/** 动态补刷离玩家最小距离。 */
	private static final int RESPAWN_MIN_DIST = 12;

	private final int stage;
	private final PokemonTheme theme;
	private int entranceCell = -1;
	private int pendingContentDepth = -1;

	public PokemonOpenLevel( int stage ){
		this.stage = Math.max( 1, Math.min( PokemonMapRoute.STAGES, stage ) );
		this.theme = PokemonTheme.forStage( this.stage );
	}

	/** 读档专用：Bundle 通过无参构造反射重建关卡，阶段按当前深度还原。 */
	public PokemonOpenLevel(){
		this( PokemonMapRoute.stageOf( Dungeon.depth ) );
	}

	public int stage(){
		return stage;
	}

	public PokemonTheme theme(){
		return theme;
	}

	public int entranceCell(){
		return entranceCell;
	}

	public int pendingContentDepth(){
		return pendingContentDepth;
	}

	public void setPendingContentDepth( int depth ){
		pendingContentDepth = depth;
	}

	public int ringOfCell( int cell ){
		return PokemonMapRoute.ringOf( cell, width(), height() );
	}

	public int ringDepth( int ring ){
		return PokemonMapRoute.contentDepthOfRing( stage, ring );
	}

	/** PokemonRoomPlacer 用的可变房间列表（避免跨包访问 protected 字段）。 */
	public ArrayList<Room> roomList(){
		return rooms;
	}

	public void addRoom( Room room ){
		if (room != null && rooms != null){
			rooms.add( room );
		}
	}

	public void setRoomEntrance( Room room ){
		roomEntrance = room;
	}

	public void setRoomExit( Room room ){
		roomExit = room;
	}

	@Override
	protected boolean build(){
		PokemonTerrainGenerator.Result result =
				PokemonTerrainGenerator.generate( this, stage, theme );
		entranceCell = result.entrance;

		//RegularLevel 的掉落/土堆/拟态怪等逻辑会遍历 rooms；
		//开放地图由 PokemonRoomPlacer 填充房间口袋。
		rooms = new ArrayList<>();

		transitions = new ArrayList<>();

		// 中心出生点：只作出生/读档定位，不提供可用的上行楼梯
		transitions.add( new LevelTransition( this, entranceCell,
				LevelTransition.Type.REGULAR_ENTRANCE, Dungeon.depth, Dungeon.branch,
				LevelTransition.Type.REGULAR_ENTRANCE ) );

		// 四边中点楼梯：全部指向该阶段原版 BOSS 层
		for (int cell : result.exits){
			transitions.add( new LevelTransition( this, cell,
					LevelTransition.Type.REGULAR_EXIT,
					PokemonMapRoute.bossDepth( stage ), Dungeon.branch,
					LevelTransition.Type.REGULAR_ENTRANCE ) );
		}

		// 商店/特殊房/密室/事件房：贴主走廊开凿，绝不覆盖中心/走廊/楼梯
		PokemonRoomPlacer.placeRooms( this, entranceCell, result.exits );

		// 迷雾：只揭开中心附近，其余靠探索
		java.util.Arrays.fill( visited, false );
		java.util.Arrays.fill( mapped, false );

		return true;
	}

	/**
	 * 中心出生点不作为上行楼梯；四边楼梯正常下楼。
	 */
	@Override
	public boolean activateTransition( Hero hero, LevelTransition transition ){
		if (transition != null
				&& transition.type == LevelTransition.Type.REGULAR_ENTRANCE
				&& transition.centerCell == entranceCell){
			return false;
		}
		return super.activateTransition( hero, transition );
	}

	@Override
	public int mobLimit(){
		//宝可梦模式前 5 层（阶段 1）怪物数量 -30%：补刷上限 50 → 35
		if (Dungeon.depth <= 5){
			return Math.max( 1, Math.round( MOB_LIMIT * 0.7f ) );
		}
		return MOB_LIMIT;
	}

	/**
	 * 按环取怪池；返回 null 时回退原版 createMob，绝不返回 null。
	 */
	@Override
	public Mob createMob(){
		int ring = 3 + Random.Int( 2 );
		Mob mob = PokemonSpawnTable.createMobForRing( this, ring );
		if (mob == null){
			mob = super.createMob();
		}
		if (mob == null){
			//极端兜底：怪池为空时也不能让 Level.spawnMob 解引用 null
			mob = new Rat();
		}
		return mob;
	}

	@Override
	protected void createMobs(){
		PokemonSpawnTable.spawnInitial( this );

		//咕璐璐囚禁房：守卫必须在 buildFlagMaps 之后、地图可通行信息就绪时补刷
		for (Room room : roomList()){
			if (room instanceof CagedGululuRoom){
				((CagedGululuRoom) room).spawnGuards( this );
			}
		}
	}

	@Override
	protected void createItems(){
		PokemonLootAdapter.populateItems( this );

		//特殊房/事件房通过 addItemToSpawn 投放的物品（钥匙、药水、事件奖励等）
		//必须在开放地图上补一次落地；随机落点会避开房间内部，避免钥匙被关回锁房。
		for (com.shatteredpixel.shatteredpixeldungeon.items.Item item : itemsToSpawn){
			int cell = PokemonLootAdapter.randomDropCell( this );
			if (cell < 0) cell = entranceCell;
			if (cell >= 0){
				drop( item, cell ).type = com.shatteredpixel.shatteredpixeldungeon.items.Heap.Type.HEAP;
			}
		}
		itemsToSpawn.clear();
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		//原版 Level 不序列化 RegularLevel.rooms；读档后必须给一个空列表，
		//否则 spawnMob/事件房查询 room(cell) 会 NPE。锁房信息由 Level.lockedRooms 单独恢复。
		if (rooms == null) rooms = new ArrayList<>();
		//transitions 里恢复中心出生点，保证 transform 判定与 spawnInitial 的保留区一致
		LevelTransition entranceTransition =
				getTransition( LevelTransition.Type.REGULAR_ENTRANCE );
		entranceCell = entranceTransition != null ? entranceTransition.cell() : -1;
	}

	/**
	 * 动态补刷：先选格，再按该格环号取怪池；环 3~4 优先（外环补刷），也不排斥环 1~2。
	 */
	@Override
	public boolean spawnMob( int disLimit ){
		if (Dungeon.hero == null || !Dungeon.hero.isAlive()){
			return false;
		}
		if (mobCount() >= mobLimit()){
			return false;
		}

		PathFinder.buildDistanceMap( Dungeon.hero.pos, BArray.or( passable, avoid, null ) );

		int minDist = Math.max( disLimit, RESPAWN_MIN_DIST );
		ArrayList<Integer> outer = new ArrayList<>();
		ArrayList<Integer> inner = new ArrayList<>();

		for (int cell = 0; cell < length(); cell++){
			if (PathFinder.distance[cell] == Integer.MAX_VALUE) continue;
			if (PathFinder.distance[cell] < minDist) continue;
			if (!spawnCandidate( cell )) continue;

			int ring = ringOfCell( cell );
			if (ring < 1) continue;
			if (ring >= 3) outer.add( cell );
			else inner.add( cell );
		}

		ArrayList<Integer> cells = outer.isEmpty() ? inner : outer;
		if (cells.isEmpty()) return false;

		Random.shuffle( cells );
		for (int i = 0; i < cells.size() && i < 12; i++){
			int cell = cells.get( i );
			int ring = ringOfCell( cell );

			Mob mob = PokemonSpawnTable.createMobForRing( this, ring );
			if (mob == null){
				mob = super.createMob();
			}
			if (mob == null) return false;

			//LARGE 怪需要能容下它的开阔空间
			if (Char.hasProp( mob, Char.Property.LARGE ) && !openSpace[cell]) continue;

			mob.pos = cell;
			if (mob.state != mob.PASSIVE){
				mob.state = mob.WANDERING;
			}
			GameScene.add( mob );
			if (!mob.buffs( ChampionEnemy.class ).isEmpty()){
				GLog.w( Messages.get( ChampionEnemy.class, "warn" ) );
			}
			return true;
		}

		return false;
	}

	/** 补刷落点合法性：可通行、无占位、非楼梯/锁房。 */
	private boolean spawnCandidate( int cell ){
		if (!passable[cell] || solid[cell] || pit[cell] || avoid[cell]) return false;
		if (findMob( cell ) != null) return false;
		if (heaps.get( cell ) != null) return false;
		if (traps.get( cell ) != null || plants.get( cell ) != null) return false;
		if (cell == entrance() || cell == exit()) return false;
		if (isTransitionCell( cell )) return false;
		//商店/特殊房/密室/楼梯伪房间内部不补刷
		if (room( cell ) != null) return false;
		return !isInUnopenedLockedRoom( cell );
	}

	/** 避开所有 LevelTransition 的中心格（中心出生点与四边楼梯）。 */
	private boolean isTransitionCell( int cell ){
		if (transitions == null) return false;
		for (LevelTransition transition : transitions){
			if (transition != null && transition.cell() == cell) return true;
		}
		return false;
	}

	@Override
	protected int standardRooms( boolean forceMax ){
		return 0;
	}

	@Override
	protected int specialRooms( boolean forceMax ){
		return 0;
	}

	@Override
	protected Painter painter(){
		return null;
	}

	@Override
	public String tilesTex(){
		return theme.tilesTex();
	}

	@Override
	public String waterTex(){
		return theme.waterTex();
	}

	@Override
	public void playLevelMusic(){
		theme.playMusic();
	}
}
