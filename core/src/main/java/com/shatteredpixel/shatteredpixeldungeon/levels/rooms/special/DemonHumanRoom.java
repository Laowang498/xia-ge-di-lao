/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom room.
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

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.BraveKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DemonImp;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.keys.IronKey;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 「恶魔与人类」钥匙事件房（2026-11-04 用户口径）。
 *
 * 出现规则：
 *  - 仅 20~24 层的非 BOSS 层、非广袤层判定，每层 10%，本局最多 1 次
 *    （SpecialRoom.demonHumanEventUsed，真正落位时才消耗标记）；
 *  - 观察者模式 / 试炼模式不出现；
 *  - 入口 LOCKED 门 + 铁钥匙投放房外（复用 VaultGuardRoom 的整层画完后投放方案，杜绝钥匙死锁）。
 *
 * 布局（12×12，内部 10×10）：
 *  - 左侧：黄色地块（EMBERS）上放普通宝箱（原版 CHEST 规则战利品）；
 *  - 右侧：地块上放黑暗宝箱（复用现有黑暗宝箱机制：紫色外观，开箱 1 随机物品 + 50% 金币 + 20% 怪物削弱）；
 *  - 中央：勇敢的小骑士（左）与恶魔（右）对峙；玩家进入房间触发对话 + 「帮助谁？」选项。
 *
 * 战斗与奖励编排见 DemonHumanEvent（帮助方存活至敌方全灭 → 骑士随从化 / 恶魔成为 BOSS 战助手）。
 */
public class DemonHumanRoom extends SpecialRoom {

	//出现概率（每个符合条件的楼层）
	private static final float SPAWN_CHANCE = 0.10f;

	//门所在格 + 由房间中心指向门外的方向（paint 时记下，铁钥匙推迟到整层画完再投放）
	private int doorCell = -1;
	private int outX, outY;
	private transient boolean[] keyReachable;

	public static boolean shouldSpawn() {
		//观察者 / 试炼模式不出现
		if (com.shatteredpixel.shatteredpixeldungeon.SpectatorMode.active
				|| com.shatteredpixel.shatteredpixeldungeon.TrialMode.active) return false;
		//仅 20~24 层
		if (Dungeon.depth < 20 || Dungeon.depth > 24) return false;
		if (Dungeon.bossLevel( Dungeon.depth )) return false;
		//本局最多 1 次
		if (SpecialRoom.demonHumanEventUsed()) return false;
		//2026-11-04 用户口径：全局（跨局）首次必现（100%），遇到后恢复正常概率 10%
		if (!com.shatteredpixel.shatteredpixeldungeon.MetaProgress.demonHumanEventSeen()) return true;
		return Random.Float() < SPAWN_CHANCE;
	}

	@Override
	public boolean canPlaceItem(com.watabou.utils.Point p, Level level) { return false; }

	@Override
	public int minWidth() { return 12; }
	@Override
	public int maxWidth() { return 12; }
	@Override
	public int minHeight() { return 12; }
	@Override
	public int maxHeight() { return 12; }

	@Override
	public void paint( Level level ) {

		//本事件全局只触发一次：真正落位时才置位（避免"已创建但最终没能放下"白吃一次机会）
		SpecialRoom.markDemonHumanEventUsed();
		//全局（跨局）标记：本局遇到后，后续对局恢复正常概率 10%（2026-11-04）
		com.shatteredpixel.shatteredpixeldungeon.MetaProgress.markDemonHumanEventSeen();

		int w = level.width();
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.EMPTY );

		//锁门 + 铁钥匙外放准备（同 VaultGuardRoom：门外方向记下，整层画完后投放）
		Door entrance = entrance();
		entrance.set( Door.Type.LOCKED );
		int doorCell = entrance.x + entrance.y * w;
		int cx = center().x, cy = center().y;
		this.doorCell = doorCell;
		this.outX = Integer.signum( entrance.x - cx );
		this.outY = Integer.signum( entrance.y - cy );
		if (outX == 0 && outY == 0){ outX = 1; }

		//===== 内部布局（用户布局图 2026-11-04）=====
		//门在下方中央时：骑士（蓝）紧邻门内、恶魔（红）在门对面远端（上下对峙），
		//普通宝箱（黄）居一侧、黑暗宝箱（灰）居另一侧（左右分布）。
		//门可能生成在任意边，按门朝向整体旋转同一图式。
		int dx = Integer.signum( entrance.x - cx ); // 门相对房间中心的方向
		int dy = Integer.signum( entrance.y - cy );
		if (dx == 0 && dy == 0) dy = 1; // 兜底（理论上不会发生）

		//骑士：中心朝门方向 2 格（近门）；恶魔：中心背门方向 2 格（远端）
		ArrayList<Integer> occupied = new ArrayList<>();
		int knightCell  = findValidDropCell( level, (cx + dx * 2) + (cy + dy * 2) * w, occupied );
		occupied.add( knightCell );
		int demonCell   = findValidDropCell( level, (cx - dx * 2) + (cy - dy * 2) * w, occupied );
		occupied.add( demonCell );

		//宝箱：垂直于门方向两侧各 2 格（普通宝箱与门向左侧对应，黑暗宝箱居另一侧）
		int chestCell     = findValidDropCell( level, (cx - dy * 2) + (cy + dx * 2) * w, occupied );
		occupied.add( chestCell );
		int darkChestCell = findValidDropCell( level, (cx + dy * 2) + (cy - dx * 2) * w, occupied );
		occupied.add( darkChestCell );

		//===== 地块：两侧宝箱区铺黄色地块（EMBERS），作区域视觉区分 =====
		paintEmbersPatch( level, chestCell );
		paintEmbersPatch( level, darkChestCell );

