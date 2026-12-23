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
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.AntiMagicGargoyle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cerberus;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DarkElemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Doppelganger;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DualBladeOni;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Geryon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyWraith;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HellGargoyle;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RipperDemon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Scorpio;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WraithKnight;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.MusicPack;
import com.watabou.utils.Random;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Eye;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Succubus;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.Builder;
import com.shatteredpixel.shatteredpixeldungeon.levels.builders.RegularBuilder;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.connection.ConnectionRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DemonSpawnerRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.EmptyRoom;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;

import java.util.ArrayList;


/**
 * 地狱十八层（Hell18）——第五阶段恶魔大厅（21~24层）的主题变体。
 *
 * 规则：
 *  - 当 {@link Dungeon#hell18Halls()} 判定命中时（50% 种子判定），第 21~24 层以本类生成；
 *  - 视觉上替换为黑曜熔岩瓦片图集（tiles_hell_18.png）与熔岩色调水面（water_hell_18.png，仅视觉替换，实际仍为 Terrain.WATER）；
 *  - 导入扩展音乐包且包含 hell_18.ogg 时播放专属音乐，否则通过 MusicPack 回退为原版大厅音乐；
 *  - 第 24 层为特殊地形：始终为广袤层（largeLevel() == true），正中由 5 格宽深渊纵向隔断左右两边，
 *    并由一座 3 格宽的石桥连接左右。
 */
public class Hell18Level extends HallsLevel {

	public static final int ABYSS_WIDTH = 5;
	public static final int BRIDGE_WIDTH = 3;

	/** 第 24 层实际深渊区间与中央石桥行号（在 build() 后由左右桥头房坐标确定，供刷怪使用）。 */
	private int floor24AbyssX0 = -1;
	private int floor24AbyssX1 = -1;
	private int floor24BridgeY = -1;

	{
		color1 = 0x5c0e06;
		color2 = 0xd96818;
	}

	/**
	 * 十八层地狱彻底移除恶魔血巢（DemonSpawnerRoom）：
	 * 21~24 层均不生成恶魔血巢房间与恶魔生成器。
	 */
	@Override
	protected ArrayList<Room> initRooms() {
		ArrayList<Room> rooms = super.initRooms();
		rooms.removeIf(room -> room instanceof DemonSpawnerRoom);
		return rooms;
	}

	@Override
	protected Builder builder() {
		if (Dungeon.branch == 0 && Dungeon.depth == 24) {
			return new Floor24BridgeBuilder();
		}
		return super.builder();
	}

	@Override
	public void playLevelMusic() {
		//护符返程保持原版大厅紧张音乐
		if (Statistics.amuletObtained && !Dungeon.endless) {
			Music.INSTANCE.play(Assets.Music.HALLS_TENSE, true);
		} else if (MusicPack.isInstalled()) {
			//已安装扩展音乐包时优先播放专属曲目（若旧包缺少 hell_18.ogg，MusicPack 会自动回退大厅音乐）
			Music.INSTANCE.play(Assets.Music.HELL_18, true);
		} else {
			super.playLevelMusic();
		}
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_HELL_18;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_HELL_18;
	}

	/** 第 24 层始终为广袤层（最大规格地图）。 */
	@Override
	protected boolean largeLevel() {
		if (Dungeon.branch == 0 && Dungeon.depth == 24) {
			return true;
		}
		return super.largeLevel();
	}

