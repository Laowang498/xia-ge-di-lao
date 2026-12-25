/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ChaosElementalVault;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DebugMobCodeBook;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.EventMuscleGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SniperGuard;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpectralNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpellcallerNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.VaultGuardRobot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.UndeadQueen;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.VillagerRefugee;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Wandmaker;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.quest.CeremonialCandle;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest.RitualSiteRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.VillagerRefugeRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * 破败城市（RuinedCity）——监狱章节（6~9层）的主题变体。
 *
 * 当 {@link Dungeon#ruinedCityPrison()} 判定命中时，监狱整章以本类生成：
 *  - 仅改变地图元素（地形/墙壁/水贴图）与背景音乐，其余全部沿用 {@link PrisonLevel}；
 *  - 怪物、房间布局（PrisonPainter）、陷阱池、特殊事件房、粒子氛围、任务逻辑零改动，
 *    因此同种子下与 PrisonLevel 的生成结果完全一致，仅外观与音乐不同。
 */
public class RuinedCityLevel extends PrisonLevel {

	public static final String[] RUINED_CITY_TRACK_LIST
			= new String[]{Assets.Music.RUINED_CITY_1, Assets.Music.RUINED_CITY_2, Assets.Music.RUINED_CITY_3};
	public static final float[] RUINED_CITY_TRACK_CHANCES = new float[]{1f, 1f, 1f};

	/**
	 * 破败城市专属事件房：落难村民护送任务（仿悲伤幽灵频率，每层递增概率直到出现一次）。
	 * 仅破败城市楼层注入（本类是 PrisonLevel 的主题变体，普通监狱不受影响）。
	 */
	@Override
	protected ArrayList<Room> initRooms() {
		ArrayList<Room> rooms = super.initRooms();
		if (VillagerRefugee.Quest.shouldSpawnForFloor()){
			rooms.add( new VillagerRefugeRoom() );
		}
		return rooms;
	}

	@Override
	public void playLevelMusic() {
		//2026-11-16 无尽模式：旧循环的护符不应让新循环全程播放紧张音乐
		if (Wandmaker.Quest.active() || (Statistics.amuletObtained && !Dungeon.endless)){
			Music.INSTANCE.play(Assets.Music.PRISON_TENSE, true);
		} else {
			Music.INSTANCE.playTracks(RUINED_CITY_TRACK_LIST, RUINED_CITY_TRACK_CHANCES, false);
		}
		wandmakerQuestWasActive = Wandmaker.Quest.active();
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_RUINED_CITY;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_RUINED_CITY;
	}

	@Override
	public String tileName( int tile ) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(RuinedCityLevel.class, "water_name");
			case Terrain.HIGH_GRASS:
				return Messages.get(RuinedCityLevel.class, "high_grass_name");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(RuinedCityLevel.class, "region_deco_name");
			default:
				return super.tileName( tile );
		}
	}

	@Override
	public String tileDesc(int tile) {
		switch (tile) {
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
				return Messages.get(RuinedCityLevel.class, "entrance_desc");
			case Terrain.EXIT:
				return Messages.get(RuinedCityLevel.class, "exit_desc");
			case Terrain.WALL_DECO:
			case Terrain.EMPTY_DECO:
				return Messages.get(RuinedCityLevel.class, "deco_desc");
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
				return Messages.get(RuinedCityLevel.class, "statue_desc");
			case Terrain.BOOKSHELF:
				return Messages.get(RuinedCityLevel.class, "bookshelf_desc");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(RuinedCityLevel.class, "region_deco_desc");
			default:
				return super.tileDesc( tile );
		}
	}

	/**
	 * 破败城市每层均为广袤规格：标准房×1.5、特殊房+1、初始怪×1.33。
	 * （feeling 恒不为 LARGE，靠此覆写实现"每层都比其他地图大"）
	 */
	@Override
	protected boolean largeLevel() {
		return true;
	}

	/**
	 * 入侵事件（INVASION）：初始怪物数量 +2。
	 */
	@Override
	public int mobLimit() {
		int mobs = super.mobLimit();
		if (feeling == Feeling.INVASION) mobs += 2;
		return mobs;
	}

	/**
	 * 入侵事件（INVASION）：下楼房间（roomExit）内必定生成一只随机精英怪。
	 * 位置在房间内随机选取（排除楼梯格、已有单位/陷阱/植物/堆落的格子）。
	 */
	@Override
	protected void createMobs() {
		super.createMobs();
		if (feeling != Feeling.INVASION || roomExit == null) return;

		Mob elite = randomInvasionElite();
		if (elite == null) return;

		boolean large = Char.hasProp( elite, Char.Property.LARGE );
		ArrayList<Point> candidates = new ArrayList<>();
		for (int y = roomExit.top + 1; y < roomExit.bottom; y++) {
			for (int x = roomExit.left + 1; x < roomExit.right; x++) {
				int cell = x + y * width();
				if (cell == exit()) continue;
				if (!passable[cell] || solid[cell]) continue;
				if (large && !openSpace[cell]) continue;
				if (findMob(cell) != null) continue;
				if (traps.get(cell) != null || plants.get(cell) != null) continue;
				if (heaps.get(cell) != null) continue;
				candidates.add( new Point( x, y ) );
			}
		}
		if (candidates.isEmpty()) return;

		Point p = Random.element( candidates );
		elite.pos = pointToCell( p );
		elite.state = elite.WANDERING;
		mobs.add( elite );
	}

	//精英编码表内 1~16 为本阶段精英段（表由 tools/gen_mob_codes.py 自动生成，禁止手改）
	private static final int INVASION_ELITE_CODE_MAX = 16;

	/**
	 * 破败城市禁刷单位（按类判定），供刷怪池过滤（MobSpawner）与入侵精英池（本类）共用：
	 *  - 死灵法师家族（死灵法师 / 稀有变体幽魂法师）与狙击守卫只在正常监狱楼层生成，破败城市不出现；
	 *  - 库房/事件房专属单位（守卫机器人 / 库房混沌元素 / 事件强化监狱守卫）必须在自己房间内生成，
	 *    脱离房间即废刷或逻辑失效（守卫靠 setVaultBounds 限位、事件守卫靠 setGuardRoom 堵门）。
	 */
	public static boolean bannedFromRuinedCity( Class<? extends Mob> cl ){
		return cl == Necromancer.class
				|| cl == SpectralNecromancer.class
				|| cl == SpellcallerNecromancer.class
				|| cl == SniperGuard.class
				|| cl == VaultGuardRobot.class
				|| cl == UndeadQueen.class
				|| cl == ChaosElementalVault.class
				|| cl == EventMuscleGuard.class;
	}

	/** 破败城市禁刷单位（按实例判定）。 */
	public static boolean bannedFromRuinedCity( Mob mob ){
		return mob != null && bannedFromRuinedCity( mob.getClass() );
	}

	/** 入侵事件精英：在 1~16 内随机并剔除破败城市禁刷单位；最多重摇 30 次，仍无则本层不追加。 */
	private static Mob randomInvasionElite(){
		for (int tries = 0; tries < 30; tries++){
			Mob mob = DebugMobCodeBook.create( Random.IntRange( 1, INVASION_ELITE_CODE_MAX ) );
			if (mob == null) continue;
			if (bannedFromRuinedCity( mob )) continue;
			return mob;
		}
		return null;
	}

	//******************************** 围攻事件通道（第9层） ********************************

	/** 围攻事件通道：往地图外延伸的格数 */
	private static final int SIEGE_PASSAGE_EXTENSION = 12;

	/** 围攻通道概率判定的独立种子偏移（不干扰关卡生成主随机流） */
	private static final long SIEGE_PASSAGE_SEED_OFFSET = 510061L;

	@Override
	protected boolean build() {
		if (!super.build()) {
			return false;
		}
		//破败城市第9层：最左侧额外扩建一条小路（通往围攻事件的通道）
		//首次（未完成过围攻事件）必定出现；完成过则改为 25% 概率
		if (Dungeon.depth == 9 && siegePassageAvailable()) {
			extendSiegePassage();
		}
		return true;
	}

	/**
	 * 围攻通道是否出现：
	 * 从未完成过围攻事件时必定出现；完成过则改为 25% 概率。
	 * 判定使用独立种子流（不消耗关卡生成的主随机流），保证同一存档、同一种子下结果恒定。
	 */
	private static boolean siegePassageAvailable(){
		if (!MetaProgress.siegeCompleted()){
			return true;
		}
		return siegePassageAvailableBySeed();
	}

	/**
	 * 仅按种子判定围攻通道是否命中（25%）。
	 * <p>
	 * 固定用 depth=9 / branch=0 的种子（{@link Dungeon#seedForDepth}），与当前所处楼层无关：
	 * {@link #build()} 只会在第 9 层调用本类，此时与 {@code seedCurDepth()} 等价；而成就图鉴的
	 * 「本局是否可能出现围攻事件」判定可能在任意楼层发起，必须与第 9 层的判定一致 ⇒ 不能用 {@code seedCurDepth()}。
	 */
	private static boolean siegePassageAvailableBySeed(){
		Random.pushGenerator( Dungeon.seedForDepth( 9, 0 ) + SIEGE_PASSAGE_SEED_OFFSET );
		boolean result = Random.Int(4) == 0;
		Random.popGenerator();
		return result;
	}

	/**
	 * 本局（当前存档）是否**可能**出现围攻事件入口（纯判定、无副作用）。
	 * <p>
	 * 口径与 {@link #build()} 同源：第 9 层必须是破败城市主题（{@link Dungeon#ruinedCityPrison()}），
	 * 且通道判定命中（未完成过围攻时必出；完成过则 25% 种子判定）。
	 * 供成就图鉴「本局已无法解锁」打叉判定复用，避免复制常量与随机流。
	 */
	public static boolean siegeEventPossibleThisRun(){
		return Dungeon.ruinedCityPrison() && siegePassageAvailable();
	}

	/**
	 * 该格是不是「围攻事件」支线通道（扩建出来的左侧条带：列号 ≤ SIEGE_PASSAGE_EXTENSION）。
	 *
	 * 用途（玩家口径 2026-10-08：**AI 不进围攻事件**）：HeroAI 把它当「不该去的格」，
	 * 探索 / 捡取这些目标筛子一律跳过 —— 通道是死路一条，走进去只是白耗十几回合。
	 *
	 * ⚠️同时要求「本层真的还有那条 BRANCH_EXIT」：通道是一次性的，
	 * 被 activateTransition → sealSiegePassage 封掉之后 transitions 里就没有它了
	 * （那时整条条带都是墙，本来也走不进去）；留着这个条件是保证「封路后」行为零变化。
	 */
	public static boolean isSiegePassageCell( Level lvl, int cell ) {
		if ( !(lvl instanceof RuinedCityLevel) ) return false;
		if ( cell < 0 || cell >= lvl.length() ) return false;
		if ( cell % lvl.width() > SIEGE_PASSAGE_EXTENSION ) return false;
		for ( LevelTransition t : lvl.transitions ) {
			if ( t.type == LevelTransition.Type.BRANCH_EXIT
					&& t.destBranch == SiegeEventLevel.BRANCH ) return true;
		}
		return false;
	}

	/**
	 * 围攻事件入口触发：通道一次性封闭。
	 * 在切换层（descend）前同步执行；9 层随后的 saveAll 会保存封闭后的地图与 transition。
	 */
	@Override
	public boolean activateTransition( Hero hero, LevelTransition transition ) {
		boolean result = super.activateTransition( hero, transition );
		if (result && transition.destBranch == SiegeEventLevel.BRANCH
				&& transition.destDepth == Dungeon.depth) {
			sealSiegePassage( transition );
		}
		return result;
	}

	/**
	 * 第9层地图扩建：宽度 +12，原地图内容整体右移，左侧挖 1 格宽走廊，
	 * 尽头放入口（BRANCH_EXIT → 围攻事件分支层）。
	 * 调用时机：build() 成功后、buildFlagMaps() 之前（实体尚未创建，只需平移坐标类数据）。
	 */
	private void extendSiegePassage() {

		final int oldW = width();
		final int oldH = height();
		final int shift = SIEGE_PASSAGE_EXTENSION;
		int[] oldMap = map;

		//1) 扩建（setSize 重建全部数组，map 重新填墙），旧内容整体右移
		setSize( oldW + shift, oldH );
		for (int y = 0; y < oldH; y++) {
			for (int x = 0; x < oldW; x++) {
				map[(x + shift) + y * width()] = oldMap[x + y * oldW];
			}
		}

		//2) 平移坐标类数据
		//【2026-11-01 修复】入口/出口早已改由 transitions 记录，旧的 Level.entrance/exit 字段恒为 0；
		//这里再「平移」等于把 0 变成 12，后面的连通性 BFS 拿它当目标永远找不到 →
		//所有候选行 + 兜底全部判失败，围攻通道一局都刷不出来。改用 entrance()/exit() 读 transition。
		for (LevelTransition t : transitions) {
			t.left += shift;
			t.right += shift;
			t.centerCell = shiftCellRight( t.centerCell, oldW, shift );
		}

		//2.1) 任务静态坐标：仪式场地中心（生成期由 RitualSiteRoom 记录为旧坐标）。
		//     仅当本层确实生成了仪式房、且记录坐标落在该房旧范围内才平移——
		//     ritualPos 是静态字段，可能残留其它楼层的值，盲目平移会污染别层坐标。
		if (CeremonialCandle.ritualPos > 0 && CeremonialCandle.ritualPos < oldW * oldH) {
			for (Room r : rooms) {
				if (r instanceof RitualSiteRoom) {
					int rx = CeremonialCandle.ritualPos % oldW;
					int ry = CeremonialCandle.ritualPos / oldW;
					if (rx >= r.left && rx <= r.right && ry >= r.top && ry <= r.bottom) {
						CeremonialCandle.ritualPos = shiftCellRight( CeremonialCandle.ritualPos, oldW, shift );
					}
					break;
				}
			}
		}

		//2.2) 房间范围与房间记录的门坐标（Door 对象被相邻的两个房间共享引用，必须去重后只平移一次）
		HashSet<Room.Door> shiftedDoors = new HashSet<>();
		for (Room r : rooms) {
			r.left += shift;
			r.right += shift;
			for (Room.Door d : r.connected.values()) {
				if (shiftedDoors.add( d )) {
					d.x += shift;
				}
			}
		}

		//2.3) 带锁房间记录（房内物品/宝箱/炼金锅拦截判定用）：门格与覆盖范围
		for (Level.LockedRoom lr : lockedRooms) {
			lr.doorCell = shiftCellRight( lr.doorCell, oldW, shift );
			lr.left += shift;
			lr.right += shift;
		}

		//2.4) 黑锁门格（次级BOSS库房专用门，黑钥匙开锁判定用）
		if (!blackLockedDoors.isEmpty()) {
			HashSet<Integer> shiftedBlackDoors = new HashSet<>();
			for (int c : blackLockedDoors) {
				shiftedBlackDoors.add( shiftCellRight( c, oldW, shift ) );
			}
			blackLockedDoors = shiftedBlackDoors;
		}

		//2.5) 生成期视觉覆盖层（地毯/装饰等自定义贴图）：按格坐标整体右移
		for (CustomTilemap ct : customTiles)   ct.tileX += shift;
		for (CustomTilemap ct : customTerrain) ct.tileX += shift;
		for (CustomTilemap ct : customWalls)   ct.tileX += shift;

		//2.6) 重建"生成阶段（房间 paint）已存在"的实体数据：
		//     花园房/毒气房/献祭房等会在 paint 时创建 blob，物品堆/陷阱/植物也可能已存在；
		//     这些数据的数组/键与旧地图尺寸绑定，必须随扩建同步重建（否则保存或运行时会数组越界）。
		remapGenPhaseContents( oldW, oldH, shift );

		//3) 通道连接点：优先贴边，且严禁穿入/砸穿任何特殊房、秘密房或上锁房间。
		//   ① 按 x 从小到大收集属于普通房/连接房且不穿过受保护房间的可通行格（门优先）；
		//   ② 逐个试挖纯墙走廊并做连通性 BFS，确保既不破墙绕过锁门、又保证通道入口无需钥匙直达主路。
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int pass = 0; pass < 2; pass++) {
			for (int x = 1; x < oldW - 1; x++) {
				for (int y = 1; y < oldH - 1; y++) {
					int cell = x + y * oldW;
					int tile = oldMap[cell];
					if ((Terrain.flags[tile] & Terrain.PASSABLE) == 0) continue;
					if (tile == Terrain.ENTRANCE || tile == Terrain.ENTRANCE_SP
							|| tile == Terrain.EXIT || tile == Terrain.LOCKED_EXIT || tile == Terrain.UNLOCKED_EXIT) {
						continue;
					}
					boolean door = (tile == Terrain.DOOR || tile == Terrain.OPEN_DOOR);
					if ((pass == 0) != door) continue;
					int newX = x + shift;
					if (isProtectedSiegeRoom( newX, y )) continue;
					if (!siegeRaySafe( newX, y )) continue;
					candidates.add( cell );
				}
			}
		}

		int connectOldCell = -1;
		int connectOldX = -1;
		for (int cand : candidates) {
			int cx = cand % oldW;
			int candY = cand / oldW;
			int lastX = cx + shift;
			int[] backup = new int[lastX + 1];
			for (int x = 1; x <= lastX; x++) {
				int cell = x + candY * width();
				backup[x] = map[cell];
				if ((Terrain.flags[map[cell]] & Terrain.PASSABLE) == 0) {
					map[cell] = Terrain.EMPTY;
				}
			}
			int entry = 1 + candY * width();
			map[entry] = Terrain.ENTRANCE;
			if (passageConnected( entry )) {
				connectOldCell = cand;
				connectOldX = cx;
				break;
			}
			//不连通：整行回滚，试下一个候选
			for (int x = 1; x <= lastX; x++) {
				map[x + candY * width()] = backup[x];
			}
		}
		if (connectOldCell == -1) {
			//所有安全射线均失败时跳过本层围攻通道生成，绝不强挖砸穿锁房/特殊房或制造不可达入口
			return;
		}

		int cy = connectOldCell / oldW;
		int connectNewX = connectOldX + shift;

		//4) 从地图最左（x=1）沿该行挖到连接点（已由 siegeRaySafe 校验沿途不触及任何特殊房/秘密房/锁房）。
		for (int x = 1; x <= connectNewX; x++) {
			int cell = x + cy * width();
			if ((Terrain.flags[map[cell]] & Terrain.PASSABLE) == 0) {
				map[cell] = Terrain.EMPTY;
			}
		}

		//5) 尽头入口（最左可站格）
		int entryCell = 1 + cy * width();
		Painter.set( this, entryCell, Terrain.ENTRANCE );
		transitions.add( new LevelTransition( this, entryCell,
				LevelTransition.Type.BRANCH_EXIT,
				Dungeon.depth, SiegeEventLevel.BRANCH,
				LevelTransition.Type.BRANCH_ENTRANCE ) );
	}

	/** 坐标 (x, y)（已平移到新地图）是否落在任意特殊房、秘密房或带锁房间（含外框墙）内。 */
	private boolean isProtectedSiegeRoom( int x, int y ) {
		if (rooms != null) {
			for (Room r : rooms) {
				if (r == null) continue;
				if (r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom
						|| r instanceof com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.ConnectionRoom) {
					continue;
				}
				if (x >= r.left && x <= r.right && y >= r.top && y <= r.bottom) {
					return true;
				}
			}
		}
		if (lockedRooms != null) {
			for (Level.LockedRoom lr : lockedRooms) {
				if (x >= lr.left && x <= lr.right && y >= lr.top && y <= lr.bottom) {
					return true;
				}
			}
		}
		return false;
	}

	/** 检查从左缘 (1, y) 水平挖到 (targetX, y) 的射线是否安全（不触碰受保护房间/特殊地形/实体）。 */
	private boolean siegeRaySafe( int targetX, int y ) {
		for (int x = 1; x < targetX; x++) {
			if (isProtectedSiegeRoom( x, y )) return false;
			int cell = x + y * width();
			int t = map[cell];
			if (t == Terrain.LOCKED_DOOR || t == Terrain.CRYSTAL_DOOR || t == Terrain.HERO_LKD_DR
					|| t == Terrain.SECRET_DOOR || t == Terrain.BARRICADE || t == Terrain.BOOKSHELF
					|| t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP
					|| t == Terrain.EXIT || t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT
					|| t == Terrain.WELL || t == Terrain.EMPTY_WELL || t == Terrain.ALCHEMY
					|| t == Terrain.PEDESTAL || t == Terrain.STATUE || t == Terrain.STATUE_SP) {
				return false;
			}
			if (heaps.get( cell ) != null || findMob( cell ) != null) return false;
		}
		return true;
	}

	/**
	 * 通道连通性自检：从扩建后的通道入口格出发（4 邻接，按 Terrain.flags 的 PASSABLE 位判定），
	 * 能否走到本层原有的上行入口/下行出口。用于剔除「连到边界孤立空地」或「连进锁死房间」的候选，
	 * 保证围攻事件入口通道不会被墙堵死、所连房间的入口不会无法进入。
	 */
	private boolean passageConnected( int entryCell ) {
		int w = width();
		int h = height();
		int total = length();
		if (entryCell < 0 || entryCell >= total) return false;
		int targetA = entrance();
		int targetB = exit();
		boolean hasA = targetA > 0 && targetA < total;
		boolean hasB = targetB > 0 && targetB < total;
		if (!hasA && !hasB) return true; //无旧入口/出口可比对：不做限制

		boolean[] seen = new boolean[total];
		int[] queue = new int[total];
		int head = 0;
		int tail = 0;
		queue[tail++] = entryCell;
		seen[entryCell] = true;
		while (head < tail) {
			int cell = queue[head++];
			if ((hasA && cell == targetA) || (hasB && cell == targetB)) return true;
			int x = cell % w;
			int y = cell / w;
			if (x > 0)     tail = enqueuePassable( cell - 1, seen, queue, tail );
			if (x < w - 1) tail = enqueuePassable( cell + 1, seen, queue, tail );
			if (y > 0)     tail = enqueuePassable( cell - w, seen, queue, tail );
			if (y < h - 1) tail = enqueuePassable( cell + w, seen, queue, tail );
		}
		return false;
	}

	/** 连通性 BFS 的入队辅助：跳过已访问与不可通行格，返回新的队尾。 */
	private int enqueuePassable( int cell, boolean[] seen, int[] queue, int tail ) {
		if (seen[cell]) return tail;
		if ((Terrain.flags[map[cell]] & Terrain.PASSABLE) == 0) return tail;
		seen[cell] = true;
		queue[tail] = cell;
		return tail + 1;
	}

	/** 旧坐标 cell 右移 shift 列后的新坐标 */
	private int shiftCellRight( int cell, int oldW, int shift ) {
		int x = cell % oldW;
		int y = cell / oldW;
		return (x + shift) + y * width();
	}

	/**
	 * 扩建后重建生成阶段已存在的实体数据：
	 * blob 数组按下标映射重建；物品堆/陷阱/植物按 cell 键重建；单位坐标平移。
	 * （正常情况后三者与 mobs 在 build 阶段为空，此处为防御性处理。）
	 */
	private void remapGenPhaseContents( int oldW, int oldH, int shift ) {

		//blob：旧下标 → 新下标映射（x+shift, y 不变）
		if (blobs != null && !blobs.isEmpty()) {
			int[] cellMap = new int[oldW * oldH];
			for (int y = 0; y < oldH; y++) {
				for (int x = 0; x < oldW; x++) {
					cellMap[x + y * oldW] = (x + shift) + y * width();
				}
			}
			for (com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob b : blobs.values()) {
				b.remapArrays( length(), cellMap, shift );
			}
		}

		//物品堆 / 陷阱 / 植物：SparseArray 以 cell 为键，重建平移（同时同步实体自身 pos 字段——
		//sprite 摆放、物品 seen 判定、存档存取都以实体 pos 为准，只改键会造成"物品看得见却拾取不到"）
		heaps = remapCellSparseArray( heaps, oldW, shift );
		traps = remapCellSparseArray( traps, oldW, shift );
		plants = remapCellSparseArray( plants, oldW, shift );

		//单位坐标平移（生成阶段一般无单位；特殊房间 paint 阶段会加入守卫/店主等）
		//带"附加坐标"的单位（房间范围/门格/领域边界等）通过覆写 Mob.onLevelShifted 自行同步，
		//避免逐个 instanceof 特判遗漏（如哨兵房 Sentry.room、库房守卫 bounds、至暗领域付费门等）
		if (mobs != null) {
			for (Mob m : mobs) {
				m.pos = shiftCellRight( m.pos, oldW, shift );
				m.onLevelShifted( oldW, shift );
			}
		}
	}

	/** SparseArray<cell, T> 的键平移重建（keyArray/valueList 顺序一致，可按下标配对） */
	private <T> com.watabou.utils.SparseArray<T> remapCellSparseArray(
			com.watabou.utils.SparseArray<T> src, int oldW, int shift ) {
		if (src == null || src.size == 0) {
			return src;
		}
		com.watabou.utils.SparseArray<T> dst = new com.watabou.utils.SparseArray<>();
		int[] keys = src.keyArray();
		java.util.List<T> values = src.valueList();
		for (int i = 0; i < keys.length; i++) {
			int x = keys[i] % oldW;
			int y = keys[i] / oldW;
			int newCell = (x + shift) + y * width();
			T v = values.get( i );
			//实体自身 pos 必须与键同步（sprite 摆放、物品 seen 判定、存档恢复均以其为准）
			if (v instanceof Heap) {
				((Heap) v).pos = newCell;
			} else if (v instanceof Trap) {
				((Trap) v).pos = newCell;
			} else if (v instanceof Plant) {
				((Plant) v).pos = newCell;
			}
			dst.put( newCell, v );
		}
		return dst;
	}

	/** 封闭通道：移除入口 transition 并把通道段填墙（一次性） */
	private void sealSiegePassage( LevelTransition entry ) {
		ArrayList<LevelTransition> remove = new ArrayList<>();
		for (LevelTransition t : transitions) {
			if (t.type == LevelTransition.Type.BRANCH_EXIT
					&& t.destBranch == SiegeEventLevel.BRANCH) {
				remove.add( t );
			}
		}
		if (remove.isEmpty()) {
			return;
		}
		transitions.removeAll( remove );

		int cy = entry.cell() / width();
		for (int x = 1; x <= SIEGE_PASSAGE_EXTENSION; x++) {
			int cell = x + cy * width();
			if (cell < 0 || cell >= length()) {
				continue;
			}
			//封墙前先把该格上的物品堆/陷阱/植物迁走，避免被封闭的墙体埋住（"物品/钥匙在墙里"）
			relocateContentsBeforeSeal( cell );
			map[cell] = Terrain.WALL;
			if (Dungeon.level == this) {
				passable[cell] = false;
				solid[cell] = true;
				losBlocking[cell] = true;
				GameScene.updateMap( cell );
			}
		}
		if (Dungeon.level == this) {
			Dungeon.observe();
		}
	}

	/**
	 * 封闭通道前处理该格上的内容：
	 *  - 物品堆：迁到最近、且不在本次封墙路段上的合法空地（优先空格），避免被埋进墙；
	 *  - 陷阱/植物：直接移除（墙内陷阱/植物无意义且会残留脏数据）。
	 */
	private void relocateContentsBeforeSeal( int cell ) {
		Heap h = heaps.get( cell );
		if (h != null) {
			int dest = nearestSealDestCell( cell );
			if (dest != -1 && dest != cell) {
				heaps.remove( cell );
				h.pos = dest;
				heaps.put( dest, h );
				if (Dungeon.level == this && h.sprite != null) {
					h.sprite.point( h.sprite.worldToCamera( dest ) );
				}
			}
		}
		traps.remove( cell );
		plants.remove( cell );
	}

	/**
	 * 为被封路段上的物品堆寻找迁移格：
	 * 排除本次将被封墙的同一行路段（x∈[1,SIEGE_PASSAGE_EXTENSION]），优先空格，其次允许已有堆的合法格。
	 * 确定性搜索、不消耗 Random。
	 */
	private int nearestSealDestCell( int cell ) {
		int w = width();
		int cx = cell % w, cy = cell / w;
		int firstValid = -1;
		for (int radius = 1; radius <= 8; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
					int x = cx + dx, y = cy + dy;
					if (x < 0 || x >= w || y < 0 || y >= height()) continue;
					//排除本次封墙路段（同一行、x∈[1,SIEGE_PASSAGE_EXTENSION]），否则会被后续封墙再次埋住
					if (y == cy && x >= 1 && x <= SIEGE_PASSAGE_EXTENSION) continue;
					int c = x + y * w;
					if ((Terrain.flags[map[c]] & Terrain.SOLID) != 0) continue;
					if (heaps.get( c ) == null) return c;
					if (firstValid == -1) firstValid = c;
				}
			}
		}
		return firstValid;
	}
}
