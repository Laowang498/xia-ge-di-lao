/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地（第27~30层）正式楼层
 *
 * 结构：沿用大厅（HallsLevel）的生成器、房间池与地块贴图，只做最终之地主题改写：
 *  - 视野压到 4 格（紫黑黑暗基调），暗红/紫黑色调
 *  - 音乐使用 Finale 环境音
 *  - 陷阱数量收敛（原版按 depth/5 会到 8 个，最终之地不再叠加）
 *  - 刷怪由 MobSpawner 的 27~30 层池负责（黑暗战甲 / 黑暗持盾战甲）
 *
 * 注意：Dungeon.depth 已到 27+，四个房间权重表（StandardRoom / ConnectionRoom /
 * EntranceRoom / ExitRoom）已同步扩容到 depth 31，否则会数组越界崩溃。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DemonSpawnerRoom;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class FinaleDepthsLevel extends HallsLevel {

	{
		//HallsLevel 的初始化按 26-depth 压视野，在 27+ 会得到负值；这里覆盖为固定 4 格
		viewDistance = 4;

		//最终之地：紫黑 + 暗红
		color1 = 0x120A18;
		color2 = 0x3A1020;
	}

	@Override
	public void playLevelMusic() {
		Music.INSTANCE.play(Assets.Music.FINALE_AMBIENT, true);
	}

	//最终之地图集：与第31层统一（黑曜石地/血肉/血池/骨堆/干血肉墙）
	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_FINALE;
	}

	//最终之地水面用的是「暗浊血褐」重绘水贴图（原版大厅的 WATER_HALLS 与本层图集不搭）
	@Override
	public String waterTex() {
		return Assets.Environment.WATER_WAR;
	}

	//最终之地是血池，不冒大厅那套橙色火粒子
	@Override
	protected boolean hallsWaterParticles() {
		return false;
	}

	/**
	 * 最终之地剔除大厅专属的恶魔召唤房：
	 * DemonSpawnerRoom 的 CustomFloor 贴图取自 HALLS_SP（大厅图集），放在本层会显示错块；
	 * 且 DemonSpawner 是古神（25层）机制，摆到 27~29 会污染本层怪物计数、误导玩家去守点。
	 */
	@Override
	protected ArrayList<Room> initRooms() {
		ArrayList<Room> rooms = super.initRooms();
		rooms.removeIf(room -> room instanceof DemonSpawnerRoom);
		return rooms;
	}

	@Override
	protected int nTraps() {
		//最终之地不再随深度线性叠加陷阱（原式在 27+ 会到 8 个）
		return Random.NormalIntRange(2, 4);
	}
}
