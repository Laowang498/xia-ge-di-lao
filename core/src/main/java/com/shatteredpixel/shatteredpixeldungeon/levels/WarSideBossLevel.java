/*
 * 战火世界支线副本——第5关（BOSS 关：RZB-YQ60型终结机器人）。
 *
 * 房间：15×15 竞技场。最外圈为不可破坏的墙（Terrain.WALL），内部按
 *   docs/战火支线BOSS/ALIGNMENT §3 的设计图放置 8 组可破坏墙体（Terrain.WALL_DECO，
 *   外观与普通墙区分、同为 SOLID）；钻头破坏后变 EMPTY_DECO（可通行装饰）。
 *   8 组 = 四角 2宽×3高 块（(1,1)-(2,3)/(12,1)-(13,3)/(1,11)-(2,13)/(12,11)-(13,13)）
 *        + 四条 2宽×1高 横条（(5,4)-(6,4)/(8,4)-(9,4)/(5,9)-(6,9)/(8,9)-(9,9)）。
 *   入口在 (7,13)，战斗区中央 (7,7)；击杀后中央 (7,7) 出现通往主线第21层的楼梯。
 *
 * 外观：沿用战火世界（tiles_war / WATER_WAR / 城市战火视觉特效）。
 * 关卡编码：本关 = (depth 20, branch 7)（WarSideLevel.BOSS_DEPTH）。depth 取 20 既让
 *   Dungeon.bossLevel() 成立，又让通关后中央楼梯 (21,0,REGULAR_ENTRANCE) 直通主线第21层；
 *   支线普通关（第1~4关）则编码为 (depth 19, branch 3~6)，详见 WarSideLevel。
 * 过渡：本关地形是手绘的、不吃房间池，故无需按 depth 取等效层；上楼过渡显式指向
 *   (19, 6, REGULAR_EXIT) → 回到支线第4关。向下通往 21 层的过渡**不在此处注册**：
 *   中央 (7,7) 整局可通行，若 build() 时就注册，玩家一踩上去便会提前触发；故只在
 *   revealExit() 里（BOSS 被击杀后）才追加该过渡并把 (7,7) 置为 Terrain.EXIT。
 *
 * 进场演出（按英雄回合，挂英雄 Buff IntroTracker 计时，详见 DESIGN §2.2/§3.1）：
 *   进入本层 → 提示"你感觉到强烈的不安"；首次离开入口格 → 封锁（入口变墙+震屏+落石）；
 *   4/6 回合震屏+落石；8 回合标记英雄所在格；9 回合扩为 3×3；10 回合 BOSS 落下并开战。
 *   演出状态（sealed/bossSpawned/bossSlain）随关卡存档持久化，旧档缺省 false。
 */
