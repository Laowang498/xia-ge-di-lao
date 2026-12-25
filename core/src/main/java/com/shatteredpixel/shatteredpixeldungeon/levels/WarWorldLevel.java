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
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.CityPainter;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretGardenRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.DummyChallengeRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.GamblerRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.GardenRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.GrassyGraveRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.PlantsRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.InterlevelScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.MusicPack;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Iterator;

/**
 * 战火世界（WarWorld）——矮人城市章节（18~19层）的主题变体。
 *
 * 当 {@link Dungeon#flowerWarCity()} 判定命中时，18~19层以本类生成：
 *  - 地图元素（焦土/余烬/灰烬墙壁）、水贴图与背景音乐全部战火化；
 *  - 草丛大幅减少（非植被层时草铺装仅6%），且不出现植被层（GRASS感受改写，见 Level.create）；
 *  - 不出现植物房/花园房：标准房 PlantsRoom、GrassyGraveRoom 与特殊房 GardenRoom、
 *    秘密房 SecretGardenRoom 从房间池剔除；
 *  - 不出现炼金房（LaboratoryRoom）：由 Dungeon.labRoomNeeded() 在战火地带直接判定不生成；
 *  - 怪物池、布局算法、陷阱池、Imp任务零改动。
 */
public class WarWorldLevel extends CityLevel {

	public static final String[] WAR_TRACK_LIST
			= new String[]{Assets.Music.WAR_1, Assets.Music.WAR_2, Assets.Music.WAR_3,
			Assets.Music.WAR_4, Assets.Music.WAR_5};
	public static final float[] WAR_TRACK_CHANCES = new float[]{1f, 1f, 1f, 1f, 1f};

	@Override
	public void playLevelMusic() {
		//2026-11-16 无尽模式：旧循环的护符不应让新循环全程播放紧张音乐
		if (Statistics.amuletObtained && !Dungeon.endless){
			Music.INSTANCE.play(Assets.Music.CITY_TENSE, true);
		} else {
			//未安装扩展音乐资源包时，战火层回退为矮人层（City）正常地图音乐
			if (MusicPack.isInstalled()){
				Music.INSTANCE.playTracks(WAR_TRACK_LIST, WAR_TRACK_CHANCES, false);
			} else {
				Music.INSTANCE.playTracks(
						new String[]{Assets.Music.CITY_1, Assets.Music.CITY_2, Assets.Music.CITY_3},
						new float[]{1f, 1f, 1f}, false);
			}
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

	/**
	 * 战火世界：草丛被焚毁，草铺装大幅减少。
	 */
	@Override
	protected Painter painter() {
		return new CityPainter()
				.setWater(feeling == Feeling.WATER ? 0.90f : 0.30f, 4)
				.setGrass(feeling == Feeling.GRASS ? 0.80f : 0.06f, 2)
				.setTraps(nTraps(), trapClasses(), trapChances());
	}

	/**
	 * 战火世界支线副本入口：主线第19层在原有下楼楼梯之外，额外生成一个向下楼梯（四周1格残骸）。
	 * 仅 branch==0 且 depth==19 时追加；18层（FlameTransitionLevel）与支线内部楼层都不会触发。
	 */
	@Override
	protected boolean build() {
		if (!super.build()) {
			return false;
		}
		if (Dungeon.branch == 0 && Dungeon.depth == 19) {
			addWarSideEntrance();
		}
		return true;
	}

	/**
	 * 追加支线入口：在标准房内选一格放 EXIT 楼梯，并加 BRANCH_EXIT→(19, 3, BRANCH_ENTRANCE) 过渡
	 *（19 = 支线普通关的主线等效层，见 WarSideLevel 的关卡编码说明）；
	 * 其 8 邻格中"普通可通行地面"改为残骸装饰（EMPTY_DECO，可通行、不阻挡移动）。
	 * 原有下楼楼梯（通往第20层）保持不变。
	 */
	private void addWarSideEntrance() {

		int cell = findWarSideEntranceCell();
		if (cell == -1) {
			//找不到合法位置：本次不生成支线入口（不崩溃，仅本局无该支线入口）
			return;
		}

		map[cell] = Terrain.EXIT;
		transitions.add(new LevelTransition(this, cell,
				LevelTransition.Type.BRANCH_EXIT,
				WarSideLevel.EFFECTIVE_DEPTH, WarSideLevel.BRANCH, LevelTransition.Type.BRANCH_ENTRANCE));

		//残骸环：8邻格中"普通可通行地面"改为残骸装饰；门/楼梯/水/墙/焦土等保持原样
		int cx = cell % width();
		int cy = cell / width();
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (dx == 0 && dy == 0) {
					continue;
				}
				int x = cx + dx;
				int y = cy + dy;
				if (x < 0 || x >= width() || y < 0 || y >= height()) {
					continue;
				}
				int c = x + y * width();
				if (isNormalFloor(c)) {
					map[c] = Terrain.EMPTY_DECO;
				}
			}
		}
	}

	/** 仅普通可通行地面（不含门/楼梯/水/坑/装饰等）：入口选格与残骸铺设共用此判定 */
	private boolean isNormalFloor(int cell) {
		switch (map[cell]) {
			case Terrain.EMPTY:
			case Terrain.EMPTY_SP:
			case Terrain.GRASS:
			case Terrain.HIGH_GRASS:
			case Terrain.FURROWED_GRASS:
			case Terrain.EMBERS:
				return true;
			default:
				return false;
		}
	}

