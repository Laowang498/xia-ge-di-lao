/*
 * 推箱子事件房（2026-11-21 玩家口径）：
 * - 每个合格楼层 3% 判定，本存档最多出现 1 次；
 * - 独立事件房，不进入特殊房/钥匙房池，门不锁；
 * - 9×9 外框（7×7 内部）为主，空间不足回退 7×7（5×5 内部）；
 * - 手工布局库 + 随机水平/垂直镜像，全部布局预验证可解；
 * - 把羊推到金色标记地块：全部占满后羊逐只淡出（羊叫 + 羊毛粒子），
 *   房间中心生成普通宝箱，10% 额外获得羊群符石（复用 StoneOfFlock）。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SokobanSheep;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfFlock;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTerrainTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class SokobanRoom extends SpecialRoom {

	/** 每个合格楼层出现概率 */
	private static final float SPAWN_CHANCE = 0.03f;
	/** 普通宝箱额外出现羊群符石的概率 */
	private static final float FLOCK_STONE_CHANCE = 0.10f;

	/** 7×7 内部布局：'#' 内部墙，'.' 地板，'S' 羊，'T' 目标。中心格保持地板。 */
	private static final String[][] LAYOUTS_7 = {
			{
					".......",
					".T...T.",
					".......",
					".S...S.",
					"...S...",
					"...T...",
					"......."
			},
			{
					".......",
					"..T.T..",
					".......",
					".S...S.",
					"...S...",
					"...T...",
					"......."
			},
			{
					".......",
					"...T...",
					".......",
					".......",
					".S.S.S.",
					".T...T.",
					"......."
			},
			{
					".......",
					".T...T.",
					"..#.#..",
					".......",
					".S...S.",
					"...S...",
					"...T..."
			}
	};

	/** 5×5 内部布局（空间不足回退） */
	private static final String[][] LAYOUTS_5 = {
			{
					".....",
					".T.T.",
					".....",
					".S.S.",
					"....."
			},
			{
					".....",
					".T..T",
					".....",
					".S..S",
					"....."
			}
	};

	private int layoutId;
	private boolean mirrorH;
	private boolean mirrorV;

	/** 目标格绝对坐标 */
	private int[] targets = new int[0];
	/** 目标位掩码：第 i 位 = targets[i] 已被羊占据 */
	private int filledMask = 0;
	private boolean solved = false;
	private boolean chestSpawned = false;

	/**
	 * 宝箱奖品：必须在 paint() 阶段领取。
	 * createItems() 之后 itemsToSpawn 已被消费完，解谜时再 findPrizeItem() 只会拿到 null。
	 */
	private Item prize = null;

	/** 入口门内侧的必经格（羊停在这里会堵住玩家进出；-1 = 无法判定）。 */
	private int doorInnerCell = -1;

	/** 当前场景的目标标记（仅表现层，不存档） */
	private transient final ArrayList<Image> markerImages = new ArrayList<>();
	private transient Group markerGroup = null;

	/** 独立事件房：每个存档最多 1 次；不进入特殊房/钥匙房池。 */
	public static boolean shouldSpawn() {
		if (Dungeon.branch != 0) return false;
		if (Dungeon.bossLevel(Dungeon.depth) || Dungeon.shopOnLevel()) return false;
		//只在前 25 层普通层出现（最终之地/最终 BOSS 层不参与）
		if (Dungeon.depth < 1 || Dungeon.depth > 25) return false;
		if (SpecialRoom.sokobanEventUsed()) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode.active) return false;
		return Random.Float() < SPAWN_CHANCE;
	}

	@Override
	public int minWidth() { return 7; }
	@Override
	public int maxWidth() { return 9; }
	@Override
	public int minHeight() { return 7; }
	@Override
	public int maxHeight() { return 9; }

	@Override
	public boolean setSize() {
		return forceSize(9, 9);
	}

	@Override
	public boolean setSizeWithLimit(int w, int h) {
		if (w >= 9 && h >= 9) return forceSize(9, 9);
		if (w >= 7 && h >= 7) return forceSize(7, 7);
		return false;
	}

	@Override
	public void paint(Level level) {
		//真正落位时才置位，避免“已创建但最终没放下”白吃一次机会
		SpecialRoom.markSokobanEventUsed();

		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);

		Door entrance = entrance();
		//入口门内侧的必经格：羊停在这里会挡住玩家进出。
		//Room.connected 读档后不保留，所以这里算好绝对坐标并写入存档。
		doorInnerCell = -1;
		if (entrance != null) {
			entrance.set(Door.Type.REGULAR);
			doorInnerCell = innerCellBeside(level, entrance);
		}

		//Room.width()/height() 是“右/下边界 - 左/上边界”（不含 +1），
		//因此 9×9 外框 → width()=8 → 内部可走格 = 8 - 1 = 7。
		int inner = Math.min(width(), height()) - 1;
		boolean large = inner >= 7;
		int actualInner = large ? 7 : 5;
		String[][] pool = large ? LAYOUTS_7 : LAYOUTS_5;

		layoutId = Random.Int(pool.length);
		mirrorH = Random.Int(2) == 0;
		mirrorV = Random.Int(2) == 0;

		String[] layout = pool[layoutId];

		int targetCount = 0;
		for (String row : layout) {
			for (int i = 0; i < row.length(); i++) {
				if (row.charAt(i) == 'T') targetCount++;
			}
		}
		targets = new int[targetCount];
		int targetIndex = 0;

		for (int ly = 0; ly < actualInner; ly++) {
			for (int lx = 0; lx < actualInner; lx++) {
				int sx = mirrorH ? actualInner - 1 - lx : lx;
				int sy = mirrorV ? actualInner - 1 - ly : ly;
				char ch = layout[sy].charAt(sx);

				int cell = level.pointToCell(new Point(left + 1 + lx, top + 1 + ly));

				if (ch == '#') {
					Painter.set(level, cell, Terrain.WALL);
				} else if (ch == 'T') {
					targets[targetIndex++] = cell;
				} else if (ch == 'S') {
					SokobanSheep sheep = new SokobanSheep();
					sheep.pos = cell;
					level.mobs.add(sheep);
				}
			}
		}

		filledMask = 0;
		solved = false;
		chestSpawned = false;

		//宝箱奖品在 paint 阶段领取：此时 itemsToSpawn 还没被 createItems() 消费，
		//解谜发生在之后，届时 findPrizeItem() 已经取不到任何东西（只会退化成金币）。
		prize = level.findPrizeItem();
	}

	/** 门内侧正交相邻的内部格（-1 = 无法判定）。 */
	private int innerCellBeside(Level level, Door door) {
		int x = door.x;
		int y = door.y;
		if (y <= top) {
			y = top + 1;
		} else if (y >= bottom) {
			y = bottom - 1;
		} else if (x <= left) {
			x = left + 1;
		} else if (x >= right) {
			x = right - 1;
		} else {
			return -1;
		}
		return level.pointToCell(new Point(x, y));
	}

	private boolean isTarget(int cell) {
		for (int target : targets) {
			if (target == cell) return true;
		}
		return false;
	}

	//*************************** 推箱子规则 ***************************

	/** 某个坐标是否属于本房间（供羊反查）。 */
	public static SokobanRoom roomAt(Level level, int pos) {
		if (!(level instanceof RegularLevel)) return null;
		Room room = ((RegularLevel) level).room(pos);
		return room instanceof SokobanRoom ? (SokobanRoom) room : null;
	}

	public boolean isSolved() {
		return solved;
	}

	/** 羊能否从 from 推到 to：必须在房间内部、可通行、无其他单位、无植物、不堵门。 */
	public boolean canPush(Level level, int from, int to) {
		if (solved) return false;
		if (to < 0 || to >= level.length()) return false;

		Point p = level.cellToPoint(to);
		//只允许房间内部（严格排除边界墙/门）
		if (p.x <= left || p.x >= right || p.y <= top || p.y >= bottom) return false;

		//不允许把羊停在门口必经格，否则玩家会被堵在房间里。
		//目标格例外：占满后羊会淡出并自然腾出出口。
		if (to == doorInnerCell && !isTarget(to)) return false;

		if (!level.passable[to] || level.solid[to]) return false;
		if (level.findMob(to) != null) return false;
		if (level.plants.containsKey(to)) return false;

		return true;
	}

	/** 羊移动一格后刷新目标占用与完成判定。 */
	public void onSheepMoved(Level level, SokobanSheep sheep, int from, int to) {
		if (solved) return;

		filledMask = computeFilledMask(level);
		refreshMarkers(level);

		if (targets.length > 0 && filledMask == fullMask()) {
			solve(level);
		}
	}

	private int computeFilledMask(Level level) {
		int mask = 0;
		for (int i = 0; i < targets.length; i++) {
			if (sheepAt(level, targets[i])) {
				mask |= (1 << i);
			}
		}
		return mask;
	}

	private int fullMask() {
		return (1 << targets.length) - 1;
	}

	/** 全部目标占满：羊逐只淡出 + 中心普通宝箱（10% 羊群符石）。 */
	private void solve(Level level) {
		if (solved) return;
		solved = true;
		refreshMarkers(level);

		GLog.p(Messages.get(SokobanRoom.class, "solved"));

		//宝箱立即生成并持久化，避免玩家在淡出动画期间离开楼层导致奖励丢失
		ensureChest(level);

		int index = 0;
		for (Mob mob : new ArrayList<>(level.mobs)) {
			if (mob instanceof SokobanSheep && inside(level.cellToPoint(mob.pos))) {
				((SokobanSheep) mob).dissolve(0.35f + index * 0.28f);
				index++;
			}
		}
	}

	/** 指定格是否有推箱子羊（不依赖 findMob 的“第一个单位”结果，避免同格异常态误判）。 */
	private static boolean sheepAt(Level level, int cell) {
		for (Mob mob : level.mobs) {
			if (mob instanceof SokobanSheep && mob.pos == cell && mob.isAlive()) {
				return true;
			}
		}
		return false;
	}

	//*************************** 奖励与场景表现 ***************************

	/** Scene 创建时：补结算已解决但未生成宝箱的旧状态、清理残留羊、绘制目标标记。 */
	public void onSceneCreated(Level level, Group visuals) {
		//旧场景的 Image 已随场景销毁，这里只清引用
		markerImages.clear();
		markerGroup = visuals;

		//存档兜底：若所有目标已被羊占满但 solved 标记因极端中断未落盘，
		//在读档/回到楼层时补结算，避免谜题永久停在“已完成但不给奖励”的状态。
		if (!solved) {
			filledMask = computeFilledMask(level);
			if (targets.length > 0 && filledMask == fullMask()) {
				solved = true;
				GLog.p(Messages.get(SokobanRoom.class, "solved"));
			}
		}

		if (solved) {
			//场景创建期 heaps 组尚未初始化，不能走 level.drop（内部会 GameScene.add）
			ensureChest(level, false);
			cleanupSheep(level);
		}
		refreshMarkers(level);
	}

	private void ensureChest(Level level) {
		ensureChest(level, true);
	}

	private void ensureChest(Level level, boolean runtime) {
		if (chestSpawned) return;

		int center = level.pointToCell(center());
		if (!level.insideMap(center) || !level.passable[center] || level.solid[center]) {
			int fixed = -1;
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = center + n;
				if (c >= 0 && c < level.length() && level.passable[c] && !level.solid[c]) {
					fixed = c;
					break;
				}
			}
			if (fixed < 0) return;
			center = fixed;
		}

		//优先使用 paint 阶段领到的楼层奖品；旧存档/极端情况下再兜底
		Item loot = prize != null ? prize : level.findPrizeItem();
		if (loot == null) {
			loot = new Gold().random();
		}

		boolean withStone = Random.Float() < FLOCK_STONE_CHANCE;

		if (runtime) {
			Heap heap = level.drop(loot, center);
			if (heap == null) return;
			if (withStone) {
				level.drop(new StoneOfFlock(), center);
			}
			heap.type = Heap.Type.CHEST;
			if (heap.sprite != null) {
				heap.sprite.link();
				heap.sprite.drop();
			}
		} else {
			//场景创建期：直接写入 heaps 表，由随后 GameScene.addHeapSprite 统一建贴图
			Heap heap = level.heaps.get(center);
			if (heap == null) {
				heap = new Heap();
				heap.pos = center;
				level.heaps.put(center, heap);
			}
			heap.drop(loot);
			if (withStone) {
				heap.drop(new StoneOfFlock());
			}
			heap.type = Heap.Type.CHEST;
		}
		prize = null;
		chestSpawned = true;
	}

	private void cleanupSheep(Level level) {
		for (Mob mob : new ArrayList<>(level.mobs)) {
			if (mob instanceof SokobanSheep && inside(level.cellToPoint(mob.pos))) {
				level.mobs.remove(mob);
				Actor.remove(mob);
				if (mob.sprite != null) mob.sprite.killAndErase();
			}
		}
	}

	/** 目标格金色标记：叠加一层现有地板贴图并染色，不新增美术资源。 */
	public void refreshMarkers(Level level) {
		clearMarkers();
		if (markerGroup == null || solved) return;

		for (int i = 0; i < targets.length; i++) {
			if ((filledMask & (1 << i)) != 0) continue;

			int cell = targets[i];
			Image marker = DungeonTerrainTilemap.tile(cell, Terrain.EMPTY);
			if (marker == null) continue;

			marker.tint(0xFFFFD700);
			marker.alpha(0.55f);
			marker.point(DungeonTilemap.tileToWorld(cell));
			markerGroup.add(marker);
			markerImages.add(marker);
		}
	}

	private void clearMarkers() {
		for (Image marker : markerImages) {
			marker.killAndErase();
		}
		markerImages.clear();
	}

	//*************************** 持久化 ***************************

	private static final String LAYOUT = "layout_id";
	private static final String MIRROR_H = "mirror_h";
	private static final String MIRROR_V = "mirror_v";
	private static final String TARGETS = "targets";
	private static final String FILLED = "filled_mask";
	private static final String SOLVED = "solved";
	private static final String CHEST = "chest_spawned";
	private static final String PRIZE = "prize";
	private static final String DOOR_INNER = "door_inner";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LAYOUT, layoutId);
		bundle.put(MIRROR_H, mirrorH);
		bundle.put(MIRROR_V, mirrorV);
		bundle.put(TARGETS, targets);
		bundle.put(FILLED, filledMask);
		bundle.put(SOLVED, solved);
		bundle.put(CHEST, chestSpawned);
		bundle.put(DOOR_INNER, doorInnerCell);
		if (prize != null) {
			bundle.put(PRIZE, prize);
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		layoutId = bundle.getInt(LAYOUT);
		mirrorH = bundle.getBoolean(MIRROR_H);
		mirrorV = bundle.getBoolean(MIRROR_V);
		targets = bundle.contains(TARGETS) ? bundle.getIntArray(TARGETS) : new int[0];
		filledMask = bundle.getInt(FILLED);
		solved = bundle.getBoolean(SOLVED);
		chestSpawned = bundle.getBoolean(CHEST);
		doorInnerCell = bundle.contains(DOOR_INNER) ? bundle.getInt(DOOR_INNER) : -1;
		prize = bundle.contains(PRIZE) ? (Item) bundle.get(PRIZE) : null;
		//宝箱已生成时奖品应已放进宝箱，避免重复发放
		if (chestSpawned) prize = null;
	}
}
