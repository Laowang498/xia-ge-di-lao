/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原（Snowfield）——下水道章节（1~4 层）的主题变体。
 *
 * 当 {@link Dungeon#snowfieldSewers()} 判定命中时，下水道整章以本类生成：
 *  - 仅改变地图元素（地形/墙体/水贴图 → 雪墙 + 冰面）、背景音乐、地形移速，其余全部沿用 {@link SewerLevel}；
 *  - 该层不出现草丛、木桶（region deco）、原食人鱼房（改为冰冻食人鱼雕像房）；
 *  - 在"原本会生成草丛的落点"中随机取 3~12 个作为冰块格（该层无草丛则不放置），并做连通性校验。
 *
 * 关键决策与依据见各方法注释。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SnowfieldCold;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Ghost;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.AquariumRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.FrozenPiranhaStatueRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.BrokenSnowmanRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.GardenRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.GiantIceRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SnowfieldLevel extends SewerLevel {

	/**
	 * 本层冰块落点（generate 期由 build() 记录，createMobs() 校验后放置）。
	 * 存为 int[] 而非 List：随关卡对象走、不需要额外存档字段（关卡按类名反射自然兼容旧档）。
	 */
	private int[] iceBlockCells = new int[0];

	//===== 冰块·冰冻的肉 每层上限（2026-10-17 需求） =====

	/** 每层"携带冰冻的肉的冰块"数量上限（仅统计随机掉落的冰块；事件房强制携带的不计入）。 */
	public static final int FROZEN_MEAT_BLOCKS_PER_FLOOR = 2;

	/** 本层已经确定携带冰冻的肉的冰块数量（生成期累计）。 */
	private int frozenMeatBlocks = 0;

	private static final String FROZEN_MEAT_BLOCKS = "frozen_meat_blocks";

	/**
	 * 尝试为本层"认领"一个携带冰冻的肉的冰块名额（供 {@link IceBlock#determineContent} 调用）。
	 *
	 * @param lvl 目标层（生成期由 IceBlock.spawnOn 传入本层实例；旧档兜底 roll 时传 Dungeon.level）
	 * @return true = 还有名额（已 +1，该冰块可携带冰冻的肉）；false = 本层已达上限（该冰块改走露水/种子判定）
	 * 说明：非雪原层（理论上不会出现冰块）不限制，返回 true。
	 */
	public static boolean claimFrozenMeatBlock( Level lvl ) {
		if (!(lvl instanceof SnowfieldLevel)) {
			return true;
		}
		SnowfieldLevel lv = (SnowfieldLevel) lvl;
		if (lv.frozenMeatBlocks >= FROZEN_MEAT_BLOCKS_PER_FLOOR) {
			return false;
		}
		lv.frozenMeatBlocks++;
		return true;
	}

	/** 重新生成本层时计数归零（reset 会重新 createMobs → 重新放置冰块）。 */
	@Override
	public void reset() {
		frozenMeatBlocks = 0;
		melted = null;
		giantIceTurnsLeft = -1;
		giantIceFrozen = false;
		lastIceTickNow = -1f;
		super.reset();
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FROZEN_MEAT_BLOCKS, frozenMeatBlocks );
		//null 保护：Bundle.put(boolean[]) 内部直接取数组长度，传 null 会 NPE。
		//子类若覆写 build() 而没初始化 melted（如雪原BOSS层），这里也必须能安全存档。
		if (melted != null) {
			bundle.put( MELTED, melted );
		}
		bundle.put( ICE_TURNS_LEFT, giantIceTurnsLeft );
		bundle.put( ICE_FROZEN, giantIceFrozen );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		//旧档缺该键：保持 0（兼容）
		if (bundle.contains( FROZEN_MEAT_BLOCKS )) {
			frozenMeatBlocks = bundle.getInt( FROZEN_MEAT_BLOCKS );
		}
		//融雪标记：旧档缺键 → 保持 null（terrainVisualOverride 会按"未融雪"兜底，且 build 时重建）
		if (bundle.contains( MELTED )) {
			melted = bundle.getBooleanArray( MELTED );
		}
		//巨冰冻结计时：旧档缺键 → 未开始（-1）/ 未冻住
		if (bundle.contains( ICE_TURNS_LEFT )) {
			giantIceTurnsLeft = bundle.getInt( ICE_TURNS_LEFT );
		}
		if (bundle.contains( ICE_FROZEN )) {
			giantIceFrozen = bundle.getBoolean( ICE_FROZEN );
		}
	}

	//===== 地面融雪（EMPTY_SP：附雪木板 → 被火焰/爆炸烧化后变回普通木板） =====

	/** 逐格"是否已融雪"标记；只有 EMPTY_SP 有意义。随存档持久化。
	 *  2026-10-18：由 private 放宽为 protected —— 子类 {@link SnowfieldBossLevel} 覆写 build() 不走父类，
	 *  必须自行初始化本字段（否则存档写入 null 数组时 Bundle.put 抛 NPE，见 BUG 记忆）。 */
	protected boolean[] melted;

	private static final String MELTED = "melted";

	/**
	 * 地形外观覆写：雪原层里 EMPTY_SP 默认画"附雪木板"，融雪后切回"普通木板"。
	 *
	 * 走 {@link Level#terrainVisualOverride} 钩子（默认 -1 = 原逻辑），
	 * **不新增 Terrain、不触碰存档语义**，两个外观共用同一个 {@link Terrain#EMPTY_SP}。
	 * 仅在"未初始化/越界"时兜底返回覆雪槽位（正常流程下 melted 已由 build() 分配）。
	 */
	@Override
	public int terrainVisualOverride( int pos, int tile ) {
		if (tile != Terrain.EMPTY_SP) {
			return -1;
		}
		if (melted == null || pos < 0 || pos >= melted.length) {
			return DungeonTileSheet.FLOOR_SP;
		}
		return DungeonTileSheet.getVisualWithAlts(
				melted[pos] ? DungeonTileSheet.FLOOR_SP_PLAIN : DungeonTileSheet.FLOOR_SP, pos );
	}

	/**
	 * 融雪入口（供 Fire.burn / Bomb.explode 调用，任意层/任意坐标安全）。
	 * 只有"雪原层的、尚未融雪的 EMPTY_SP"才生效；幂等。
	 */
	public static void meltAt( int pos ) {
		if (Dungeon.level instanceof SnowfieldLevel) {
			((SnowfieldLevel) Dungeon.level).meltCell( pos );
		}
	}

	private void meltCell( int pos ) {
		if (melted == null || pos < 0 || pos >= melted.length) return;
		if (melted[pos]) return;
		if (map == null || pos >= map.length || map[pos] != Terrain.EMPTY_SP) return;
		melted[pos] = true;
		GameScene.updateMap( pos );      // 立即重绘该格（钩子会在重绘时取到"普通木板"槽位）
	}

	//===== 巨冰房：整章一次的 20% 独立种子判定 + 巨冰冻结计时 =====

	/**
	 * 巨冰房出现判定的独立种子偏移。
	 * 先例：Dungeon.SNOWFIELD_SEED_OFFSET=660660L、RuinedCityLevel.SIEGE_PASSAGE_SEED_OFFSET=510061L。
	 * 独立生成器（push/pop）保证不污染该层其他随机流，且同种子结果可复现（无需在存档里记"哪一层"）。
	 */
	private static final long GIANT_ICE_SEED_OFFSET = 771771L;

	/**
	 * 「残破的雪人」事件房出现判定的独立种子偏移（与巨冰房同姿势，互不干扰）。
	 * 首次（全局未出现过，见 MetaProgress.snowmanEventSeen）= 100%，此后 = 20%；整章只落在 1~4 中的某一层。
	 */
	private static final long SNOWMAN_SEED_OFFSET = 882882L;

	/** 「奇怪的雪蛋」出现判定的独立种子偏移：仅本局存在雪人事件房时，整局 5% 一次。 */
	private static final long SNOW_EGG_SEED_OFFSET = 993993L;

	/** 冻结倒计时总长（回合）。 */
	public static final int GIANT_ICE_FREEZE_TURNS = 30;

	/** 剩余回合；-1 = 尚未开始（首次受击才开始）。 */
	private int giantIceTurnsLeft = -1;

	/** 是否已彻底冻住（免疫非火焰/爆炸伤害）。 */
	private boolean giantIceFrozen = false;

	/** 同帧去重：16 格每回合各调用一次，只让第一格推进计时（瞬态，不入存档）。 */
	private float lastIceTickNow = -1f;

	private static final String ICE_TURNS_LEFT = "giant_ice_turns_left";
	private static final String ICE_FROZEN     = "giant_ice_frozen";

	/**
	 * 巨冰房是否出现于该层：进第 1 层时按独立种子掷一次 20%，命中则随机安排在 1~4 的某一层
	 * （"整个冰原地区一个"）。
	 */
	public static boolean giantIceSpawnsOn( int depth ) {
		if (depth < 1 || depth > 4) return false;
		Random.pushGenerator( Dungeon.seedForDepth( 1, 0 ) + GIANT_ICE_SEED_OFFSET );
		boolean hit = Random.Float() < 0.20f;
		int target = hit ? Random.IntRange( 1, 4 ) : 0;
		Random.popGenerator();
		return hit && target == depth;
	}

	/**
	 * 「残破的雪人」事件房是否出现于该层：与巨冰房同一套姿势（独立种子 + 整章一次）。
	 * 全局首次（MetaProgress.snowmanEventSeen == false）必中 100%，此后 20%；
	 * 命中则随机安排在 1~4 的某一层，同一章至多返回 true 一次。
	 */
	public static boolean snowmanSpawnsOn( int depth ) {
		if (depth < 1 || depth > 4) return false;
		Random.pushGenerator( Dungeon.seedForDepth( 1, 0 ) + SNOWMAN_SEED_OFFSET );
		boolean hit = !MetaProgress.snowmanEventSeen() || Random.Float() < 0.20f;
		int target = hit ? Random.IntRange( 1, 4 ) : 0;
		Random.popGenerator();
		return hit && target == depth;
	}

	/**
	 * 本局是否会生成「残破的雪人」事件房（开新局时由 Dungeon.rollSnowfieldForNewRun 预演一次）。
	 * 供雪蛋刷新判定，避免在事件房 paint 置位 MetaProgress 后再调用 snowmanSpawnsOn 得到不同结果。
	 */
	public static boolean snowmanEventWillOccurThisRun() {
		for (int d = 1; d <= 4; d++) {
			if (snowmanSpawnsOn( d )) return true;
		}
		return false;
	}

	/**
	 * 「奇怪的雪蛋」是否出现于该层（中立生物，整局至多 1 只）：
	 *  - 必须存在「残破的雪人」事件房（本局 1~4 层任意一层命中 snowmanSpawnsOn 即可）；
	 *  - 独立种子流整局掷一次 5%，命中后随机选 1~4 中的某一层作为雪蛋所在层。
	 * 与雪人房不要求同层。观察者 模式由雪原层本身不生成来隔离。
	 */
	public static boolean snowEggSpawnsOn( int depth ) {
		if (depth < 1 || depth > 4) return false;
		if (!Dungeon.snowmanEventThisRun) return false;

		Random.pushGenerator( Dungeon.seedForDepth( 1, 0 ) + SNOW_EGG_SEED_OFFSET );
		boolean hit = Random.Float() < 0.05f;
		int target = hit ? Random.IntRange( 1, 4 ) : 0;
		Random.popGenerator();
		return hit && target == depth;
	}

	/** 首次受击开始 30 回合倒计时（幂等：已开始则不重置）。 */
	public static void startGiantIceCountdown() {
		if (Dungeon.level instanceof SnowfieldLevel) {
			((SnowfieldLevel) Dungeon.level).beginIceCountdownIfNeeded();
		}
	}

	private void beginIceCountdownIfNeeded() {
		if (giantIceTurnsLeft < 0) {
			giantIceTurnsLeft = GIANT_ICE_FREEZE_TURNS;
		}
	}

	/** 是否已彻底冻住（非雪原层恒 false）。 */
	public static boolean giantIceFrozen() {
		return Dungeon.level instanceof SnowfieldLevel
				&& ((SnowfieldLevel) Dungeon.level).giantIceFrozen;
	}

	/** 每回合推进计时；16 格共用一个计时器，用 Actor.now() 做同帧去重。 */
	public static void tickGiantIceTicker() {
		if (Dungeon.level instanceof SnowfieldLevel) {
			((SnowfieldLevel) Dungeon.level).tickIceTicker();
		}
	}

	private void tickIceTicker() {
		if (lastIceTickNow == Actor.now()) return;     // 本回合已由另一格推进过
		lastIceTickNow = Actor.now();

		if (giantIceFrozen || giantIceTurnsLeft < 0) return;

		giantIceTurnsLeft--;
		if (giantIceTurnsLeft <= 0) {
			giantIceTurnsLeft = 0;
			giantIceFrozen = true;
			GLog.w( Messages.get( SnowfieldLevel.class, "giant_ice_frozen" ) );
		}
	}

	//===== 贴图 =====

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_SNOWFIELD;
	}

	@Override
	public String waterTex() {
		//该地图无水，水位置视觉显示为冰
		return Assets.Environment.WATER_SNOWFIELD;
	}

	//===== 音乐 =====

	@Override
	public void playLevelMusic() {
		//结构与 SewerLevel.playLevelMusic() 一致（任务/升天仍播 SEWERS_TENSE / THEME_FINALE），否则播雪原曲目
		//2026-11-16 无尽模式：护符是旧循环留下的通关标记，新循环不套用升天音乐
		boolean ascendedMusic = Statistics.amuletObtained && !Dungeon.endless;
		if (Ghost.Quest.active() || ascendedMusic) {
			if (ascendedMusic && Dungeon.depth == 1) {
				Music.INSTANCE.play( Assets.Music.THEME_FINALE, true );
			} else {
				Music.INSTANCE.play( Assets.Music.SEWERS_TENSE, true );
			}
		} else {
			Music.INSTANCE.playTracks( new String[]{ Assets.Music.SNOWFIELD_1 }, new float[]{ 1f }, false );
		}
	}

	//===== 地形移速（冰面加速） =====

	/**
	 * 冰面（water[pos]，视觉为冰）×1.5（即移动耗时 ÷1.5 = 移动快 50%）。
	 * 排除飞行/漂浮单位（{@link Char#flying}）；空关卡/越界坐标 → 中性 1f（兜底，避免 NPE/越界）。
	 */
	@Override
	public float terrainSpeedMultiplier( Char ch ) {
		if (ch == null || water == null) return 1f;
		int p = ch.pos;
		if (p < 0 || p >= length()) return 1f;
		if (ch.flying) return 1f;
		return water[p] ? 1.5f : 1f;
	}

	//===== 文案 =====

	@Override
	public String tileName( int tile ) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(SnowfieldLevel.class, "water_name");
			case Terrain.HIGH_GRASS:
				return Messages.get(SnowfieldLevel.class, "high_grass_name");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(SnowfieldLevel.class, "region_deco_name");
			default:
				return super.tileName( tile );
		}
	}

	@Override
	public String tileDesc( int tile ) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(SnowfieldLevel.class, "water_desc");
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
				return Messages.get(SnowfieldLevel.class, "entrance_desc");
			case Terrain.EXIT:
				return Messages.get(SnowfieldLevel.class, "exit_desc");
			case Terrain.WALL_DECO:
			case Terrain.EMPTY_DECO:
				return Messages.get(SnowfieldLevel.class, "deco_desc");
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
				return Messages.get(SnowfieldLevel.class, "statue_desc");
			case Terrain.BOOKSHELF:
				return Messages.get(SnowfieldLevel.class, "bookshelf_desc");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(SnowfieldLevel.class, "region_deco_desc");
			default:
				return super.tileDesc( tile );
		}
	}

	//===== 生成后处理（无草丛、无木桶、记录冰块落点） =====

	/**
	 * 后处理 map（在 painter 成功返回后）：
	 *
	 * 1) 无木桶：下水道的 REGION_DECO/REGION_DECO_ALT 并非由 painter 参数控制，而是由
	 *    RegionDeco* 入口/出口房间在 paint 时写入（依据：levels/rooms/standard/RegionDecoPatchRoom.java:72
	 *    fillPatch(level, Terrain.REGION_DECO)；这类房间由 EntranceRoom.createEntrance()/ExitRoom.createExit()
	 *    在各自 rooms/chances 池里挑出，见 EntranceRoom.java:145-195）。RegularPainter 没有任何"关木桶"参数。
	 *    故采用最小改动：后处理把这两类地形全部改成 EMPTY（两者 Terrain.flags 都是 SOLID，改成 EMPTY 只增加可通行空地，
	 *    不会破坏 RegionDecoPatchRoom.ensurePath() 已有的连通保证）。
	 *
	 * 2) 无草丛 + 记录冰块落点：保留 painter() 里原草的密度参数（用"原本会生成草丛的落点"决定冰块位置），
	 *    扫描 HIGH_GRASS/GRASS → 收集候选 → 随机取 min(候选数, 3~12) → 把**全部**草丛格改成 EMPTY（整层无草）。
	 *    该层若候选为 0 则不记录任何冰块格（= 该层不放冰块）。
	 */
	@Override
	protected boolean build() {
		if (!super.build()) {
			return false;
		}

		//0) 融雪标记初始化（本层全部 EMPTY_SP 默认"未融雪" → 渲染为附雪木板）
		melted = new boolean[length()];

		//1) 无木桶
		for (int i = 0; i < length(); i++) {
			if (map[i] == Terrain.REGION_DECO || map[i] == Terrain.REGION_DECO_ALT) {
				map[i] = Terrain.EMPTY;
			}
		}

		//2) 收集草丛落点 → 整层清除草丛 → 随机选冰块格
		ArrayList<Integer> grassCells = new ArrayList<>();
		for (int i = 0; i < length(); i++) {
			if (map[i] == Terrain.HIGH_GRASS || map[i] == Terrain.GRASS) {
				grassCells.add( i );
			}
		}
		for (int i : grassCells) {
			map[i] = Terrain.EMPTY;   //整层无草
		}

		if (grassCells.isEmpty()) {
			iceBlockCells = new int[0];
			return true;
		}

		//冰块数量：基础 3~12；雪原第 4 层（下水道章节末层）额外 +2（2026-10-24 需求）。
		//仍以草丛候选数为上限，多出的名额在本就候选不足时自然少放（连通性校验在 createMobs 兜底）。
		int want = Math.min( grassCells.size(), Random.IntRange( 3, 12 ) + (Dungeon.depth == 4 ? 2 : 0) );
		Random.shuffle( grassCells );
		int[] chosen = new int[want];
		for (int i = 0; i < want; i++) {
			chosen[i] = grassCells.get( i );
		}
		iceBlockCells = chosen;
		return true;
	}

	/**
	 * 生成期放置冰块：先把记录在案的冰块格做**连通性校验**（不合格跳过），再放置。
	 * 其余照 super（含悲伤幽灵任务与初始刷怪）。
	 *
	 * 校验时机说明：build() 阶段 passable/solid 尚未重建（Level.java:1299-1300 注释），
	 * 故把校验放到 buildFlagMaps() 之后的 createMobs() 里，此时 passable/solid/entrance 均可用。
	 */
	@Override
	protected void createMobs() {
		super.createMobs();

		//雪原第 2 层保底（2026-10-24 需求）：必定刷 1 瓶治疗药水 + 某个宝箱必定装有 2 阶随机无诅咒护甲
		if (Dungeon.depth == 2) {
			applyDepth2Guarantees();
		}

		if (iceBlockCells == null || iceBlockCells.length == 0) {
			return;
		}

		ArrayList<Integer> valid = new ArrayList<>();
		for (int cell : iceBlockCells) {
			if (cell < 0 || cell >= length()) continue;
			if (!passable[cell] || solid[cell]) continue;
			if (findMob( cell ) != null) continue;
			if (traps.get( cell ) != null || plants.get( cell ) != null || heaps.get( cell ) != null) continue;
			if (cell == entrance() || cell == exit()) continue;
			if (IceBlock.wouldDisconnect( this, cell, valid )) continue;   //会断路 → 跳过
			valid.add( cell );
		}

		int[] arr = new int[valid.size()];
		for (int i = 0; i < arr.length; i++) {
			arr[i] = valid.get( i );
		}
		IceBlock.spawnOn( this, arr );
	}

	//===== 雪原第 2 层保底（2026-10-24 需求） =====

	/**
	 * 第 2 层生成期保底：
	 *  1) 地面随机空格必定刷出 1 瓶治疗药水（直接落地面，非容器）；
	 *  2) 本层某一个"真宝箱"（未被拟怪替换、type 仍为 {@link Heap.Type#CHEST}）中必定放入
	 *     1 件 2 阶随机无诅咒护甲；若本层一个宝箱都没有，则在随机空格自造一个宝箱装入该护甲。
	 *
	 * 护甲口径：{@link Generator#randomTierArmor(int)}，tierIdx 1 = 2 阶（皮甲档）——
	 * 与观察者模式 6 层保底的索引口径一致（tierIdx 0..4 = 1..5 阶）；该 API 产出
	 * 不诅咒（cursed=false）、0 级、已鉴定并掷词条的护甲，满足"随机无诅咒"。
	 *
	 * 时机依据：super.createMobs() 内已完成常规掉落与"宝箱→拟怪"替换（RegularLevel.java:690-751，
	 * 被替换者已变成拟怪 mob，幸存的 Type.CHEST 即真宝箱），故本方法紧随其后调用；
	 * 冰块放置在更后面且会跳过已有 heap 的格子，不会与本保底争夺落点。
	 * 独立随机流写法照抄观察者模式 6 层保底（RegularLevel.java:1141-1174）。
	 */
	private void applyDepth2Guarantees() {
		Random.pushGenerator( Random.Long() );

			//1) 必定 1 瓶治疗药水（randomDropCell：标准房间随机空格，避开出口/已有物品/怪/毁物陷阱）
			int potionCell = randomDropCell();
			if (potionCell != -1) {
				drop( new PotionOfHealing(), potionCell );
			}

			//2) 必定 1 件 2 阶随机无诅咒护甲装入真宝箱；无宝箱才自造一个
			ArrayList<Heap> chests = new ArrayList<>();
			for (Heap h : heaps.valueList()) {
				if (h.type == Heap.Type.CHEST) {
					chests.add( h );
				}
			}

			Armor armor = Generator.randomTierArmor( 1 );   //tierIdx 1 = 2 阶（皮甲档），无诅咒

			if (!chests.isEmpty()) {
				chests.get( Random.Int( chests.size() ) ).items.add( armor );
			} else {
				int cell = randomDropCell();
				if (cell != -1) {
					drop( armor, cell ).type = Heap.Type.CHEST;
				}
				//randomDropCell 返回 -1 = 本层已无合法落点（极罕见）；此时放弃该保底，不影响生成本身
			}

		Random.popGenerator();
	}

	//===== 环境效果：雪原严寒（无护甲 → 冻伤 → 冰冻） =====

	/**
	 * 进层时确保英雄挂上"雪原严寒"（{@link SnowfieldCold}）。
	 *
	 * 挂载点依据：Dungeon.switchLevel() 每次把英雄放进新层后都会调用 `level.addRespawner()`
	 * （Dungeon.java:940 Actor.init() 之后、:948 `level.addRespawner()`），此刻英雄已在 Actor 队列里，
	 * 新挂的 Buff 才会被 Actor 引擎接管并按时推进；先例：WarSideBossLevel.addRespawner()
	 * （levels/WarSideBossLevel.java:258，"进层挂演出 Buff"）。
	 *
	 * 只在该 Buff 缺失时才挂：读档时它随英雄存档保留（避免重复挂表），而离开雪原层后由
	 * SnowfieldCold.act() 的"异层自检"自动 detach → 再次进入本层即等价于重置（同 记忆179 范式）。
	 */
	@Override
	public Actor addRespawner() {
		if (Dungeon.hero != null && Dungeon.hero.buff( SnowfieldCold.class ) == null) {
			Buff.affect( Dungeon.hero, SnowfieldCold.class );
		}
		return super.addRespawner();
	}

	/**
	 * 兜底自愈：英雄在本层内时若严寒表缺失（异常摘除 / 特殊换层路径），走格时立即补挂，
	 * 避免"人在雪原却不冻伤"的状态丢失。写法与先例 WarSideBossLevel.occupyCell() 一致。
	 */
	@Override
	public void occupyCell( Char ch ) {
		if (ch == Dungeon.hero && Dungeon.hero.buff( SnowfieldCold.class ) == null) {
			Buff.affect( Dungeon.hero, SnowfieldCold.class );
		}
		super.occupyCell( ch );
	}

	//===== 房间替换：1:1 用冰冻食人鱼雕像房取代原食人鱼房 =====

	/**
	 * 把 AquariumRoom 1:1 替换为 FrozenPiranhaStatueRoom（权重不变）。
	 *
	 * 做法与依据：AquariumRoom 由 {@link com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom#createRoom()}
	 * 在其 rooms/chances 池里按权重挑出（StandardRoom.java:158 与 chances 数组），实例已在 super.initRooms() 里生成；
	 * 这里在 super.initRooms() 返回后遍历列表，把每个 AquariumRoom 实例就地换成 FrozenPiranhaStatueRoom，
	 * 并**复制原实例的 sizeCat**（房间尺寸档位），使替换不改变房间尺寸规格（其余属性 neighbours/connected 在 build() 里会清空重建）。
	 * 参考写法：RuinedCityLevel.initRooms()（levels/RuinedCityLevel.java:78-85，"super 后修改列表"）。
	 */
	@Override
	protected ArrayList<Room> initRooms() {
		ArrayList<Room> initRooms = super.initRooms();
		for (int i = 0; i < initRooms.size(); i++) {
			Room r = initRooms.get( i );
			if (r instanceof AquariumRoom) {
				FrozenPiranhaStatueRoom replacement = new FrozenPiranhaStatueRoom();
				replacement.sizeCat = ((AquariumRoom) r).sizeCat;   //保留原尺寸档位
				initRooms.set( i, replacement );
			}
		}

		//巨冰房：整章一次（20% 独立种子判定，见 giantIceSpawnsOn），命中则追加一个 8×8 上锁特殊房。
		//接入姿势与 MuscleGuardRoom 完全一致（RegularLevel.initRooms 也是"super 后追加"）。
		if (giantIceSpawnsOn( Dungeon.depth )) {
			initRooms.add( new GiantIceRoom() );
		}

		//「残破的雪人」事件房：1:1 取代静谧花园房（GardenRoom），雪原 1~4 层不再出现花园房。
		//口径（玩家已确认）：未命中雪人房的章节，会少一个原花园房、不补位。
		for (int i = initRooms.size() - 1; i >= 0; i--) {
			if (initRooms.get( i ) instanceof GardenRoom) {
				initRooms.remove( i );
			}
		}
		if (snowmanSpawnsOn( Dungeon.depth )) {
			initRooms.add( new BrokenSnowmanRoom() );
		}
		return initRooms;
	}
}