	/**
	 * 在第19层选一个"额外楼梯"落点：优先非入口/出口房的标准房内地面，
	 * 且与入口保持 8 格（切比雪夫）以上距离、与原有出口楼梯至少 6 格，避免过近或被围住。
	 * 逐级放宽约束；全部失败则返回 -1（跳过生成）。
	 */
	private int findWarSideEntranceCell() {
		int entrance = entrance();
		int exit = exit();

		ArrayList<Integer> preferred = new ArrayList<>();
		ArrayList<Integer> fallback = new ArrayList<>();
		for (Room r : rooms) {
			if (!(r instanceof StandardRoom)) {
				continue;
			}
			if (r == roomEntrance || r == roomExit) {
				continue;
			}
			for (int y = r.top + 1; y < r.bottom; y++) {
				for (int x = r.left + 1; x < r.right; x++) {
					int cell = x + y * width();
					if (!validWarSideEntranceCell(cell)) {
						continue;
					}
					if (distance(cell, exit) < 6) {
						continue;
					}
					fallback.add(cell);
					if (distance(cell, entrance) >= 8) {
						preferred.add(cell);
					}
				}
			}
		}

		if (!preferred.isEmpty()) {
			return Random.element(preferred);
		}
		if (!fallback.isEmpty()) {
			return Random.element(fallback);
		}

		//最后兜底：全图任意非锁房普通地面，只要远离入口与原出口
		ArrayList<Integer> any = new ArrayList<>();
		for (int i = 0; i < length(); i++) {
			if (validWarSideEntranceCell(i) && distance(i, entrance) >= 6 && distance(i, exit) >= 6) {
				any.add(i);
			}
		}
		return any.isEmpty() ? -1 : Random.element(any);
	}

	private boolean validWarSideEntranceCell(int cell) {
		if (!isNormalFloor(cell)) return false;
		if (isInUnopenedLockedRoom(cell)) return false;
		if (heaps.get(cell) != null || traps.get(cell) != null || plants.get(cell) != null || findMob(cell) != null) {
			return false;
		}
		return true;
	}

	/**
	 * 支线入口放行：CityLevel 会把所有 BRANCH_EXIT 楼梯都当成 Imp 宝库入口并拦截，
	 * 因此凡是指向本支线（destBranch == WarSideLevel.BRANCH）的 BRANCH_EXIT，直接走标准换层逻辑。
	 */
	@Override
	public boolean activateTransition(Hero hero, LevelTransition transition) {
		if (transition.type == LevelTransition.Type.BRANCH_EXIT
				&& transition.destBranch == WarSideLevel.BRANCH) {
			if (locked) {
				return false;
			}
			beforeTransition();
			InterlevelScene.curTransition = transition;
			InterlevelScene.mode = InterlevelScene.Mode.DESCEND;
			Game.switchScene(InterlevelScene.class);
			return true;
		}
		return super.activateTransition(hero, transition);
	}

	/**
	 * 剔除全部植物主题房间后返回房间池：
	 *  - 标准房：PlantsRoom（菜园）、GrassyGraveRoom（草地墓）
	 *  - 特殊房：GardenRoom（静谧花圃）
	 *  - 秘密房：SecretGardenRoom（秘密花园）
	 * 注意：必须在 RegularLevel.build() 布置房间之前过滤（本方法返回的即为待布置列表）。
	 *
	 * 同时注入事件房（仅第19层，18层不出现；已确认 Q15）：
	 *  - 19层必定刷新一个：木桩挑战房 / 赌徒房 随机二选一；
	 *  - 另有 25% 基础概率把另一种事件房也刷新出来（即 25% 概率同层两种各 1 个）。
	 *
	 * 炼金房（LaboratoryRoom）不在此处剔除：改由 Dungeon.labRoomNeeded() 在战火地带直接判定不生成，
	 * 避免它先占用本层特殊房槽位、再被移除造成的空位。
	 */
	@Override
	protected ArrayList<Room> initRooms() {
		ArrayList<Room> rooms = super.initRooms();
		Iterator<Room> it = rooms.iterator();
		while (it.hasNext()) {
			Room r = it.next();
			if (r instanceof PlantsRoom || r instanceof GrassyGraveRoom
					|| r instanceof GardenRoom || r instanceof SecretGardenRoom) {
				it.remove();
			}
		}

		//仅主线第19层（branch==0）：支线普通关（branch 3~6）的 depth 同样是19，但不属于这一层，不刷事件房
		if (Dungeon.depth == 19 && Dungeon.branch == 0) {
			//19层必定刷新一个事件房：木桩挑战房 / 赌徒房 随机二选一（18层不出现）
			boolean dummyFirst = Random.Int( 2 ) == 0;
			rooms.add( dummyFirst ? new DummyChallengeRoom() : new GamblerRoom() );

			//追加：另有 25% 基础概率把另一种事件房也刷新出来（即 25% 概率同层两种各 1 个）
			if (Random.Float() < 0.25f) {
				rooms.add( dummyFirst ? new GamblerRoom() : new DummyChallengeRoom() );
			}
		}

		return rooms;
	}

	@Override
	public String tileName( int tile ) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(WarWorldLevel.class, "water_name");
			case Terrain.HIGH_GRASS:
				return Messages.get(WarWorldLevel.class, "high_grass_name");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(WarWorldLevel.class, "region_deco_name");
			case Terrain.CUSTOM_DECO:
				//赌徒房：隔断矮墙（只阻挡移动、不遮挡视线）
				return Messages.get(WarWorldLevel.class, "divider_name");
			default:
				return super.tileName( tile );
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
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
				return Messages.get(WarWorldLevel.class, "statue_desc");
			case Terrain.BOOKSHELF:
				return Messages.get(WarWorldLevel.class, "bookshelf_desc");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(WarWorldLevel.class, "region_deco_desc");
			case Terrain.CUSTOM_DECO:
				//赌徒房：隔断矮墙
				return Messages.get(WarWorldLevel.class, "divider_desc");
			default:
				return super.tileDesc( tile );
		}
	}
}