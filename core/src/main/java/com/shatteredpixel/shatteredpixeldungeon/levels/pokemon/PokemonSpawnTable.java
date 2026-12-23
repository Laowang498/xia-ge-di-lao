/*
 * 宝可梦模式·开放地图环带刷怪
 *
 * 负责：
 *  - 按离中心距离选择原版等效层号的怪物池；
 *  - 按环决定初始怪数量与宠物等级 roll；
 *  - 动态补刷仍然走同一张表。
 *
 * 注意：本类不直接改地图，只返回/添加 Mob；落点合法性由调用方检查。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.pokemon;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChampionEnemy;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.MobSpawner;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.tamed.PokemonLevel;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.PokemonOpenLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;
import java.util.HashSet;

public final class PokemonSpawnTable {

	/** 环 0~4 的初始怪数量；环 0 是安全区。总数 46。 */
	public static final int[] RING_COUNTS = { 0, 6, 10, 14, 16 };

	private PokemonSpawnTable(){}

	/** 初始刷怪。由 PokemonOpenLevel.createMobs() 调用。 */
	public static void spawnInitial( PokemonOpenLevel level ){
		if (level == null) return;

		// 一次性扫描全图：按环收集可站立、未被占用的候选格，避免每只怪反复随机重试。
		ArrayList<ArrayList<Integer>> ringCells = new ArrayList<>();
		for (int r = 0; r <= PokemonMapRoute.MAX_RING; r++){
			ringCells.add( new ArrayList<Integer>() );
		}
		HashSet<Integer> reserved = reservedCells( level );
		for (int cell = 0; cell < level.length(); cell++){
			if (reserved.contains( cell )) continue;
			//商店/特殊房/密室/事件房内部不刷初始怪
			if (level.room( cell ) != null) continue;
			if (!standable( level, cell )) continue;
			int ring = level.ringOfCell( cell );
			if (ring <= 0) continue;
			ringCells.get( ring ).add( cell );
		}

		// 初始怪最小间距：已刷怪的切比雪夫距离 2 格内（5×5）不再刷其他初始怪
		HashSet<Integer> tooClose = new HashSet<>();

		for (int ring = 1; ring <= PokemonMapRoute.MAX_RING; ring++){
			ArrayList<Integer> cells = ringCells.get( ring );
			Random.shuffle( cells );
			int cursor = 0;

			ArrayList<Class<? extends Mob>> rotation =
					MobSpawner.getMobRotation( level.ringDepth( ring ), level );
			ArrayList<Boolean> eliteFlags = new ArrayList<>( MobSpawner.lastEliteFlags );

			for (int i = 0; i < ringCount( ring ); i++){
				if (rotation == null || rotation.isEmpty()){
					rotation = MobSpawner.getMobRotation( level.ringDepth( ring ), level );
					eliteFlags = new ArrayList<>( MobSpawner.lastEliteFlags );
				}
				if (rotation == null || rotation.isEmpty()) break;

				boolean eliteSlot = !eliteFlags.isEmpty() && Boolean.TRUE.equals( eliteFlags.remove( 0 ) );
				Mob mob = create( rotation.remove( 0 ), eliteSlot, level, ring );
				if (mob == null) continue;

				int chosen = -1;
				while (cursor < cells.size()){
					int cell = cells.get( cursor++ );
					if (level.findMob( cell ) != null) continue;
					if (level.heaps.get( cell ) != null) continue;
					if (tooClose.contains( cell )) continue;
					if (Char.hasProp( mob, Char.Property.LARGE ) && !level.openSpace[cell]) continue;
					chosen = cell;
					break;
				}
				if (chosen < 0) break; // 本环候选耗尽：跳过剩余刷怪，不无限重试

				mob.pos = chosen;
				level.mobs.add( mob );
				markTooClose( tooClose, chosen, level.width(), level.height() );
			}
		}
	}

	/** 本层该环实际初始刷怪数：宝可梦模式前 5 层（阶段 1）数量 -30%。 */
	private static int ringCount( int ring ){
		int count = RING_COUNTS[ring];
		if (Dungeon.depth <= 5){
			count = Math.max( 0, Math.round( count * 0.7f ) );
		}
		return count;
	}

	/** 按环创建一只怪；返回 null 表示没有可用怪池。 */
	public static Mob createMobForRing( PokemonOpenLevel level, int ring ){
		if (level == null) return null;
		int r = Math.max( 1, Math.min( PokemonMapRoute.MAX_RING, ring ) );

		ArrayList<Class<? extends Mob>> rotation = MobSpawner.getMobRotation( level.ringDepth( r ), level );
		if (rotation == null || rotation.isEmpty()) return null;
		ArrayList<Boolean> eliteFlags = new ArrayList<>( MobSpawner.lastEliteFlags );

		boolean eliteSlot = !eliteFlags.isEmpty() && Boolean.TRUE.equals( eliteFlags.remove( 0 ) );
		return create( rotation.remove( 0 ), eliteSlot, level, r );
	}

	/** 按环 roll 宠物等级。 */
	public static int rollPokeLevel( int stage, int ring ){
		int[] range = PokemonMapRoute.levelRollRange( stage, ring );
		return com.watabou.utils.Random.IntRange( range[0], range[1] );
	}

	// ==================== 内部工具 ====================

	/** 实例化怪物并沿用 Level.createMob 的既有增强（拳法大师/绝命精英/冠军精英）。 */
	private static Mob create( Class<? extends Mob> cls, boolean eliteSlot,
			PokemonOpenLevel level, int ring ){
		if (cls == null) return null;
		Mob mob = Reflection.newInstance( MobSpawner.rollFistMaster( cls ) );

		// 绝命精英：与 getMobRotation 的逐位标记对齐，只加强被替换生成的那一只
		if (eliteSlot){
			mob.applyEliteBoost();
		}
		// 图鉴稀有怪统一吃史诗级加强（与 Level.createMob 口径一致）
		if (Dungeon.isChallenged( Challenges.ELITE_CHALLENGE )
				&& Bestiary.RARE.entities().contains( mob.getClass() )){
			mob.applyEliteBoost();
		}

		ChampionEnemy.rollForChampion( mob );

		// ensurePokeProfile 用 Dungeon.depth 定级；开放地图再按环覆盖等级与生命
		mob.ensurePokeProfile();
		PokemonLevel.rollForOpenMap( mob, level.stage(), ring );
		return mob;
	}

	/** 可站立：passable 且非 solid / pit / avoid，且未放置陷阱或植物。 */
	private static boolean standable( Level level, int cell ){
		return level.passable[cell]
				&& !level.solid[cell]
				&& !level.pit[cell]
				&& !level.avoid[cell]
				&& level.traps.get( cell ) == null
				&& level.plants.get( cell ) == null
				&& level.heaps.get( cell ) == null
				&& !level.isInUnopenedLockedRoom( cell );
	}

	/** 入口与四边楼梯及其 3×3 落脚区：不刷怪。 */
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

	/** 初始怪间距：把怪物周围切比雪夫距离 ≤2 的格子标记为过近，后续初始怪落点需避开。 */
	private static void markTooClose( HashSet<Integer> tooClose, int cell, int w, int h ){
		int x = cell % w;
		int y = cell / w;
		for (int dy = -2; dy <= 2; dy++){
			for (int dx = -2; dx <= 2; dx++){
				int nx = x + dx;
				int ny = y + dy;
				if (nx >= 0 && nx < w && ny >= 0 && ny < h){
					tooClose.add( nx + ny * w );
				}
			}
		}
	}
}