	@Override
	protected boolean build() {
		if (Dungeon.branch != 0 || Dungeon.depth != 24) {
			return super.build();
		}

		// Level.create() resets transitions, rooms' contents and overlays on retry.
		// Never repaint multiple layouts into one attempt.
		floor24AbyssX0 = -1;
		floor24AbyssX1 = -1;
		floor24BridgeY = -1;
		if (!super.build()) return false;
		if (!(builder instanceof Floor24BridgeBuilder)) return false;

		Floor24BridgeBuilder fb = (Floor24BridgeBuilder) builder;
		if (fb.leftBridgehead == null || fb.rightBridgehead == null) return false;

		int x0 = fb.leftBridgehead.right + 1;
		int x1 = fb.rightBridgehead.left - 1;
		if (x1 - x0 + 1 != ABYSS_WIDTH || x0 <= 2 || x1 >= width - 3) return false;

		int bridgeY = (fb.leftBridgehead.top + fb.leftBridgehead.bottom) / 2;
		int by0 = bridgeY - BRIDGE_WIDTH / 2;
		int by1 = by0 + BRIDGE_WIDTH - 1;
		if (by0 <= fb.leftBridgehead.top || by1 >= fb.leftBridgehead.bottom
				|| by0 <= fb.rightBridgehead.top || by1 >= fb.rightBridgehead.bottom) {
			return false;
		}
		if (!entranceAndExitSeparated(x0, x1)) return false;

		carveFloor24AbyssAndBridge(x0, x1, bridgeY);
		floor24AbyssX0 = x0;
		floor24AbyssX1 = x1;
		floor24BridgeY = bridgeY;

		// 校验：从入口出发，无需钥匙即可步行到达出口、左桥头和右桥头
		boolean[] walkable = new boolean[length()];
		for (int i = 0; i < walkable.length; i++) {
			walkable[i] = (Terrain.flags[map[i]] & Terrain.PASSABLE) != 0 || map[i] == Terrain.SECRET_DOOR;
		}
		PathFinder.buildDistanceMap(entrance(), walkable);
		int leftHead = bridgeY * width + (x0 - 2);
		int rightHead = bridgeY * width + (x1 + 2);
		if (PathFinder.distance[exit()] == Integer.MAX_VALUE
				|| PathFinder.distance[leftHead] == Integer.MAX_VALUE
				|| PathFinder.distance[rightHead] == Integer.MAX_VALUE) {
			return false;
		}

		// 校验：屏蔽深渊列后左右完全隔离（除石桥外不存在额外绕行通路）
		boolean[] noBridge = walkable.clone();
		for (int y = 0; y < height; y++) {
			for (int x = x0; x <= x1; x++) {
				noBridge[y * width + x] = false;
			}
		}
		PathFinder.buildDistanceMap(entrance(), noBridge);
		return PathFinder.distance[exit()] == Integer.MAX_VALUE;
	}

	private boolean entranceAndExitSeparated(int x0, int x1) {
		int ent = entrance();
		int ext = exit();
		if (ent < 0 || ext < 0) return false;
		int ex = ent % width;
		int xx = ext % width;
		return (ex < x0 && xx > x1) || (ex > x1 && xx < x0);
	}

	/**
	 * 在左右两区之间的独立空隙 [x0, x1] 铺设 5 格宽纵向深渊，并在左右桥头房之间铺设 3 格宽石桥。
	 * 左右所有房间均由 Floor24BridgeBuilder 在各自半区完整生成，深渊不会切穿任何房间。
	 */
	private void carveFloor24AbyssAndBridge(int x0, int x1, int bridgeY) {
		int by0 = bridgeY - BRIDGE_WIDTH / 2;
		int by1 = by0 + BRIDGE_WIDTH - 1;

		// 1. 纵向 5 格宽深渊（保留顶部与底部 1 格边界墙）
		for (int y = 1; y < height - 1; y++) {
			for (int x = x0; x <= x1; x++) {
				int cell = y * width + x;
				map[cell] = Terrain.CHASM;
				traps.remove(cell);
				plants.remove(cell);
			}
		}

		// 2. 中央 3 格宽石桥（打通左右桥头房朝向深渊的一侧墙体并横跨深渊）
		int bx0 = x0 - 1;
		int bx1 = x1 + 1;
		for (int y = by0; y <= by1; y++) {
			for (int x = bx0; x <= bx1; x++) {
				int cell = y * width + x;
				map[cell] = Terrain.EMPTY_SP;
				traps.remove(cell);
				plants.remove(cell);
			}
			// 清理左右桥头房紧邻桥口的 1 列落脚点，确保无陷阱/障碍阻挡上桥
			clearBridgeLandingCell(y * width + (bx0 - 1));
			clearBridgeLandingCell(y * width + (bx1 + 1));
		}
	}

