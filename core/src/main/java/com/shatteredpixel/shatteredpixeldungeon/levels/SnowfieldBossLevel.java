/*
 * 雪原 BOSS 层（第 5 层·雪山大脚怪）——雪原种子局时替换原版史莱姆王（Goo）的 BOSS 房。
 *
 * 布局 v2（35×21 手写，见 docs/雪原BOSS-雪山大脚怪/map_spec_snowfield_boss_v2.py 的连通性自检）：
 *   最外圈恒为墙；中央 9×9 竞技场（x=13..21, y=7..15）环带为冰水（Terrain.WATER：可通行、
 *   雪原冰面外观、1.5× 移速），内圈 7×7 为地板，环带四角各一块 2×2 墙，右中三格墙凸进环带；
 *   一圈 1 格厚走廊（x=12/x=22 竖 + y=6/y=16 横）四面贴场；竖走廊上下延伸至 y=2/18；
 *   四角 5×4 房间（(2..6,2..5)/(28..32,2..5)/(2..6,15..18)/(28..32,15..18)）经 5 格连廊接竖走廊，
 *   **入口在四角房间中心随机取一（独立随机流，同种子可复现）**；
 *   → 入口到竞技场最近 9 格、房间边缘到竞技场 7 格（用户要求 ≥6 格，走廊已加长）。
 *   顶部中央：2 格冰水 → 凹室（(16,2) 为向下楼梯）→ **2 格封闭墙 (16,3)(17,3)**（BOSS 死后打开）→ 通道下接上走廊。
 *   左侧中部另有**鼠王房**（7×7 @ x=2..8, y=8..14，**暗门 (8,11)** 进入，照
 *   levels/rooms/secret/RatKingRoom.paint 的写法手绘：地毯/雕像/枕垫装饰 + 鼠王 NPC + 金币）。
 *   BOSS 出生点 (17,11)（战斗区正中）。
 *
 * 流程：进层（addRespawner）→ 生成 BOSS（沉睡，**不封锁**）；BOSS 进入战斗状态（惊醒/发现玩家/被攻击）
 *   → seal() 取得 locked 语义（入口/楼梯在 BOSS 战结束前不可用）；BOSS 被击败（onBossDefeated）或
 *   驯服（onBossTamed）→ 2 格封闭墙变 EMPTY_SP、凹室变 EXIT、unseal() → 英雄可下楼前往第 6 层。
 *   2026-10-21 新设定：楼层封锁只在"进入战斗状态"时开启，不再随进层提前封锁。
 *   战况状态（bossSpawned / bossSlain / 封闭墙 / 凹室格）随关卡存档持久化，旧档缺键取缺省值。
 *
 * 继承 SnowfieldLevel：自带雪墙+冰面贴图、雪原音乐与英雄"严寒"Buff，且该层无草丛/木桶。
 * BOSS 战期间（locked）按原版第 5 层的口径切到 BOSS 战音乐（Assets.Music.SEWERS_BOSS）。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnowfieldCold;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SnowMountainBigfoot;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.RatKing;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.RatKingRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.custom.Carpet;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SnowfieldBossLevel extends SnowfieldLevel {

	/** 房间尺寸（35×21），见本类头部注释与地图自检脚本 */
	public static final int WIDTH = 35, HEIGHT = 21;

	//===== 关键格点（均由 build() 的手绘布局决定）=====

	/** 中央竞技场：左上角 (13,7)、边长 9（即 x=13..21, y=7..15） */
	private static final int ARENA_LEFT = 13, ARENA_TOP = 7, ARENA_SIZE = 9;

	/** 竞技场环带四角的 2×2 墙块（左上角坐标） */
	private static final int[][] ARENA_CORNER_BLOCKS = { {13, 7}, {20, 7}, {13, 14}, {20, 14} };

	/** BOSS 出生点：(17,11)，战斗区正中（该格本身就是地板） */
	private static final int BOSS_CELL = 17 + 11 * WIDTH;

	/** 顶部凹室（向下楼梯格）：(16,2) */
	private static final int ALCOVE = 16 + 2 * WIDTH;

	/** 2 格封闭墙：(16,3)(17,3)——BOSS 被击败/驯服后打开 */
	private static final int[] CLOSED_WALLS = { 16 + 3 * WIDTH, 17 + 3 * WIDTH };

	/** 四角房间中心的候选入口落点：(4,4)/(30,4)/(4,17)/(30,17) */
	private static final int[] ENTRANCE_CANDIDATES = {
			4 + 4 * WIDTH, 30 + 4 * WIDTH,
			4 + 17 * WIDTH, 30 + 17 * WIDTH
	};

	//===== 鼠王房（7×7 @ (2,8)）=====

	private static final int RAT_LEFT = 2, RAT_TOP = 8, RAT_SIZE = 7;
	/** 鼠王所在中心格 (5,11) */
	private static final int RAT_CENTER = 5 + 11 * WIDTH;
	/** 暗门格 (8,11)：原版米 RatKingRoom 用 Door.Type.HIDDEN，手绘层等价为 Terrain.SECRET_DOOR */
	private static final int RAT_DOOR = 8 + 11 * WIDTH;

	/**
	 * 四角随机入口所用的独立随机流偏移。
	 * 先例：SnowfieldLevel.GIANT_ICE_SEED_OFFSET（giantIceSpawnsOn 用 push/pop 走独立生成器）——
	 * 既保证"同种子同一入口"可复现，又不污染本层的其它随机内容。
	 */
	private static final long ENTRANCE_SEED_OFFSET = 881881L;

	//===== 战况状态（随关卡存档持久化）=====

	/** BOSS 是否已生成（进层时生成一次；存档键 boss_spawned） */
	public boolean bossSpawned = false;

	/** BOSS 是否已被击败/驯服（存档键 boss_slain） */
	private boolean bossSlain = false;

	/** BOSS 战是否**已真正开启**（BOSS 惊醒时由 BOSS 侧调 startBossMusic() 置位）；存档键 boss_fight_started。
	 *  用途：决定 BGM 是否切到 BOSS 战曲目（见 playLevelMusic）。 */
	public boolean bossFightStarted = false;

	private static final String BOSS_FIGHT_STARTED = "boss_fight_started";

	/** 2 格封闭墙（存档键 sealed_walls）；缺省按地图常量，读档后 onBossDefeated() 仍能逐格生效（幂等） */
	private int[] sealedWalls = CLOSED_WALLS.clone();

	/** 凹室格（存档键 alcove_cell）；同上 */
	private int alcoveCell = ALCOVE;

	private static final String BOSS_SPAWNED = "boss_spawned";
	private static final String BOSS_SLAIN   = "boss_slain";
	private static final String SEALED_WALLS = "sealed_walls";
	private static final String ALCOVE_CELL  = "alcove_cell";

	// ==================================================================
	// 地图
	// ==================================================================

	@Override
	protected boolean build() {

		setSize( WIDTH, HEIGHT );

		//整图先铺墙：外框边框天然保持墙
		Painter.fill( this, 0, 0, WIDTH, HEIGHT, Terrain.WALL );

		//中央竞技场 9×9：整块冰水；再把内圈 7×7 铺地板
		Painter.fill( this, ARENA_LEFT, ARENA_TOP, ARENA_SIZE, ARENA_SIZE, Terrain.WATER );
		Painter.fill( this, ARENA_LEFT + 1, ARENA_TOP + 1, ARENA_SIZE - 2, ARENA_SIZE - 2, Terrain.EMPTY );

		//环带四角 2×2 墙块：★必须画在"内圈地板"之后，才会覆盖掉 (14,7)/(14,8) 等内圈格
		for (int[] block : ARENA_CORNER_BLOCKS) {
			Painter.fill( this, block[0], block[1], 2, 2, Terrain.WALL );
		}

		//竞技场右列 3 格墙（凸进环带、断开该侧通路）
		Painter.fill( this, ARENA_LEFT + ARENA_SIZE - 1, ARENA_TOP + 3, 1, 3, Terrain.WALL );

		//走廊环（1 格厚）+ 竖走廊上下延伸：四面都贴着环带（冰水可通行）
		Painter.fill( this, 12, 2, 1, 17, Terrain.EMPTY );   // 左竖走廊 x=12, y=2..18
		Painter.fill( this, 22, 2, 1, 17, Terrain.EMPTY );   // 右竖走廊 x=22, y=2..18
		Painter.fill( this, 12, 6, 11, 1, Terrain.EMPTY );   // 上横走廊 y=6, x=12..22
		Painter.fill( this, 12, 16, 11, 1, Terrain.EMPTY );  // 下横走廊 y=16, x=12..22

		//四角房间（5×4 地板）+ 5 格加长连廊（★使入口与竞技场保持 ≥6 格距离）
		Painter.fill( this, 2, 2, 5, 4, Terrain.EMPTY );     // 左上房
		Painter.fill( this, 7, 4, 5, 1, Terrain.EMPTY );     // 左上连廊
		Painter.fill( this, 28, 2, 5, 4, Terrain.EMPTY );    // 右上房
		Painter.fill( this, 23, 4, 5, 1, Terrain.EMPTY );    // 右上连廊
		Painter.fill( this, 2, 15, 5, 4, Terrain.EMPTY );    // 左下房
		Painter.fill( this, 7, 17, 5, 1, Terrain.EMPTY );    // 左下连廊
		Painter.fill( this, 28, 15, 5, 4, Terrain.EMPTY );   // 右下房
		Painter.fill( this, 23, 17, 5, 1, Terrain.EMPTY );   // 右下连廊

		//顶部中央：2 格冰水 + 凹室（(16,2) 为向下楼梯）+ 2 格封闭墙（BOSS 死后打开）+ 下接通道
		Painter.fill( this, 16, 1, 2, 1, Terrain.WATER );
		Painter.fill( this, 16, 2, 2, 1, Terrain.EMPTY );
		Painter.fill( this, 16, 4, 2, 2, Terrain.EMPTY );
		//((16,3)/(17,3) 保持 WALL = 封闭墙)

		//鼠王房（隐藏房：暗门进入）
		buildRatKingRoom();

		//四角随机入口：独立随机流（同种子可复现），四角候选取 1 个，其余三房留空
		Random.pushGenerator( Dungeon.seedForDepth( 1, 0 ) + ENTRANCE_SEED_OFFSET );
		int entranceCell = ENTRANCE_CANDIDATES[ Random.Int( ENTRANCE_CANDIDATES.length ) ];
		Random.popGenerator();

		Painter.set( this, entranceCell, Terrain.ENTRANCE );
		transitions.add( new LevelTransition( this, entranceCell, LevelTransition.Type.REGULAR_ENTRANCE ) );

		//出口 = 顶部凹室：封印期间是 LOCKED_EXIT（SOLID：英雄无法提前下楼），
		//BOSS 被击败/驯服后由 onBossDefeated() 改成 Terrain.EXIT。
		//主线固定 (depth 6, branch 0)；试炼之地走连续路线（当前层 +1、branch 8），
		//否则试炼第 3 层会直接跳到第 6 层（2026-12-02 修复）。
		int exitDepth = 6;
		int exitBranch = 0;
		if (com.shatteredpixel.shatteredpixeldungeon.TrialMode.active){
			exitDepth = Math.min(Dungeon.depth + 1,
					com.shatteredpixel.shatteredpixeldungeon.TrialMode.FINAL_FLOOR);
			exitBranch = com.shatteredpixel.shatteredpixeldungeon.TrialMode.TRIAL_BRANCH;
		}
		Painter.set( this, alcoveCell, Terrain.LOCKED_EXIT );
		transitions.add( new LevelTransition( this, alcoveCell, LevelTransition.Type.REGULAR_EXIT,
				exitDepth, exitBranch, LevelTransition.Type.REGULAR_ENTRANCE ) );

		//★父类 SnowfieldLevel.build() 里会 `melted = new boolean[length()]`；本类覆写了 build() 且不走父类，
		//  必须自己补这一步：否则换层存档时父类 storeInBundle 会把 null 数组交给 Bundle.put → NPE 崩溃
		//  （崩溃日志：SnowfieldBossLevel.storeInBundle -> SnowfieldLevel.storeInBundle:95 -> Bundle.put:430）。
		//  同时它也是 terrainVisualOverride() 正常工作（EMPTY_SP 渲染为附雪木板）的前提。
		melted = new boolean[ length() ];

		//本层不吃房间池（手绘布局）：显式给出空房间列表，
		//避免 RegularLevel.storeInBundle 对 null 集合做遍历（存/读档时 NPE）
		rooms = new ArrayList<>();

		return true;
	}

	/**
	 * 手绘鼠王房（7×7 @ x=2..8, y=8..14）——逐项对照 levels/rooms/secret/RatKingRoom.paint 的写法，
	 * 但**不用房间管线**（本层是手绘关卡）：不 new Room、不依赖 builder，直接按坐标画。
	 * 差异说明：原版由构建器保证"暗门连向普通房间"，本层改为固定把暗门开在右墙中央 (8,11)，
	 * 并在门外补 (9..11,11) 一小段走廊接到左竖走廊 (12,11)。
	 */
	private void buildRatKingRoom() {

		int l = RAT_LEFT, t = RAT_TOP;
		int size = RAT_SIZE;

		//外围墙 → 内圈地板 → 3×3 核心（原版核心为 EMPTY_SP：踩上去有"地毯"质感）
		Painter.fill( this, l, t, size, size, Terrain.WALL );
		Painter.fill( this, l + 1, t + 1, size - 2, size - 2, Terrain.EMPTY );
		Painter.fill( this, l + 2, t + 2, size - 4, size - 4, Terrain.EMPTY_SP );

		//暗门（原版 Door.Type.HIDDEN 等价物：SECRET_DOOR，发现前表现为墙）
		//★必须用 Painter.set(this, ...)：静态的 Level.set(cell, terrain) 内部取 `Dungeon.level`，
		//  而 build() 阶段 Dungeon.level 仍为 null（关卡由 Level.create() 先建、后挂到 Dungeon），
		//  直接调用会 NPE 崩溃（实测：Painter.set(Painter.java:43) -> level 为 null）。
		Painter.set( this, RAT_DOOR, Terrain.SECRET_DOOR );
		//门外走廊：(9..11, 11) → 接左竖走廊 (12,11)
		Painter.fill( this, 9, 11, 3, 1, Terrain.EMPTY );

		//雕像：中心 ±2 的 8 格（照原版；与门距离 <2 的不放）
		int center = RAT_CENTER;
		int w = width();
		int[] statueCells = {
				center - 2 - 2 * w, center - 2 * w, center + 2 - 2 * w, center + 2,
				center + 2 + 2 * w, center + 2 * w, center - 2 + 2 * w, center - 2
		};
		for (int cell : statueCells) {
			if (cell < 0 || cell >= length()) continue;
			if (distance( RAT_DOOR, cell ) >= 2) {
				//同上：build 阶段只能用 Painter.set(this, ...)（静态 Level.set 依赖 Dungeon.level）
				Painter.set( this, cell, Terrain.CUSTOM_DECO );
			}
		}

		//装饰（原版同款：地毯铺内圈、房内装饰、雕像贴图、雕像悬挑）
		Carpet carpet = new Carpet();
		carpet.setRect( l + 2, t + 2, size - 4, size - 4 );
		customTiles.add( carpet );

		RatKingRoom.RatKingRoomDeco deco = new RatKingRoom.RatKingRoomDeco();
		deco.setRect( l + 1, t + 1, size - 2, size - 2 );
		customTiles.add( deco );

		RatKingRoom.RatKingStatues statues = new RatKingRoom.RatKingStatues();
		statues.setRect( l + 1, t, size - 2, size );
		customTerrain.add( statues );

		RatKingRoom.StatueOverhang overhang = new RatKingRoom.StatueOverhang();
		overhang.setRect( l + 1, t, size - 2, size );
		customWalls.add( overhang );

		//鼠王 NPC（照原版：直接放进 level.mobs）
		RatKing king = new RatKing();
		king.pos = center;
		mobs.add( king );

		//金币：内圈 5×5 地板（中心与门那格除外），照原版"每个房间格子一处 5~20 金币"
		for (int y = t + 1; y <= t + size - 2; y++) {
			for (int x = l + 1; x <= l + size - 2; x++) {
				int cell = x + y * w;
				if (cell == center || map[cell] != Terrain.EMPTY) continue;
				drop( new Gold( Random.IntRange( 5, 20 ) ), cell );
			}
		}
	}

	@Override
	protected void createMobs() {
		//留空：BOSS 由 addRespawner() 在进层时生成；鼠王已在 buildRatKingRoom() 里放进 mobs
	}

	@Override
	protected void createItems() {
		//不放额外物品（掉落由 BOSS 侧负责；鼠王房金币已在 buildRatKingRoom() 里放好）
	}

	// ==================================================================
	// 音乐（照原版第 5 层 SewerBossLevel 的口径）
	// ==================================================================

	/**
	 * BOSS 战**已开启**且尚未结束 → BOSS 战音乐；否则走雪原常规曲目。
	 * 用户口径（2026-10-18）：背景音乐改为"**BOSS 战开启时**"才播放 —— 不再随进层/封锁就切歌
	 * （封锁只表示"本层不能离开"，BOSS 还在冬眠时仍应播雪原常规曲目）。
	 * 唤醒点：BOSS 惊醒时调用 {@link #startBossMusic()}（会置位本判据 + 在渲染线程切歌）。
	 */
	@Override
	public void playLevelMusic() {
		if (bossFightStarted && !bossSlain) {
			Music.INSTANCE.play( Assets.Music.SEWERS_BOSS, true );
			return;
		}
		super.playLevelMusic();
	}

	// ==================================================================
	// 封锁（与 SewerBossLevel 同款：封层即取得"BOSS 挑战"勋章资格 + 切 BOSS 战音乐）
	// ==================================================================

	/**
	 * BOSS 战开启（**由 BOSS 在惊醒时调用**，不在进层时调用）：置位判据并在渲染线程切到 BOSS 战音乐。
	 * （切歌必须走渲染线程，照 SewerBossLevel.seal 的写法；幂等：已开启则直接返回。）
	 */
	public void startBossMusic() {
		if (bossFightStarted) return;
		bossFightStarted = true;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				Music.INSTANCE.play( Assets.Music.SEWERS_BOSS, true );
			}
		} );
	}

	@Override
	public void seal() {
		if (!locked) {
			super.seal();
			//与 SewerBossLevel.seal() / CavesBossLevel.seal() 一致：BOSS 战开始即标记勋章资格
			Statistics.qualifiedForBossChallengeBadge = true;
		}
	}

	@Override
	public void unseal() {
		if (locked) {
			super.unseal();
			//BOSS 战结束：淡出 BOSS 战音乐（回到本层或再次进层时由 playLevelMusic() 播雪原常规曲目）
			Game.runOnRenderThread( new Callback() {
				@Override
				public void call() {
					Music.INSTANCE.fadeOut( 5f, new Callback() {
						@Override
						public void call() {
							Music.INSTANCE.end();
						}
					} );
				}
			} );
		}
	}

	// ==================================================================
	// 进层 / 战况
	// ==================================================================

	/**
	 * 进层挂载点（Dungeon.switchLevel 每次把英雄放进新层后都会调用）：
	 * 1) 生成 BOSS 到 (17,11)（幂等：已生成过就不再刷）；
	 * 2) 封锁状态校正（幂等）：**未开战不封锁**；已开战/旧档异常才补封锁；
	 * 3) 给英雄挂"雪原严寒"（本层无护甲同样冻伤）；
	 * 4) **不返回 MobSpawner**：与 SewerBossLevel 一致，BOSS 层不刷常规杂兵。
	 */
	@Override
	public Actor addRespawner() {

		if (!bossSpawned) {
			SnowMountainBigfoot boss = new SnowMountainBigfoot();
			boss.pos = BOSS_CELL;
			GameScene.add( boss );
			//★必要补：换层走 InterlevelScene（此时 GameScene 已销毁、GameScene.scene 为 null），
			//  GameScene.add() 只会把单位记进 level.mobs，既不注册 Actor 也不建贴图 → BOSS 会站着不动。
			//  贴图稍后由 GameScene.create() 遍历 level.mobs 补建，这里只需补 Actor 注册；
			//  场景存活时（GameScene.add 已注册）Actor.add 是幂等空操作（all.contains 早退）。
			Actor.add( boss );
			bossSpawned = true;
		}

		//★2026-10-21 新设定：封锁只在"进入战斗状态"（BOSS 惊醒/发现玩家/被攻击）时开启，
		//  不再随进层提前封锁。这里只做进层/读档时的状态校正，真正的即时封锁由
		//  SnowMountainBigfoot.notice() / damage() 负责。
		syncSealState();

		//与该层父类一致：进层确保英雄挂上"雪原严寒"（本层同样有无护甲冻伤机制）。
		//此处必须自己挂，因为下面不再走 super.addRespawner()。
		if (Dungeon.hero != null && Dungeon.hero.buff( SnowfieldCold.class ) == null) {
			Buff.affect( Dungeon.hero, SnowfieldCold.class );
		}

		return null;
	}

	/**
	 * 进层/读档时的封锁状态校正（幂等）：
	 *  - BOSS 已击败/驯服 → 确保解除封锁；
	 *  - 已进入战斗状态（已置 bossFightStarted，或场上 BOSS 已脱离沉睡）→ 确保封锁；
	 *  - 尚未开战 → 解除封锁（兼容旧档"进层即封锁"的残留 locked）。
	 */
	private void syncSealState() {
		if (bossSlain) {
			if (locked) unseal();
			return;
		}
		if (bossFightStarted || isBossAwake()) {
			if (!locked) seal();
		} else {
			if (locked) unseal();
		}
	}

	/** 场上 BOSS 是否已脱离沉睡（旧档缺 bossFightStarted 键时用于判定"已开战"）。 */
	private boolean isBossAwake() {
		for (Mob m : mobs) {
			if (m instanceof SnowMountainBigfoot && m.isAlive() && m.state != m.SLEEPING) {
				return true;
			}
		}
		return false;
	}

	/**
	 * BOSS 被击败后的收尾（由 BOSS 侧调用）：打开 2 格封闭墙 → 凹室变楼梯 → 解除封锁。
	 * 幂等：重复调用（含读档后再调）只会补做尚未完成的部分。
	 */
	public void onBossDefeated() {
		bossSlain = true;

		//2 格封闭墙 → EMPTY_SP（雪原里渲染为附雪木板）：打通凹室与走廊 y=4..5 之间的通道
		for (int cell : sealedWalls) {
			if (map[cell] != Terrain.EMPTY_SP) {
				set( cell, Terrain.EMPTY_SP );
				GameScene.updateMap( cell );
			}
		}

		//凹室 → 楼梯（Terrain.EXIT 可通行，英雄踩上即触发 REGULAR_EXIT → 第 6 层）
		if (map[alcoveCell] != Terrain.EXIT) {
			set( alcoveCell, Terrain.EXIT );
			GameScene.updateMap( alcoveCell );
		}

		//墙被拆掉后重算"可发现性"（同 WarSideBossLevel.digWall 的写法：运行时改墙必跟一次 cleanWalls）
		cleanWalls();
		Dungeon.observe();

		unseal();
	}

	/** 驯服结局收尾：与击败同款（无掉落/无特殊演出由 BOSS 侧负责） */
	public void onBossTamed() {
		onBossDefeated();
	}

	/** BOSS 是否已被击败/驯服 */
	public boolean bossSlain() {
		return bossSlain;
	}

	// ==================================================================
	// 地形移速
	// ==================================================================

	/**
	 * 冰面移速：BOSS（雪山大脚怪）恒为 1f——不享受父类的冰面 1.5× 加速，
	 * 让它的冲撞/落石节奏与设计一致；其余单位走父类规则（water[] → 1.5f）。
	 */
	@Override
	public float terrainSpeedMultiplier( Char ch ) {
		if (ch instanceof SnowMountainBigfoot) {
			return 1f;
		}
		return super.terrainSpeedMultiplier( ch );
	}

	// ==================================================================
	// 存档持久化
	// ==================================================================

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BOSS_SPAWNED, bossSpawned );
		bundle.put( BOSS_SLAIN, bossSlain );
		bundle.put( BOSS_FIGHT_STARTED, bossFightStarted );
		bundle.put( SEALED_WALLS, sealedWalls );
		bundle.put( ALCOVE_CELL, alcoveCell );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );

		//旧档缺键 → 缺省值（未生成/未击败；封闭墙与凹室按地图常量兜底），写法照 SnowfieldLevel
		bossSpawned = bundle.contains( BOSS_SPAWNED ) && bundle.getBoolean( BOSS_SPAWNED );
		bossSlain   = bundle.contains( BOSS_SLAIN ) && bundle.getBoolean( BOSS_SLAIN );
		bossFightStarted = bundle.contains( BOSS_FIGHT_STARTED ) && bundle.getBoolean( BOSS_FIGHT_STARTED );
		if (bundle.contains( SEALED_WALLS )) {
			sealedWalls = bundle.getIntArray( SEALED_WALLS );
		}
		if (bundle.contains( ALCOVE_CELL )) {
			alcoveCell = bundle.getInt( ALCOVE_CELL );
		}
	}
}
