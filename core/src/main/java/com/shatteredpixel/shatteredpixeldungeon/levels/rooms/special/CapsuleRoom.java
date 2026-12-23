/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 胶囊房（2026-10-29，玩家设定）：
 * - 普通层 3%，繁花地带（16/17 且 flowerWarCity）7%，独立判定，不占用原事件房名额；
 * - 不出现在 BOSS 层、商店层、最终之地（26~31）、地图支线（branch != 0）；
 * - 3×3 或 5×5 各 50%；3×3 放 1~3 颗，5×5 放 2~5 颗；
 * - 颜色独立随机（允许重复），6 色（含黑色）都参与。
 */
package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryCapsule;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class CapsuleRoom extends SpecialRoom {

	/** 普通层出现概率（每层独立判定）。 */
	private static final float SPAWN_CHANCE = 0.03f;
	/** 繁花地带出现概率。 */
	private static final float FLOWER_CHANCE = 0.07f;

	private static final String SIZE = "capsule_size";

	/** 内部地板 3×3 或 5×5 各 50%；构造时固定，保证 setSize 多次调用结果一致。
	 *  房间边界 = 地板 + 四周各 1 层墙（3×3 地板 = 5×5 边界，5×5 地板 = 7×7 边界）。 */
	private int chosenSize = Random.Int(2) == 0 ? 3 : 5;

	/** 独立于常规特殊房/事件房概率池；RegularLevel.initRooms 直接追加。 */
	public static boolean shouldSpawn(){
		//地图支线/分支层（矿区、金库、围攻、战火支线等）一律不出现
		if (Dungeon.branch != 0) return false;
		//BOSS 层、商店层不出现
		if (Dungeon.bossLevel(Dungeon.depth) || Dungeon.shopOnLevel()) return false;
		//最终之地：26 层 LastLevel 与 27~31 全部排除
		if (Dungeon.depth >= 26) return false;

		//繁花地带 7%，其余普通层 3%
		float chance = ((Dungeon.depth == 16 || Dungeon.depth == 17) && Dungeon.flowerWarCity())
				? FLOWER_CHANCE : SPAWN_CHANCE;
		return Random.Float() < chance;
	}

	@Override
	public int minWidth() { return 5; }
	@Override
	public int maxWidth() { return 7; }
	@Override
	public int minHeight() { return 5; }
	@Override
	public int maxHeight() { return 7; }

	@Override
	public boolean setSize() {
		//+2：四周各 1 层墙，保证内部地板为 chosenSize
		return forceSize(chosenSize + 2, chosenSize + 2);
	}

	/** 只允许 3×3 或 5×5 地板：5×5 放不下时降级为 3×3，不产生 4×4 地板。 */
	@Override
	public boolean setSizeWithLimit( int w, int h ) {
		if (w < 5 || h < 5){
			return false;
		}
		int target = chosenSize;
		if (target == 5 && (w < 7 || h < 7)){
			target = 3;
		}
		return forceSize(target + 2, target + 2);
	}

	@Override
	public void paint( Level level ) {
		Painter.fill(level, this, Terrain.WALL);
		Painter.fill(level, this, 1, Terrain.EMPTY);

		Door entrance = entrance();
		if (entrance != null){
			entrance.set(Door.Type.REGULAR);
		}

		ArrayList<Point> cells = itemPlaceablePoints(level);
		if (cells.isEmpty()) return;

		//按实际地板尺寸决定数量：3×3 地板放 1~3 颗，5×5 地板放 2~5 颗
		int floorSize = Math.min(width(), height()) - 2;
		boolean small = floorSize <= 3;
		int count = small ? Random.Int(1, 4) : Random.Int(2, 6);

		//分散到不同地板格（3×3 地板有 9 格，足够放 1~3 颗）
		Random.shuffle(cells);
		for (int i = 0; i < count && i < cells.size(); i++){
			level.drop(MysteryCapsule.randomCapsule(), level.pointToCell(cells.get(i)));
		}
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put(SIZE, chosenSize);
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(SIZE)){
			chosenSize = bundle.getInt(SIZE);
		}
	}
}