	private void clearBridgeLandingCell(int cell) {
		if (cell <= width || cell >= length() - width) return;
		int t = map[cell];
		if (t == Terrain.ENTRANCE || t == Terrain.ENTRANCE_SP
				|| t == Terrain.EXIT || t == Terrain.LOCKED_EXIT || t == Terrain.UNLOCKED_EXIT) {
			return;
		}
		if ((Terrain.flags[t] & Terrain.PASSABLE) == 0 || t == Terrain.CHASM) {
			map[cell] = Terrain.EMPTY;
		}
		traps.remove(cell);
		plants.remove(cell);
	}

	@Override
	protected void createMobs() {
		super.createMobs();
		// 补充少量幽魂骑士与重甲幽魂进入常规楼层
		int extras = Random.IntRange(1, 2);
		for (int i = 0; i < extras; i++) {
			Mob w = Random.Int(2) == 0 ? new WraithKnight() : new HeavyWraith();
			int c = randomRespawnCell(w);
			if (c >= 0) {
				w.pos = c;
				mobs.add(w);
			}
		}
		// 十八层地狱稀有精英：双刃鬼武士、黑暗元素、复制体、死神（独立 6% 判定，同层各至多 1 只）
		trySpawnHell18Elite(DualBladeOni.class, 0.06f);
		trySpawnHell18Elite(DarkElemental.class, 0.06f);
		trySpawnHell18Elite(Doppelganger.class, 0.06f);
		trySpawnHell18Elite(Reaper.class, 0.06f);
		// 第 24 层专属：深渊左侧桥头成对生成石像鬼，左侧必定生成革律翁
		if (Dungeon.branch == 0 && Dungeon.depth == 24) {
			placeFloor24Specials();
		}
	}

	@Override
	protected Class<? extends Mob> themeMobClass(Class<? extends Mob> type) {
		if (type == Scorpio.class) return DeathKnight.class;
		if (type == RipperDemon.class) return Cerberus.class;
		if ((type == Succubus.class || type == Eye.class) && Random.Float() < 0.18f) {
			return Random.Int(2) == 0 ? WraithKnight.class : HeavyWraith.class;
		}
		return type;
	}

	private void trySpawnHell18Elite(Class<? extends Mob> cls, float chance) {
		if (Random.Float() >= chance) return;
		for (Mob existing : mobs) {
			if (cls.isInstance(existing)) return;
		}
		try {
			Mob elite = cls.getDeclaredConstructor().newInstance();
			int c = randomRespawnCell(elite);
			if (c >= 0) {
				elite.pos = c;
				mobs.add(elite);
			}
		} catch (Exception ignored) {}
	}

	private void placeFloor24Specials() {
		int x0 = floor24AbyssX0 >= 0 ? floor24AbyssX0 : (width / 2 - ABYSS_WIDTH / 2);
		int midY = floor24BridgeY >= 0 ? floor24BridgeY : (height / 2);
		boolean[] reachable = passable.clone();
		for (int i = 0; i < length(); i++) {
			if (map[i] == Terrain.SECRET_DOOR) reachable[i] = true;
		}
		PathFinder.buildDistanceMap(entrance(), reachable);
		for (int i = 0; i < length(); i++) {
			reachable[i] = PathFinder.distance[i] != Integer.MAX_VALUE;
		}

		int cHell = findLeftBridgeheadCell(reachable, x0 - 2, midY - 1, -1);
		if (cHell >= 0) {
			HellGargoyle hg = new HellGargoyle();
			hg.pos = cHell;
			mobs.add(hg);
		}
		int cAnti = findLeftBridgeheadCell(reachable, x0 - 2, midY + 1, cHell);
		if (cAnti >= 0) {
			AntiMagicGargoyle ag = new AntiMagicGargoyle();
			ag.pos = cAnti;
			mobs.add(ag);
		}
		int cGeryon = findLeftSideOpenCell(reachable, x0 - 1, cHell, cAnti);
		if (cGeryon >= 0) {
			Geryon g = new Geryon();
			g.pos = cGeryon;
			mobs.add(g);
		}
	}