		//===== 普通宝箱（原版 CHEST 规则：预放 2 件随机物品 + 1 堆金币）=====
		Item loot1 = Generator.random();
		Item loot2 = Generator.random();
		Heap chest = level.drop( loot1, chestCell );
		chest.type = Heap.Type.CHEST;
		chest.items.add( loot2 );
		chest.items.add( new Gold( Random.IntRange( 100, 250 ) ) );

		//===== 黑暗宝箱（复用现有黑暗宝箱机制：紫色外观，战利品开箱时由 Heap 生成）=====
		Heap darkHeap = new Heap();
		darkHeap.pos = darkChestCell;
		darkHeap.type = Heap.Type.CHEST;
		darkHeap.darkChest = true;
		darkHeap.seen = false;
		level.heaps.put( darkChestCell, darkHeap );
		GameScene.add( darkHeap );
		if (darkHeap.sprite != null) darkHeap.sprite.hardlight( 0.55f, 0.35f, 0.75f );

		//===== 骑士与恶魔对峙（互为决斗对手，编排见 DemonHumanEvent）=====
		BraveKnight knight = new BraveKnight();
		knight.pos = knightCell;
		knight.setEventRole( BraveKnight.ROLE_DUEL );
		knight.setDuelBounds( left, top, right, bottom );
		knight.state = knight.PASSIVE; //对峙期站桩（等玩家触发对话）
		level.mobs.add( knight );

		DemonImp demon = new DemonImp();
		demon.pos = demonCell;
		demon.setEventRole( DemonImp.ROLE_DUEL );
		demon.setDuelBounds( left, top, right, bottom );
		demon.state = demon.PASSIVE; //对峙期站桩
		level.mobs.add( demon );
	}

	/** 以目标格为中心铺 3×3 黄色地块（只覆盖房间内部空地，不动墙/门）。 */
	private void paintEmbersPatch( Level level, int cell ) {
		int w = level.width();
		int cx = cell % w, cy = cell / w;
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x <= left || x >= right || y <= top || y >= bottom) continue;
				int c = x + y * w;
				if (level.map[c] == Terrain.EMPTY) {
					Painter.set( level, c, Terrain.EMBERS );
				}
			}
		}
	}

	/**
	 * 铁钥匙落点（整层房间全部绘制完、地形已定型后由 RegularLevel 调用，方案同 VaultGuardRoom）。
	 */
	public void placeKeyOutside( Level level ) {
		if (doorCell == -1) return;
		int w = level.width();
		keyReachable = new boolean[level.length()];
		java.util.ArrayDeque<Integer> queue = new java.util.ArrayDeque<>();
		int start = level.entrance();
		if (start >= 0 && start < level.length()) {
			keyReachable[start] = true;
			queue.add(start);
		}
		while (!queue.isEmpty()) {
			int from = queue.removeFirst();
			for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
				int x = from % w + dx, y = from / w + dy;
				if (x < 0 || x >= w || y < 0 || y >= level.height()) continue;
				int c = x + y * w;
				if (!keyReachable[c] && (Terrain.flags[level.map[c]] & Terrain.PASSABLE) != 0) {
					keyReachable[c] = true;
					queue.add(c);
				}
			}
		}
		int cell = -1;
		for (int step = 1; step <= 3 && cell == -1; step++){
			int c = doorCell + outX * step + outY * step * w;
			if (isKeyCell( level, c )) cell = c;
		}
		if (cell == -1){
			//兜底：全图离门最近的房间外可走格
			int best = Integer.MAX_VALUE;
			int dx = doorCell % w, dy = doorCell / w;
			for (int c = 0; c < level.length(); c++){
				if (!isKeyCell( level, c )) continue;
				int d = Math.abs( c % w - dx ) + Math.abs( c / w - dy );
				if (d < best){ best = d; cell = c; }
			}
		}
		if (cell == -1) {
			// Never silently omit a key when outside cells are occupied.
			cell = level.entrance();
		}
		level.drop( new IronKey( Dungeon.depth ), cell );
	}

	/** 钥匙可落格：地图内、本房间外的可走格。 */
	private boolean isKeyCell( Level level, int c ) {
		if (!level.insideMap( c ) || keyReachable == null || !keyReachable[c]) return false;
		if (level.heaps.get(c) != null || level.traps.get(c) != null || level.findMob(c) != null) return false;
		int x = c % level.width(), y = c / level.width();
		if (x >= left && x <= right && y >= top && y <= bottom) return false;
		return (Terrain.flags[level.map[c]] & Terrain.PASSABLE) != 0;
	}

	//校正落点（方案同 VaultGuardRoom：map 实时地形判定，房间内部限定）
	private int findValidDropCell(Level level, int preferred, ArrayList<Integer> occupied) {
		if (isValidDropCell(level, preferred, occupied)) return preferred;
		int w = level.width();
		for (int radius = 1; radius <= 5; radius++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dx = -radius; dx <= radius; dx++) {
					if (Math.max(Math.abs(dx), Math.abs(dy)) != radius) continue;
					int c = preferred + dx + dy * w;
					if (isValidDropCell(level, c, occupied)) return c;
				}
			}
		}
		for (int i = left + 1; i <= right - 1; i++){
			for (int j = top + 1; j <= bottom - 1; j++){
				int c = i + j * w;
				if (isValidDropCell(level, c, occupied)) return c;
			}
		}
		return preferred;
	}

	private boolean isValidDropCell(Level level, int cell, ArrayList<Integer> occupied){
		int x = cell % level.width();
		int y = cell / level.width();
		return level.insideMap(cell)
				&& x >= left + 1 && x <= right - 1
				&& y >= top + 1 && y <= bottom - 1
				&& level.map[cell] == Terrain.EMPTY
				&& !occupied.contains(cell);
	}
}