package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RZBBoss;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class WarSideBossLevel extends Level {

	{
		color1 = 0x4b6636;
		color2 = 0xf2f2f2;
	}

	/** 房间尺寸（15×15），见 ALIGNMENT §3 */
	public static final int WIDTH = 15, HEIGHT = 15;

	/** 战斗区中央格：击杀后此处出现通往第21层的楼梯 */
	public static int centerCell() {
		return 7 + 7 * WIDTH;
	}

	/** 入口格（正下方）：返回支线第4关 */
	public static int entranceCell() {
		return 7 + 13 * WIDTH;
	}

	// 8组可破坏墙体（像素图闭区间坐标：x0,y0,x1,y1）
	private static final int[][] DIGGABLE_GROUPS = {
			// 四角 2宽×3高
			{1, 1, 2, 3}, {12, 1, 13, 3},
			{1, 11, 2, 13}, {12, 11, 13, 13},
			// 四条 2宽×1高 横条
			{5, 4, 6, 4}, {8, 4, 9, 4},
			{5, 9, 6, 9}, {8, 9, 9, 9}
	};

	// 可破坏格查表（仅8组内部为 true；外圈恒 false）
	private static final boolean[] DIGGABLE = buildDiggable();
	private static boolean[] buildDiggable() {
		boolean[] b = new boolean[WIDTH * HEIGHT];
		for (int[] g : DIGGABLE_GROUPS) {
			for (int y = g[1]; y <= g[3]; y++) {
				for (int x = g[0]; x <= g[2]; x++) {
					b[x + y * WIDTH] = true;
				}
			}
		}
		return b;
	}

	// 演出/战况状态（随关卡存档持久化）
	private boolean sealed = false;
	private boolean bossSpawned = false;
	private boolean bossSlain = false;

	private static final String SEALED = "war_boss_sealed";
	private static final String BOSS_SPAWNED = "war_boss_spawned";
	private static final String BOSS_SLAIN = "war_boss_slain";

	/**
	 * 入场演出期间（BOSS未出现 / 已被击杀）的战火氛围曲：**剔除 war_3/war_4**。
	 * 这两首即机甲BOSS一/二阶段曲（Assets.Music.RZB_BOSS_P1/P2），按用户口径
	 * "BOSS出现后才更改背景音乐"——本房间在BOSS出现前不得播出它们。
	 */
	private static final String[] PRE_BOSS_TRACKS
			= new String[]{Assets.Music.WAR_1, Assets.Music.WAR_2, Assets.Music.WAR_5};
	private static final float[] PRE_BOSS_TRACK_CHANCES = new float[]{1f, 1f, 1f};

	@Override
	public void playLevelMusic() {
		if (bossSpawned && !bossSlain) {
			//BOSS出现后才切机甲BOSS曲：一阶段（默认）/ 二阶段（HP≤1/3，与 RZBBoss 的切曲阈值一致）
			boolean phase2 = false;
			for (Mob m : mobs) {
				if (m instanceof RZBBoss) {
					RZBBoss boss = (RZBBoss) m;
					phase2 = boss.HP * 3 <= boss.HT;
					break;
				}
			}
			Music.INSTANCE.play(phase2 ? Assets.Music.RZB_BOSS_P2 : Assets.Music.RZB_BOSS_P1, true);
		} else if (Statistics.amuletObtained && !Dungeon.endless) {
			//2026-11-16 无尽模式：旧循环的护符不应让新循环全程播放紧张音乐
			Music.INSTANCE.play(Assets.Music.CITY_TENSE, true);
		} else {
			Music.INSTANCE.playTracks(PRE_BOSS_TRACKS, PRE_BOSS_TRACK_CHANCES, false);
		}
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_WAR;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_WAR;
	}

	@Override
	protected boolean build() {

		setSize(WIDTH, HEIGHT);

		//外圈：不可破坏的墙；内部：整片空地
		Painter.fill(this, 0, 0, WIDTH, HEIGHT, Terrain.WALL);
		Painter.fill(this, 1, 1, WIDTH - 2, HEIGHT - 2, Terrain.EMPTY);

		//8组可破坏墙体（WALL_DECO：外观与普通墙区分、同为 SOLID）
		for (int[] g : DIGGABLE_GROUPS) {
			Painter.fill(this, g[0], g[1], g[2] - g[0] + 1, g[3] - g[1] + 1, Terrain.WALL_DECO);
		}

		//入口（正下方）：返回支线第4关 = (depth 19, branch 6)
		int entrance = entranceCell();
		Painter.set(this, 7, 13, Terrain.ENTRANCE);
		transitions.add(new LevelTransition(this, entrance, LevelTransition.Type.REGULAR_ENTRANCE,
				WarSideLevel.EFFECTIVE_DEPTH, WarSideLevel.BOSS_BRANCH - 1, LevelTransition.Type.REGULAR_EXIT));

		//注：通往21层的中央楼梯不在此处注册，改由 revealExit() 在 BOSS 被击杀后追加

		return true;
	}

	@Override
	protected void createMobs() {
		//BOSS 由进场演出的 spawnBoss() 生成，不刷小怪
	}

	@Override
	protected void createItems() {
		//本次不放物品
	}

	// ==================================================================
	// 可破坏墙体（钻头）
	// ==================================================================

	/** 钻头判定：仅8组内部可破坏块（当前仍为 WALL_DECO）返回 true；外圈恒 false；已破坏格 false */
	public boolean isDiggableWall(int cell) {
		if (cell < 0 || cell >= length()) {
			return false;
		}
		return DIGGABLE[cell] && map[cell] == Terrain.WALL_DECO;
	}

	/** 钻头破坏单格：WALL_DECO→EMPTY_DECO + 碎屑粒子 + 落石音效 + cleanWalls + updateMap + observe */
	public boolean digWall(int cell) {
		if (!isDiggableWall(cell)) {
			return false;
		}
		set(cell, Terrain.EMPTY_DECO);
		cleanWalls();
		GameScene.updateMap(cell);
		Dungeon.observe();

		CellEmitter.get(cell).start(Speck.factory(Speck.ROCK), 0.07f, 10);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS);
		return true;
	}

	// ==================================================================
	// BOSS 生成 / 进场演出
	// ==================================================================

	/**
	 * 第10回合：生成并放置 RZBBoss。
	 * 落点 = zoneCenter（openSpace 满足时），否则兜底 centerCell()；落点占位者击退至最近可通行空格
	 * （找不到则原地不动），随后 GameScene.add(boss) → boss.landFromAbove(实际落点)。幂等。
	 */
	public void spawnBoss(int zoneCenter) {
		if (bossSpawned) {
			return;
		}
		if (!sealed) {
			sealRoom();
		}

		int landing;
		if (zoneCenter >= 0 && zoneCenter < length() && openSpace[zoneCenter]) {
			landing = zoneCenter;
		} else {
			landing = centerCell();
		}

		//落点占位者击退到最近可通行空格（LARGE 体积需 openSpace）
		Char occupant = Actor.findChar(landing);
		if (occupant != null) {
			int dest = -1;
			for (int i : PathFinder.NEIGHBOURS8) {
				int c = landing + i;
				if (c >= 0 && c < length() && passable[c] && openSpace[c] && Actor.findChar(c) == null) {
					dest = c;
					break;
				}
			}
			if (dest != -1) {
				occupant.pos = dest;
				if (occupant.sprite != null) {
					occupant.sprite.place(dest);
				}
			}
		}

		RZBBoss boss = new RZBBoss();
		boss.pos = landing;
		GameScene.add(boss);
		bossSpawned = true;
		boss.landFromAbove(landing);
	}

	@Override
	public Actor addRespawner() {
		//本层无常规怪补刷；仅负责进场演出的初始化（提示 + 计时 Buff）。
		//★只要求"BOSS尚未生成/未被击杀"——不要求 !sealed：封锁（英雄首次离开入口格）之后演出仍需继续，
		// 且中途读档/异常丢失 Buff 时能重新挂上继续计时（2026-10-13 实机 BUG 修复配套）。
		//仅当 Buff 不存在时才挂新表并提示：读档时 Buff 随英雄存档保留 → 计数续算，"离开本层再重进"时
		// Buff 已在 act() 中自检异层 detach → 此处重新挂表即等价于"演出重置"。
		if (!bossSpawned && !bossSlain && Dungeon.hero != null
				&& Dungeon.hero.buff(IntroTracker.class) == null) {
			GLog.w(Messages.get(this, "uneasy"));
			Buff.affect(Dungeon.hero, IntroTracker.class);
		}
		return null;
	}

	@Override
	public void occupyCell(Char ch) {
		if (ch == Dungeon.hero && !bossSpawned && !bossSlain) {
			//兜底自愈：演出计时 Buff 若因任何原因缺失（异常摘除/特殊换层路径），重新挂上继续计时，
			//避免"英雄在房间内但演出表停了 → BOSS 永不出现"的软锁。
			if (Dungeon.hero.buff(IntroTracker.class) == null) {
				Buff.affect(Dungeon.hero, IntroTracker.class);
			}
			//英雄离开入口格 → 封锁（入口变墙+震屏+落石音效）
			if (!sealed && ch.pos != entranceCell()) {
				sealRoom();
			}
		}
		super.occupyCell(ch);
	}

	/** 入口封锁：入口变墙+角色/物品挪位+震屏+落石音效；幂等；置 sealed */
	public void sealRoom() {
		if (sealed) {
			return;
		}

		super.seal(); //取得 locked 语义（locked=true + 英雄挂 LockedFloor）

		int entrance = entranceCell();
		set(entrance, Terrain.WALL);

		//入口格上的掉落物挪到相邻可通行格
		Heap heap = heaps.get(entrance);
		while (heap != null && !heap.isEmpty()) {
			int n;
			do {
				n = entrance + PathFinder.NEIGHBOURS8[Random.Int(8)];
			} while (!passable[n]);
			Heap dropped = drop(heap.pickUp(), n);
			dropped.seen = heap.seen;
		}

		//入口格上的角色挪到相邻可通行格
		Char ch = Actor.findChar(entrance);
		if (ch != null) {
			int n;
			do {
				n = entrance + PathFinder.NEIGHBOURS8[Random.Int(8)];
			} while (!passable[n]);
			ch.pos = n;
			if (ch.sprite != null) {
				ch.sprite.place(n);
			}
		}

		GameScene.updateMap(entrance);
		Dungeon.observe();

		CellEmitter.get(entrance).start(Speck.factory(Speck.ROCK), 0.07f, 10);
		PixelScene.shake(3, 0.7f);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS);

		sealed = true;
	}

	/** 入口恢复（墙变回 ENTRANCE）；幂等 */
	public void unsealRoom() {
		if (!sealed) {
			return;
		}

		super.unseal();

		set(entranceCell(), Terrain.ENTRANCE);
		GameScene.updateMap(entranceCell());
		Dungeon.observe();

		sealed = false;
	}

	/** 中央(7,7)置 Terrain.EXIT + 粒子演出 + 过渡 (21,0,REGULAR_ENTRANCE) + (7,7)占位者清位；幂等 */
	public void revealExit() {
		int exit = centerCell();

		//幂等：已存在同格的 REGULAR_EXIT 过渡则直接返回（读档后同样成立）
		for (LevelTransition t : transitions) {
			if (t.type == LevelTransition.Type.REGULAR_EXIT && t.cell() == exit) {
				return;
			}
		}

		set(exit, Terrain.EXIT);

		//(7,7)占位者清位（挪到相邻可通行格；找不到则原地不动）
		Char occupant = Actor.findChar(exit);
		if (occupant != null) {
			for (int i : PathFinder.NEIGHBOURS8) {
				int c = exit + i;
				if (c >= 0 && c < length() && passable[c] && Actor.findChar(c) == null) {
					occupant.pos = c;
					if (occupant.sprite != null) {
						occupant.sprite.place(c);
					}
					break;
				}
			}
		}

		transitions.add(new LevelTransition(this, exit, LevelTransition.Type.REGULAR_EXIT,
				21, 0, LevelTransition.Type.REGULAR_ENTRANCE));

		GameScene.updateMap(exit);
		Dungeon.observe();

		CellEmitter.get(exit).burst(Speck.factory(Speck.ROCK), 12);
		CellEmitter.center(exit).burst(Speck.factory(Speck.LIGHT), 6);
		if (heroFOV[exit]) {
			Sample.INSTANCE.play(Assets.Sounds.ROCKS);
		}
	}

	/** 击杀流程总入口（由 RZBBoss.die() 调用）：入口恢复 + 中央出楼梯 + 置 bossSlain；幂等 */
	public void onBossDefeated() {
		unsealRoom();
		revealExit();
		bossSlain = true;
	}

	public boolean isSealed() {
		return sealed;
	}

	public boolean isBossSpawned() {
		return bossSpawned;
	}

	public boolean isBossSlain() {
		return bossSlain;
	}

	@Override
	public int randomRespawnCell(Char ch) {
		ArrayList<Integer> candidates = new ArrayList<>();
		int entrance = entrance();
		for (int i = 0; i < length(); i++) {
			if (!passable[i] || i == entrance) {
				continue;
			}
			if (Actor.findChar(i) != null) {
				continue;
			}
			if (Char.hasProp(ch, Char.Property.LARGE) && !openSpace[i]) {
				continue;
			}
			candidates.add(i);
		}
		if (candidates.isEmpty()) {
			return -1;
		}
		return Random.element(candidates);
	}

	// ==================================================================
	// 进场演出计时（挂英雄 Buff，按英雄回合 +1）
	// ==================================================================

	/**
	 * 进场演出计时器：每回合 +1。
	 * 4/6 → 震屏+落石；8 → 标记英雄所在格；9 → 扩为3×3；10 → BOSS 落下并 detach。
	 * 终止条件仅两个：当前层已不是本层（离开本层演出作废）、或 BOSS 已生成。
	 * ★封锁(sealed)不在终止条件内——封锁后演出仍需继续（2026-10-13 实机 BUG 修复点）。
	 */
	public static class IntroTracker extends Buff {

		private int count = 0;
		private int markCell = -1;

		{
			type = buffType.NEUTRAL;
		}

		@Override
		public boolean act() {
			if (!(Dungeon.level instanceof WarSideBossLevel)) {
				detach();
				return true;
			}
			WarSideBossLevel level = (WarSideBossLevel) Dungeon.level;
			//★注意：不能再把 level.sealed 当作"演出结束"——入口封锁发生在"英雄首次离开入口格"，
			// 而演出计数正是在封锁之后才继续推进（4/6/8/9/10）；此前把 sealed 视为 detach 条件
			// 会导致英雄一动就停表、BOSS 永不出现（2026-10-13 实机 BUG）。
			if (level.bossSpawned) {
				detach();
				return true;
			}

			count++;

			if (count == 4 || count == 6) {
				PixelScene.shake(4, 0.8f);
				Sample.INSTANCE.play(Assets.Sounds.ROCKS);
			} else if (count == 8) {
				markCell = target.pos;
				GameScene.targetedCell(markCell, 2f);
			} else if (count == 9) {
				if (markCell >= 0) {
					markAround(markCell);
				}
			} else if (count == 10) {
				level.spawnBoss(markCell);
				detach();
				return true;
			}

			spend(TICK);
			return true;
		}

		/** 以中心格标记 3×3（越界格跳过） */
		private static void markAround(int center) {
			int w = WIDTH;
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int cell = center + dx + dy * w;
					if (Dungeon.level.insideMap(cell)) {
						GameScene.targetedCell(cell, 1f);
					}
				}
			}
		}

		private static final String COUNT = "count";
		private static final String MARK_CELL = "mark_cell";

		@Override
		public void storeInBundle(Bundle bundle) {
			super.storeInBundle(bundle);
			bundle.put(COUNT, count);
			bundle.put(MARK_CELL, markCell);
		}

		@Override
		public void restoreFromBundle(Bundle bundle) {
			super.restoreFromBundle(bundle);
			count = bundle.getInt(COUNT);
			markCell = bundle.contains(MARK_CELL) ? bundle.getInt(MARK_CELL) : -1;
		}
	}

	// ==================================================================
	// 存档持久化
	// ==================================================================

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(SEALED, sealed);
		bundle.put(BOSS_SPAWNED, bossSpawned);
		bundle.put(BOSS_SLAIN, bossSlain);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//旧档缺省 false（兼容写法）
		sealed = bundle.contains(SEALED) && bundle.getBoolean(SEALED);
		bossSpawned = bundle.contains(BOSS_SPAWNED) && bundle.getBoolean(BOSS_SPAWNED);
		bossSlain = bundle.contains(BOSS_SLAIN) && bundle.getBoolean(BOSS_SLAIN);
	}

	@Override
	public Group addVisuals() {
		super.addVisuals();
		CityLevel.addCityVisuals(this, visuals);
		return visuals;
	}

	@Override
	public Group addWallVisuals() {
		super.addWallVisuals();
		CityLevel.addCityWallVisuals(this, wallVisuals);
		return wallVisuals;
	}

	@Override
	public String tileName(int tile) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(WarWorldLevel.class, "water_name");
			case Terrain.HIGH_GRASS:
				return Messages.get(WarWorldLevel.class, "high_grass_name");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(WarWorldLevel.class, "region_deco_name");
			default:
				return super.tileName(tile);
		}
	}

	@Override
	public String tileDesc(int tile) {
		switch (tile) {
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
				return Messages.get(WarWorldLevel.class, "entrance_desc");
			case Terrain.EXIT:
				return Messages.get(WarWorldLevel.class, "exit_desc");
			case Terrain.WALL_DECO:
			case Terrain.EMPTY_DECO:
				return Messages.get(WarWorldLevel.class, "deco_desc");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(WarWorldLevel.class, "region_deco_desc");
			default:
				return super.tileDesc(tile);
		}
	}
}