	private int findLeftBridgeheadCell(boolean[] reachable, int startX, int preferY, int forbidCell) {
		for (int x = startX; x >= 1; x--) {
			for (int dy = 0; dy <= 3; dy++) {
				for (int sign : new int[]{1, -1}) {
					int y = preferY + dy * sign;
					if (y < 1 || y >= height - 1) continue;
					int cell = y * width + x;
					if (cell == forbidCell || cell == entrance() || cell == exit()) continue;
					if (reachable[cell] && passable[cell] && !solid[cell] && map[cell] != Terrain.CHASM && !hasMobAt(cell)) {
						return cell;
					}
				}
			}
		}
		return -1;
	}

	private int findLeftSideOpenCell(boolean[] reachable, int maxX, int forbid1, int forbid2) {
		for (int attempt = 0; attempt < 200; attempt++) {
			int x = Random.IntRange(1, Math.max(1, maxX));
			int y = Random.IntRange(1, height - 2);
			int cell = y * width + x;
			if (cell == forbid1 || cell == forbid2) continue;
			if (roomEntrance != null && roomEntrance.inside(cellToPoint(cell))) continue;
			if (reachable[cell] && passable[cell] && !solid[cell] && map[cell] != Terrain.CHASM
					&& cell != entrance() && cell != exit()
					&& !hasMobAt(cell)) {
				return cell;
			}
		}
		int midY = floor24BridgeY >= 0 ? floor24BridgeY : (height / 2);
		return findLeftBridgeheadCell(reachable, maxX, midY - 2, forbid1);
	}

	private boolean hasMobAt(int cell) {
		for (Mob m : mobs) {
			if (m.pos == cell) return true;
		}
		return Actor.findChar(cell) != null;
	}

