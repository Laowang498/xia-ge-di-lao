/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地（第31层）：击败克苏鲁后的收束房间
 *
 * 玩家口径（2026-10-31）：
 *  - 6×6 的可走房间（外围一圈墙，地图共 8×8）；
 *  - 房间里没有任何怪物；
 *  - 正中放一枚原版护符，拾取即走原版通关逻辑（AmuletScene → Dungeon.win）；
 *  - 保留返回第30层的楼梯，保留终焉之门（两条结局入口都留着）。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FinaleGate;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.noosa.Group;
import com.watabou.noosa.audio.Music;

import java.util.Arrays;

public class FinaleLevel extends Level {

	{
		//黑暗腐败基调：紫黑雾气 + 暗红余光
		color1 = 0x120A18;
		color2 = 0x3A1020;

		viewDistance = Math.min(4, viewDistance);
	}

	//8×8：内圈 6×6 可走地板（x/y = 1..6），外圈一圈墙
	private static final int SIZE = 8;

	private static final int FLOOR_X = 1;
	private static final int FLOOR_Y = 1;
	private static final int FLOOR_W = 6;
	private static final int FLOOR_H = 6;

	//护符：房间正中（6×6 没有单一中心格，取靠近地图中心的那格）
	private static final int AMULET_X = 4;
	private static final int AMULET_Y = 4;

	//返回第30层的楼梯：左下角
	private static final int ENTRANCE_X = 1;
	private static final int ENTRANCE_Y = 6;

	//终焉之门：右上角
	private static final int GATE_X = 6;
	private static final int GATE_Y = 1;

	@Override
	public void playLevelMusic() {
		Music.INSTANCE.play(Assets.Music.FINALE_AMBIENT, true);
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_FINALE;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_HALLS;
	}

	@Override
	protected boolean build() {

		setSize(SIZE, SIZE);

		//全图先填墙，再挖出 6×6 房间
		Arrays.fill(map, Terrain.WALL);
		Painter.fill(this, FLOOR_X, FLOOR_Y, FLOOR_W, FLOOR_H, Terrain.EMPTY);

		//返回第30层的楼梯（Hero 在 depth>=26 只自动触发 REGULAR_ENTRANCE）
		int entranceCell = ENTRANCE_X + ENTRANCE_Y * SIZE;
		map[entranceCell] = Terrain.ENTRANCE;
		transitions.add(new LevelTransition(this, entranceCell,
				LevelTransition.Type.REGULAR_ENTRANCE, 30, 0,
				LevelTransition.Type.REGULAR_EXIT));

		//固定小房间：不要随机楼层观感
		feeling = Feeling.NONE;

		return true;
	}

	@Override
	protected void createMobs() {
		//本层没有任何怪物；只保留终焉之门这个可交互建筑
		FinaleGate gate = new FinaleGate();
		gate.pos = GATE_X + GATE_Y * SIZE;
		mobs.add(gate);
	}

	@Override
	protected void createItems() {
		//原版护符：拾取 → AmuletScene（原版胜利界面）→ Dungeon.win
		//create() 阶段 Dungeon.level 尚未赋值，必须用 this.drop(...)，不能走 Dungeon.level.drop
		drop(new Amulet(), AMULET_X + AMULET_Y * SIZE);
	}

	@Override
	public Actor addRespawner() {
		//本层不刷怪
		return null;
	}

	@Override
	public float levelExplorePercent(int depth) {
		//固定地图无法使用房间统计：按可通行格的已访问比例计算（统计口径扩到31层）
		int total = 0;
		int seen = 0;
		for (int i = 0; i < length(); i++) {
			if (passable[i]) {
				total++;
				if (visited[i]) {
					seen++;
				}
			}
		}
		return total == 0 ? 0f : seen / (float) total;
	}

	@Override
	public Group addVisuals() {
		super.addVisuals();
		//本层无水；沿用大厅的水流视觉不会产生任何效果
		HallsLevel.addHallsVisuals(this, visuals);
		return visuals;
	}
}
