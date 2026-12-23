/*
 * 宝可梦模式·开放地图掉落适配器
 *
 * Phase 2 T7：宝箱/骷髅堆、精灵球、阶段装备、陷阱、植物。
 * 只在开放地形（环 1~4）落点：避开中心广场、四边楼梯 3×3、特殊房、未开门锁房与已有堆/怪/陷阱/植物。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.PokemonMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.Pokeball;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.GoldenKey;
import com.shatteredpixel.shatteredpixeldungeon.items.pokemon.PokemonLoot;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PokemonOpenLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.GrippingTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.PoisonDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.WornDartTrap;
import com.shatteredpixel.shatteredpixeldungeon.plants.BlandfruitBush;
import com.shatteredpixel.shatteredpixeldungeon.plants.Earthroot;
import com.shatteredpixel.shatteredpixeldungeon.plants.Mageroyal;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.plants.Stormvine;
import com.shatteredpixel.shatteredpixeldungeon.plants.Sungrass;
import com.shatteredpixel.shatteredpixeldungeon.plants.Swiftthistle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

public final class PokemonLootAdapter {

	private PokemonLootAdapter(){}

	/** 生成开放地图的地面掉落/宝箱/精灵球/阶段装备/陷阱/植物。 */
	public static void populateItems( PokemonOpenLevel level ){
		if (level == null || !PokemonMode.active) return;

		ArrayList<ArrayList<Integer>> rings = collectByRing( level );
		HashSet<Integer> occupied = new HashSet<>();
		ArrayList<Heap> chests = new ArrayList<>();

		// 5~7 个宝箱/骷髅堆，每环 1~2 个；某环没有合法格时回退到其它环。
		int total = Random.IntRange( 5, 7 );
		int[] perRing = new int[PokemonMapRoute.MAX_RING + 1];
		for (int r = 1; r <= PokemonMapRoute.MAX_RING; r++) perRing[r] = 1;
		int[] order = shuffledRings( 1, PokemonMapRoute.MAX_RING );
		for (int i = 0; i < total - PokemonMapRoute.MAX_RING; i++){
			perRing[order[i % order.length]]++;
		}

		for (int ring = 1; ring <= PokemonMapRoute.MAX_RING; ring++){
			for (int i = 0; i < perRing[ring]; i++){
				int cell = takeCell( rings, ring, occupied );
				if (cell < 0) cell = takeAnyCell( rings, occupied, 1, PokemonMapRoute.MAX_RING );
				if (cell < 0) break;

				Heap heap = placeChest( level, cell );
				if (heap == null) continue;
				chests.add( heap );
				occupied.add( cell );
			}
		}

		// 阶段装备：沿用 PokemonLoot 的账本（每阶段最多 2 件）；开放地图每次最多取 1 件。
		Item stageItem = PokemonLoot.stageEquipment();
		if (stageItem != null){
			if (!chests.isEmpty()){
				chests.get( Random.Int( chests.size() ) ).items.add( stageItem );
			} else {
				int cell = takeAnyCell( rings, occupied, 1, PokemonMapRoute.MAX_RING );
				if (cell >= 0){
					Heap heap = level.drop( stageItem, cell );
					if (level.heaps.get( cell ) == heap){
						heap.type = Heap.Type.HEAP;
						occupied.add( cell );
					}
				}
			}
		}

		// 额外精灵球：整层最多 1 个、40% 概率进随机宝箱；地面保底球由 ensureFloorBalls 负责。
		if (!chests.isEmpty() && Random.Float() < 0.40f){
			chests.get( Random.Int( chests.size() ) ).items.add( new Pokeball() );
		}

		// 少量特殊容器：最多 1 个上锁金箱（补同层金钥匙）、最多 1 个骷髅堆。
		if (!chests.isEmpty() && Random.Float() < 0.15f){
			Heap locked = chests.get( Random.Int( chests.size() ) );
			if (tryDropGoldenKey( level, rings, occupied )){
				locked.type = Heap.Type.LOCKED_CHEST;
			}
		}
		if (!chests.isEmpty() && Random.Float() < 0.20f){
			Heap skeleton = chests.get( Random.Int( chests.size() ) );
			if (skeleton.type == Heap.Type.CHEST){
				skeleton.type = Heap.Type.SKELETON;
				skeleton.setHauntedIfCursed();
			}
		}

		// 陷阱：环 1~3，2~4 个轻陷阱。
		int traps = Random.IntRange( 2, 4 );
		for (int i = 0; i < traps; i++){
			int cell = takeAnyCell( rings, occupied, 1, 3 );
			if (cell < 0) break;
			if (!floorTerrain( level, cell )) continue;
			level.setTrap( randomTrap(), cell );
			occupied.add( cell );
		}

		// 植物：环 1~4，1~3 个现有植物。
		int plants = Random.IntRange( 1, 3 );
		for (int i = 0; i < plants; i++){
			int cell = takeAnyCell( rings, occupied, 1, PokemonMapRoute.MAX_RING );
			if (cell < 0) break;
			if (!floorTerrain( level, cell )) continue;
			level.plant( randomSeed(), cell );
			occupied.add( cell );
		}
	}

	/** 在开放地形上选一个合法掉落格；-1 = 无可用格。 */
	public static int randomDropCell( PokemonOpenLevel level ){
		if (level == null || !PokemonMode.active) return -1;

		ArrayList<ArrayList<Integer>> rings = collectByRing( level );
		ArrayList<Integer> pool = new ArrayList<>();
		for (int ring = 1; ring <= PokemonMapRoute.MAX_RING; ring++){
			pool.addAll( rings.get( ring ) );
		}
		if (pool.isEmpty()) return -1;
		return pool.get( Random.Int( pool.size() ) );
	}

	// ==================== 落点收集 ====================

	private static ArrayList<ArrayList<Integer>> collectByRing( PokemonOpenLevel level ){
		ArrayList<ArrayList<Integer>> rings = new ArrayList<>();
		for (int ring = 0; ring <= PokemonMapRoute.MAX_RING; ring++){
			rings.add( new ArrayList<Integer>() );
		}

		HashSet<Integer> reserved = reservedCells( level );
		for (int cell = 0; cell < level.length(); cell++){
			if (reserved.contains( cell )) continue;
			if (!baseValid( level, cell )) continue;
			int ring = level.ringOfCell( cell );
			if (ring < 0 || ring > PokemonMapRoute.MAX_RING) continue;
			rings.get( ring ).add( cell );
		}
		return rings;
	}

	private static boolean baseValid( PokemonOpenLevel level, int cell ){
		if (cell < 0 || cell >= level.length()) return false;
		if (!level.passable[cell] || level.solid[cell] || level.pit[cell] || level.avoid[cell]) return false;
		if (level.heaps.get( cell ) != null || level.traps.get( cell ) != null || level.plants.get( cell ) != null) return false;
		if (level.findMob( cell ) != null) return false;
		if (Dungeon.hero != null && Dungeon.hero.pos == cell) return false;
		if (Actor.findChar( cell ) != null) return false;
		if (level.isInUnopenedLockedRoom( cell )) return false;
		if (level instanceof RegularLevel && ((RegularLevel)level).room( cell ) != null) return false;
		return true;
	}

	/** 入口与四边楼梯及其 3×3 落脚区：不放任何掉落/陷阱/植物。 */
	private static HashSet<Integer> reservedCells( PokemonOpenLevel level ){
		HashSet<Integer> reserved = new HashSet<>();
		reserveAround( reserved, level, level.entranceCell() );
		if (level.transitions != null){
			for (LevelTransition transition : level.transitions){
				if (transition == null) continue;
				if (transition.type == LevelTransition.Type.REGULAR_ENTRANCE
						|| transition.type == LevelTransition.Type.REGULAR_EXIT){
					reserveAround( reserved, level, transition.cell() );
				}
			}
		}
		return reserved;
	}

	private static void reserveAround( HashSet<Integer> reserved, Level level, int cell ){
		if (cell < 0) return;
		int w = level.width();
		int h = level.height();
		int x = cell % w;
		int y = cell / w;
		for (int dy = -1; dy <= 1; dy++){
			for (int dx = -1; dx <= 1; dx++){
				int nx = x + dx;
				int ny = y + dy;
				if (nx >= 0 && nx < w && ny >= 0 && ny < h){
					reserved.add( nx + ny * w );
				}
			}
		}
	}

	// ==================== 落点选取 ====================

	private static int takeCell( ArrayList<ArrayList<Integer>> rings, int ring, HashSet<Integer> occupied ){
		if (ring < 0 || ring >= rings.size()) return -1;
		ArrayList<Integer> list = rings.get( ring );
		while (!list.isEmpty()){
			int cell = list.remove( Random.Int( list.size() ) );
			if (occupied.contains( cell )) continue;
			return cell;
		}
		return -1;
	}

	private static int takeAnyCell( ArrayList<ArrayList<Integer>> rings, HashSet<Integer> occupied,
			int minRing, int maxRing ){
		int[] order = shuffledRings( minRing, maxRing );
		for (int ring : order){
			int cell = takeCell( rings, ring, occupied );
			if (cell >= 0) return cell;
		}
		return -1;
	}

	private static int[] shuffledRings( int minRing, int maxRing ){
		int from = Math.max( 1, Math.min( minRing, maxRing ) );
		int to = Math.min( PokemonMapRoute.MAX_RING, Math.max( minRing, maxRing ) );
		int[] order = new int[Math.max( 0, to - from + 1 )];
		for (int i = 0; i < order.length; i++) order[i] = from + i;
		for (int i = order.length - 1; i > 0; i--){
			int j = Random.Int( i + 1 );
			int tmp = order[i];
			order[i] = order[j];
			order[j] = tmp;
		}
		return order;
	}

	// ==================== 容器 / 特殊内容 ====================

	private static Heap placeChest( PokemonOpenLevel level, int cell ){
		Item first = Generator.random();
		if (first == null) return null;

		Heap heap = level.drop( first, cell );
		if (level.heaps.get( cell ) != heap) return null;

		int count = Random.IntRange( 1, 2 );
		for (int i = 1; i < count; i++){
			Item extra = Generator.random();
			if (extra != null) level.drop( extra, cell );
		}

		heap.type = Heap.Type.CHEST;
		return heap;
	}

	private static boolean tryDropGoldenKey( PokemonOpenLevel level, ArrayList<ArrayList<Integer>> rings,
			HashSet<Integer> occupied ){
		int cell = takeAnyCell( rings, occupied, 1, PokemonMapRoute.MAX_RING );
		if (cell < 0) return false;

		Heap heap = level.drop( new GoldenKey( Dungeon.depth ), cell );
		if (level.heaps.get( cell ) != heap) return false;

		heap.type = Heap.Type.HEAP;
		occupied.add( cell );
		return true;
	}

	// ==================== 陷阱 / 植物 ====================

	private static Trap randomTrap(){
		switch (Random.Int( 3 )){
			case 0: return new WornDartTrap();
			case 1: return new PoisonDartTrap();
			default: return new GrippingTrap();
		}
	}

	private static Plant.Seed randomSeed(){
		switch (Random.Int( 6 )){
			case 0: return new Sungrass.Seed();
			case 1: return new BlandfruitBush.Seed();
			case 2: return new Earthroot.Seed();
			case 3: return new Mageroyal.Seed();
			case 4: return new Swiftthistle.Seed();
			default: return new Stormvine.Seed();
		}
	}

	/** 只允许普通可站立地面；水面/深渊/高草以外由 passable/avoid 已过滤。 */
	private static boolean floorTerrain( Level level, int cell ){
		int terrain = level.map[cell];
		return terrain == Terrain.EMPTY || terrain == Terrain.GRASS
				|| terrain == Terrain.HIGH_GRASS || terrain == Terrain.FURROWED_GRASS
				|| terrain == Terrain.EMPTY_DECO || terrain == Terrain.EMPTY_SP
				|| terrain == Terrain.EMBERS;
	}
}