	@Override
	public String tileName(int tile) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(Hell18Level.class, "water_name");
			default:
				return super.tileName(tile);
		}
	}

	@Override
	public String tileDesc(int tile) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(Hell18Level.class, "water_desc");
			default:
				return super.tileDesc(tile);
		}
	}

	/**
	 * 第 24 层双半区石桥布局器：
	 * - 左右两区各自独立构建闭合主环与支线房间，通过虚拟边界墙严格约束左区 right <= 0、右区 left >= ABYSS_WIDTH + 1；
	 * - 左桥头房（right == 0）与右桥头房（left == ABYSS_WIDTH + 1）正对中央行 y == 0，中间天然留出 ABYSS_WIDTH 格深渊空隙；
	 * - 入口与出口分居左右两区各自环路的远端，所有房间完整闭合、互不切穿、全图逻辑连通。
	 */
	private static class Floor24BridgeBuilder extends RegularBuilder {

		private static final int BRIDGEHEAD_W = 6;
		private static final int BRIDGEHEAD_H = 7;
		private static final int RIGHT_BANK_X = ABYSS_WIDTH + 1;
		private static final int BARRIER_SPAN = 500;
		private static final float[] HALF_PATH_TUNNELS = new float[]{1, 2, 1};
		private static final float[] HALF_BRANCH_TUNNELS = new float[]{1, 1, 0};

		Room leftBridgehead;
		Room rightBridgehead;
		private PointF currentLoopCenter;

		@Override
		public ArrayList<Room> build(ArrayList<Room> rooms) {
			setupRooms(rooms);
			if (entrance == null || exit == null) {
				return null;
			}

			ArrayList<Room> allMulti = new ArrayList<>();
			allMulti.addAll(mainPathRooms);
			allMulti.addAll(multiConnections);
			Random.shuffle(allMulti);

			ArrayList<Room> allSingle = new ArrayList<>(singleConnections);
			if (shop != null) {
				allSingle.add(shop);
			}
			Random.shuffle(allSingle);

			ArrayList<Room> leftMulti = new ArrayList<>();
			ArrayList<Room> rightMulti = new ArrayList<>();
			for (int i = 0; i < allMulti.size(); i++) {
				if (i % 2 == 0) leftMulti.add(allMulti.get(i));
				else rightMulti.add(allMulti.get(i));
			}

			ArrayList<Room> leftSingle = new ArrayList<>();
			ArrayList<Room> rightSingle = new ArrayList<>();
			for (int i = 0; i < allSingle.size(); i++) {
				if (i % 2 == 0) leftSingle.add(allSingle.get(i));
				else rightSingle.add(allSingle.get(i));
			}

			boolean entranceOnLeft = Random.Int(2) == 0;
			Room leftStair = entranceOnLeft ? entrance : exit;
			Room rightStair = entranceOnLeft ? exit : entrance;

			leftBridgehead = new EmptyRoom();
			leftBridgehead.forceSize(BRIDGEHEAD_W, BRIDGEHEAD_H);
			leftBridgehead.setPos(-(BRIDGEHEAD_W - 1), -(BRIDGEHEAD_H / 2));

			rightBridgehead = new EmptyRoom();
			rightBridgehead.forceSize(BRIDGEHEAD_W, BRIDGEHEAD_H);
			rightBridgehead.setPos(RIGHT_BANK_X, -(BRIDGEHEAD_H / 2));

			BarrierRoom leftBarrier = new BarrierRoom(0, -BARRIER_SPAN, BARRIER_SPAN, BARRIER_SPAN);
			ArrayList<Room> leftRooms = buildHalf(leftBridgehead, leftStair, leftMulti, leftSingle, leftBarrier, true);
			if (leftRooms == null) return null;

			BarrierRoom rightBarrier = new BarrierRoom(-BARRIER_SPAN, -BARRIER_SPAN, RIGHT_BANK_X, BARRIER_SPAN);
			ArrayList<Room> rightRooms = buildHalf(rightBridgehead, rightStair, rightMulti, rightSingle, rightBarrier, false);
			if (rightRooms == null) return null;

			findNeighbours(leftRooms);
			addExtraConnections(leftRooms);
			findNeighbours(rightRooms);
			addExtraConnections(rightRooms);

			ArrayList<Room> result = new ArrayList<>(leftRooms.size() + rightRooms.size());
			result.addAll(leftRooms);
			result.addAll(rightRooms);
			return result;
		}

		private ArrayList<Room> buildHalf(Room anchor, Room stair,
				ArrayList<Room> multi, ArrayList<Room> single,
				BarrierRoom barrier, boolean isLeft) {

			ArrayList<Room> halfRooms = new ArrayList<>();
			halfRooms.add(barrier);
			halfRooms.add(anchor);
			halfRooms.add(stair);
			halfRooms.addAll(multi);
			halfRooms.addAll(single);

			// 挑出一部分多口标准房组成该半区主环，其余与单口特殊房/密室作为支线挂接
			int loopMainCount = Math.min(multi.size(), Math.max(1, Math.min(3, (multi.size() + 1) / 2)));
			ArrayList<Room> loopMain = new ArrayList<>();
			ArrayList<Room> branchMulti = new ArrayList<>();
			for (int i = 0; i < multi.size(); i++) {
				if (i < loopMainCount) loopMain.add(multi.get(i));
				else branchMulti.add(multi.get(i));
			}

			ArrayList<Room> loopTemp = new ArrayList<>();
			loopTemp.add(anchor);
			loopTemp.addAll(loopMain);
			loopTemp.add((loopTemp.size() + 1) / 2, stair);

			ArrayList<Room> loop = new ArrayList<>();
			float[] pathTunnels = HALF_PATH_TUNNELS.clone();
			for (Room r : loopTemp) {
				loop.add(r);
				int tunnels = Random.chances(pathTunnels);
				if (tunnels == -1) {
					pathTunnels = HALF_PATH_TUNNELS.clone();
					tunnels = Random.chances(pathTunnels);
				}
				pathTunnels[tunnels]--;
				for (int j = 0; j < tunnels; j++) {
					loop.add(ConnectionRoom.createRoom());
				}
			}

			// 左半区从桥头房向下→左→上→右绕环；右半区从桥头房向上→右→下→左绕环
			float startAngle = (isLeft ? 180f : 0f) + Random.Float(-18f, 18f);
			Room prev = anchor;
			for (int i = 1; i < loop.size(); i++) {
				Room r = loop.get(i);
				float targetAngle = startAngle + 360f * (i / (float) loop.size());
				if (!placeRoomWithFallback(halfRooms, prev, r, targetAngle, isLeft)) {
					return null;
				}
				if (!halfRooms.contains(r)) {
					halfRooms.add(r);
				}
				prev = r;
			}

			int stitch = 0;
			while (!prev.connect(anchor)) {
				if (++stitch > 6) return null;
				ConnectionRoom c = ConnectionRoom.createRoom();
				float angle = angleBetweenRooms(prev, anchor);
				if (!placeRoomWithFallback(halfRooms, prev, c, angle, isLeft)) {
					return null;
				}
				loop.add(c);
				halfRooms.add(c);
				prev = c;
			}

			currentLoopCenter = new PointF();
			for (Room r : loop) {
				currentLoopCenter.x += (r.left + r.right) / 2f;
				currentLoopCenter.y += (r.top + r.bottom) / 2f;
			}
			currentLoopCenter.x /= loop.size();
			currentLoopCenter.y /= loop.size();

			ArrayList<Room> branchable = new ArrayList<>(loop);
			weightRooms(branchable);
			ArrayList<Room> roomsToBranch = new ArrayList<>(branchMulti.size() + single.size());
			roomsToBranch.addAll(branchMulti);
			roomsToBranch.addAll(single);

			if (!createBranches(halfRooms, branchable, roomsToBranch, HALF_BRANCH_TUNNELS)) {
				return null;
			}

			halfRooms.remove(barrier);
			for (Room r : halfRooms) {
				if (r.isEmpty() || !isValidSide(r, isLeft)) {
					return null;
				}
			}
			return halfRooms;
		}

		private boolean placeRoomWithFallback(ArrayList<Room> collision, Room prev, Room next,
				float targetAngle, boolean isLeft) {
			float[] offsets = new float[]{0f, 20f, -20f, 40f, -40f};
			for (float off : offsets) {
				next.clearConnections();
				next.setEmpty();
				float placed = placeRoom(collision, prev, next, targetAngle + off);
				if (placed != -1 && isValidSide(next, isLeft)) {
					return true;
				}
			}
			next.clearConnections();
			next.setEmpty();
			return false;
		}

		private static boolean isValidSide(Room r, boolean isLeft) {
			return isLeft ? r.right <= 0 : r.left >= RIGHT_BANK_X;
		}

		private void addExtraConnections(ArrayList<Room> halfRooms) {
			for (Room r : halfRooms) {
				for (Room n : r.neigbours) {
					if (!n.connected.containsKey(r) && Random.Float() < extraConnectionChance) {
						r.connect(n);
					}
				}
			}
		}

		@Override
		protected float randomBranchAngle(Room r) {
			if (currentLoopCenter == null) {
				return super.randomBranchAngle(r);
			}
			float toCenter = angleBetweenPoints(
					new PointF((r.left + r.right) / 2f, (r.top + r.bottom) / 2f),
					currentLoopCenter);
			if (toCenter < 0) toCenter += 360f;

			float currAngle = Random.Float(360f);
			for (int i = 0; i < 4; i++) {
				float newAngle = Random.Float(360f);
				if (Math.abs(toCenter - newAngle) < Math.abs(toCenter - currAngle)) {
					currAngle = newAngle;
				}
			}
			return currAngle;
		}
	}

	/** 仅在布局期作为碰撞屏蔽区使用，构建完成后立即移除，不会参与绘制或序列化。 */
	private static class BarrierRoom extends Room {
		BarrierRoom(int left, int top, int right, int bottom) {
			set(left, top, right, bottom);
		}
		@Override public int minWidth() { return 1; }
		@Override public int maxWidth() { return 2000; }
		@Override public int minHeight() { return 1; }
		@Override public int maxHeight() { return 2000; }
		@Override public void paint(Level level) {}
	}
}
