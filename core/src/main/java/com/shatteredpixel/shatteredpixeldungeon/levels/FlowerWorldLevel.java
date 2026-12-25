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
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FlowerGreeter;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Hilo;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.NPC;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.CityPainter;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.ImpShopRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.entrance.EntranceRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.exit.ExitRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.SummoningTrap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 繁花世界（FlowerWorld）——矮人城市章节（16~17层）的主题变体。
 *
 * 当 {@link Dungeon#flowerWarCity()} 判定命中时，城市章节以本类生成：
 *  - 仅改变地图元素（地形/墙壁/水贴图）与背景音乐，其余全部沿用 {@link CityLevel}；
 *  - 怪物、房间布局（CityPainter）、陷阱池、Imp任务、16层商店零改动；
 *  - 草地/花丛铺装更茂密（非植被层时也有35%草地），保留植物房与植被层。
 */
public class FlowerWorldLevel extends CityLevel {

	// 林间来客：按新建的繁花和平层判定，不参与常规居民抽取、复活刷新或读档。
	static final float VISITOR_CHANCE = 0.20f;
	private static final long VISITOR_SALT = 0x464C4F574552454CL;
	private static final int VISITOR_DISTANCE = 6;

	@Override
	public void create() {
		super.create();
		// 在常规居民、希洛尔、道具和所有保底事件完成后再择位，不更改它们的随机流。
		if (Dungeon.depth != 16 || Dungeon.branch != 0) return;
		Random.pushGenerator(Dungeon.seedCurDepth() ^ VISITOR_SALT);
		try {
			int variant = rollVisitor();
			if (variant >= 0) placeVisitor(variant);
		} finally {
			Random.popGenerator();
		}
	}

	static int rollVisitor() {
		return Random.Float() < VISITOR_CHANCE ? Random.Int(FlowerGreeter.VISITOR_COUNT) : -1;
	}

	private void placeVisitor(int variant) {
		for (Mob mob : mobs) {
			if (mob instanceof FlowerGreeter && ((FlowerGreeter)mob).isVisitor()) return;
		}
		boolean[] keep = collectKeepCells();
		if (flowerDecos != null) {
			for (int i = 0; i < flowerDecos.length; i += 2) keep[flowerDecos[i]] = true;
		}
		int chosen = -1, valid = 0;
		// 等概率水塘抽样，仅使用可绕行的普通草坪或空地，避开任务/出入口房间。
		cells: for (int cell = 0; cell < length(); cell++) {
			if (keep[cell] || (map[cell] != Terrain.EMPTY && map[cell] != Terrain.GRASS)
					|| !passable[cell] || !openSpace[cell] || solid[cell] || avoid[cell]
					|| heaps.get(cell) != null
					|| plants.get(cell) != null || traps.get(cell) != null) continue;
			for (com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition area : transitions) {
				if (area.inside(cellToPoint(cell))) continue cells;
			}
			for (Mob mob : mobs) {
				int radius = mob instanceof FlowerGreeter || mob instanceof Hilo ? VISITOR_DISTANCE : 2;
				if (distance(cell, mob.pos) < radius) continue cells;
			}
			if (Random.Int(++valid) == 0) chosen = cell;
		}
		if (chosen == -1) return;
		FlowerGreeter guest = FlowerGreeter.visitor(variant);
		guest.pos = chosen;
		mobs.add(guest);
	}


	public static final String[] FLOWER_TRACK_LIST
			= new String[]{Assets.Music.FLOWER_1, Assets.Music.FLOWER_2, Assets.Music.FLOWER_3,
			Assets.Music.FLOWER_4, Assets.Music.FLOWER_5, Assets.Music.FLOWER_6};
	public static final float[] FLOWER_TRACK_CHANCES = new float[]{1f, 1f, 1f, 1f, 1f, 1f};

	@Override
	public void playLevelMusic() {
		//2026-11-16 无尽模式：旧循环的护符不应让新循环全程播放紧张音乐
		if (Statistics.amuletObtained && !Dungeon.endless){
			Music.INSTANCE.play(Assets.Music.CITY_TENSE, true);
		} else {
			Music.INSTANCE.playTracks(FLOWER_TRACK_LIST, FLOWER_TRACK_CHANCES, false);
		}
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_FLOWER;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_FLOWER;
	}

	/**
	 * 繁花世界：草地上开满花卉（草铺装更密），水塘减少。
	 */
	@Override
	protected Painter painter() {
		return new CityPainter()
				.setWater(feeling == Feeling.WATER ? 0.90f : 0.30f, 4)
				.setGrass(feeling == Feeling.GRASS ? 0.80f : 0.35f, 3)
				.setTraps(nTraps(), trapClasses(), trapChances());
	}

	/**
	 * 繁花世界·第16层：没有任何怪物（和平层）。
	 * 三个层面彻底杜绝出怪：
	 *  - 生成期：只保留友好NPC（NPC基类，含神秘商人/巨魔锻造师），其余全部清除（含中立怪如巨剑守卫、
	 *    黑暗机器人等稀有补位怪、可疑宝箱房伪装的宝箱怪）；
	 *  - 运行期：不注册刷怪器（addRespawner 返回 null），不会随时间刷怪；
	 *  - 陷阱：陷阱池剔除召唤陷阱。
	 * 额外刷新3~4个会打招呼的精灵/村民（FlowerGreeter）。
	 */
	@Override
	protected void createMobs() {
		if (Dungeon.depth != 16) {
			super.createMobs();
			//2026-10-25 魅力：繁花地带（16、17 层）各必定出现一个希洛尔
			if (Dungeon.depth == 17) spawnHilo();
			return;
		}
		super.createMobs();
		//清除全部非友好NPC单位（敌对 + 中立怪都清）
		for (Mob m : mobs.toArray(new Mob[0])) {
			if (!(m instanceof NPC) && !(m instanceof FlowerGreeter) && !(m instanceof Hilo)) {
				mobs.remove(m);
			}
		}
		spawnFlowerGreeters();
		spawnHilo();
	}

	/** 第16层：不注册刷怪器——彻底杜绝运行期刷怪。 */
	@Override
	public Actor addRespawner() {
		if (Dungeon.depth == 16) return null;
		return super.addRespawner();
	}

	/** 第16层陷阱池：剔除召唤陷阱（会刷怪）。 */
	@Override
	protected Class<?>[] trapClasses() {
		if (Dungeon.depth != 16) return super.trapClasses();
		ArrayList<Class<?>> list = new ArrayList<>();
		for (Class<?> c : super.trapClasses()) {
			if (c == SummoningTrap.class) continue;
			list.add(c);
		}
		return list.toArray(new Class<?>[0]);
	}

	@Override
	protected float[] trapChances() {
		if (Dungeon.depth != 16) return super.trapChances();
		Class<?>[] classes = super.trapClasses();
		float[] chances = super.trapChances();
		ArrayList<Float> list = new ArrayList<>();
		for (int i = 0; i < classes.length && i < chances.length; i++) {
			if (classes[i] == SummoningTrap.class) continue;
			list.add(chances[i]);
		}
		float[] res = new float[list.size()];
		for (int i = 0; i < res.length; i++) res[i] = list.get(i);
		return res;
	}

	/**
	 * 第16层地形更平坦：除地图外墙与特殊房间（特殊/秘密/商店/任务/出入口房间）外，
	 * 普通房间的隔墙一律打通为草地，形成开阔的繁花草原；打通后重新补种草丛（避免"草原没草"）。
	 */
	@Override
	protected boolean build() {
		if (!super.build()) return false;
		if (Dungeon.depth == 16) {
			openUpLayout();
			buildFlagMaps(); //打开地形后重建 passable/solid：否则补种花草仍读到打开前的旧快照，新开阔地永无草无花
			repaintGrass();
			placeFlowerDecos();
		}
		return true;
	}

	/** 需要保留墙体的区域标记（地图外墙另行判断；这里标记所有特殊房间范围）。 */
	private boolean[] collectKeepCells() {
		final int w = width();
		final int h = height();
		boolean[] keep = new boolean[length()];
		for (Room r : rooms) {
			boolean keepRoom = !(r instanceof StandardRoom)
					|| r instanceof EntranceRoom || r instanceof ExitRoom
					|| r instanceof ImpShopRoom;
			if (!keepRoom) continue;
			for (int y = Math.max(0, r.top); y <= Math.min(h - 1, r.bottom); y++) {
				for (int x = Math.max(0, r.left); x <= Math.min(w - 1, r.right); x++) {
					keep[x + y * w] = true;
				}
			}
		}
		return keep;
	}

	/** 打通普通房间的隔墙（保留外墙与特殊房间范围），同时清理无墙浮门并回填被特殊房围死的外圈死角。 */
	private void openUpLayout() {
		final int w = width();
		final int h = height();
		boolean[] keep = collectKeepCells();
		for (int cell = 0; cell < length(); cell++) {
			int x = cell % w, y = cell / w;
			if (keep[cell] || x == 0 || y == 0 || x == w - 1 || y == h - 1) continue;
			int t = map[cell];
			if (t == Terrain.WALL || t == Terrain.WALL_DECO
					|| t == Terrain.DOOR || t == Terrain.OPEN_DOOR || t == Terrain.SECRET_DOOR) {
				map[cell] = Terrain.EMPTY;
			}
		}

		// 若两间普通房拆墙后，keep 房外框边缘上仍残留无墙框的孤立门（四面均无墙），一并清成空地
		for (int cell = 0; cell < length(); cell++) {
			int x = cell % w, y = cell / w;
			if (x <= 0 || y <= 0 || x >= w - 1 || y >= h - 1) continue;
			int t = map[cell];
			if (t != Terrain.DOOR && t != Terrain.OPEN_DOOR && t != Terrain.SECRET_DOOR) continue;
			boolean hasWall = isFrameWall(map[cell - 1]) || isFrameWall(map[cell + 1])
					|| isFrameWall(map[cell - w]) || isFrameWall(map[cell + w]);
			if (!hasWall) {
				map[cell] = Terrain.EMPTY;
			}
		}

		// 回填被 keep 房间与边界夹死的外圈不可达空地，防止出现成片不可达草地或把 NPC/花朵刷进死角
		int ent = entrance();
		if (ent >= 0 && ent < length()) {
			boolean[] reachable = new boolean[length()];
			java.util.ArrayDeque<Integer> q = new java.util.ArrayDeque<>();
			reachable[ent] = true;
			q.addLast(ent);
			int[] dx = {-1, 0, 1, -1, 1, -1, 0, 1};
			int[] dy = {-1, -1, -1, 0, 0, 1, 1, 1};
			while (!q.isEmpty()) {
				int cur = q.removeFirst();
				int cx = cur % w, cy = cur / w;
				for (int i = 0; i < 8; i++) {
					int nx = cx + dx[i], ny = cy + dy[i];
					if (nx < 0 || ny < 0 || nx >= w || ny >= h) continue;
					int next = nx + ny * w;
					if (reachable[next]) continue;
					int nt = map[next];
					boolean ok = (Terrain.flags[nt] & Terrain.PASSABLE) != 0
							|| nt == Terrain.CHASM || nt == Terrain.TRAP || nt == Terrain.WELL
							|| nt == Terrain.DOOR || nt == Terrain.OPEN_DOOR || nt == Terrain.SECRET_DOOR
							|| nt == Terrain.LOCKED_DOOR || nt == Terrain.CRYSTAL_DOOR || nt == Terrain.HERO_LKD_DR
							|| nt == Terrain.BARRICADE || nt == Terrain.BOOKSHELF;
					if (!ok) continue;
					reachable[next] = true;
					q.addLast(next);
				}
			}
			for (int cell = 0; cell < length(); cell++) {
				if (keep[cell] || reachable[cell]) continue;
				int x = cell % w, y = cell / w;
				if (x <= 0 || y <= 0 || x >= w - 1 || y >= h - 1) continue;
				if (map[cell] != Terrain.WALL && map[cell] != Terrain.WALL_DECO) {
					map[cell] = Terrain.WALL;
				}
			}
		}
	}

	private static boolean isFrameWall(int t) {
		return t == Terrain.WALL || t == Terrain.WALL_DECO || t == Terrain.BOOKSHELF;
	}

	/**
	 * 平坦化后重新补种草丛：对敞开区域做一次与引擎同规则的草地散布
	 * （Patch 斑块 + 邻接密度决定高草比例），保证草原上有成片高草；
	 * 特殊房间范围内不补种（保持房间原貌）。
	 */
	private void repaintGrass() {
		boolean[] keep = collectKeepCells();
		boolean[] grass = Patch.generate(width(), height(), 0.42f, 3, true);
		for (int cell = 0; cell < length(); cell++) {
			if (!grass[cell] || keep[cell]) continue;
			if (map[cell] != Terrain.EMPTY) continue;
			if (!passable[cell] || solid[cell]) continue;
			int count = 1;
			for (int n : PathFinder.NEIGHBOURS8) {
				int c = cell + n;
				if (c >= 0 && c < length() && grass[c]) count++;
			}
			map[cell] = Random.Float() < count / 12f ? Terrain.HIGH_GRASS : Terrain.GRASS;
		}
	}

	//**************************** 花朵装饰物（带飘动动画） ****************************

	//花朵装饰物数据：[格号, 种类, 格号, 种类, ...]（随关卡存档）
	private int[] flowerDecos;
	private static final String FLOWER_DECOS = "flower_decos";

	private void placeFlowerDecos() {
		boolean[] keep = collectKeepCells();
		ArrayList<Integer> cells = new ArrayList<>();
		for (int cell = 0; cell < length(); cell++) {
			if (!passable[cell] || solid[cell]) continue;
			if (map[cell] != Terrain.EMPTY && map[cell] != Terrain.GRASS
					&& map[cell] != Terrain.HIGH_GRASS && map[cell] != Terrain.FURROWED_GRASS) continue;
			if (keep[cell]) continue;
			if (cell == entrance() || cell == exit()) continue;
			if (heaps.get(cell) != null || plants.get(cell) != null || traps.get(cell) != null) continue;
			cells.add(cell);
		}
		Random.shuffle(cells);
		int count = Math.min(cells.size(), 10 + Random.Int(6)); //10~15朵
		flowerDecos = new int[count * 2];
		for (int i = 0; i < count; i++) {
			flowerDecos[i * 2] = cells.get(i);
			flowerDecos[i * 2 + 1] = Random.Int(4); //4种花
		}
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (flowerDecos != null) bundle.put(FLOWER_DECOS, flowerDecos);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(FLOWER_DECOS)) flowerDecos = bundle.getIntArray(FLOWER_DECOS);
	}

	@Override
	public Group addVisuals() {
		super.addVisuals();
		if (flowerDecos != null && flowerDecos.length >= 2) {
			TextureFilm film = new TextureFilm(Assets.Environment.FLOWERS_DECO, 16, 16);
			for (int i = 0; i + 1 < flowerDecos.length; i += 2) {
				SwayFlower flower = new SwayFlower(film, flowerDecos[i + 1]);
				PointF p = DungeonTilemap.tileCenterToWorld(flowerDecos[i]);
				int jitter = (flowerDecos[i] * 7 % 3) - 1; //确定性的微小高度扰动
				flower.x = p.x - 8;
				flower.y = p.y - 8 + jitter;
				visuals.add(flower);
			}
		}
		return visuals;
	}

	/** 草坪花朵装饰：4帧循环的轻微飘动（摆头+茎弯曲）。 */
	public static class SwayFlower extends MovieClip {

		public SwayFlower(TextureFilm film, int type) {
			super(Assets.Environment.FLOWERS_DECO);
			int base = type * 4;
			MovieClip.Animation anim = new MovieClip.Animation(3, true).frames(
					film.get(base), film.get(base + 1), film.get(base + 2), film.get(base + 3));
			play(anim);
			//错开相位，避免所有花同步摆动
			frameTimer = Random.Float(anim.delay) + type * 0.05f;
		}
	}

	/** 第16层友好NPC：3~4个精灵/村民，彼此尽量分散（间隔≥6格）。 */
	private void spawnFlowerGreeters() {
		int count = Random.IntRange(3, 4);
		int placed = 0;
		int tries = 0;
		while (placed < count && tries < 80) {
			tries++;
			FlowerGreeter greeter = new FlowerGreeter(Random.Int(4));
			int cell = randomRespawnCell(greeter);
			if (cell == -1) break;
			boolean tooClose = false;
			for (Mob m : mobs) {
				if (m instanceof FlowerGreeter && distance(cell, m.pos) < 6) {
					tooClose = true;
					break;
				}
			}
			if (tooClose) continue;
			greeter.pos = cell;
			greeter.state = greeter.PASSIVE;
			mobs.add(greeter);
			placed++;
		}
	}

	/** 2026-10-25 魅力：必定刷出一个希洛尔（优先 randomRespawnCell，失败则全图扫描兜底）。 */
	private void spawnHilo() {
		Hilo hilo = new Hilo();
		int cell = -1;
		for (int tries = 0; tries < 80 && cell == -1; tries++) {
			cell = randomRespawnCell(hilo);
		}
		if (cell == -1) {
			for (int c = 0; c < length(); c++) {
				if (!passable[c] || solid[c]) continue;
				if (c == entrance() || c == exit()) continue;
				if (Actor.findChar(c) != null) continue;
				boolean occupied = false;
				for (Mob m : mobs) {
					if (m.pos == c) { occupied = true; break; }
				}
				if (occupied) continue;
				if (heaps.get(c) != null || plants.get(c) != null || traps.get(c) != null) continue;
				cell = c;
				break;
			}
		}
		if (cell == -1) return;
		hilo.pos = cell;
		hilo.state = hilo.PASSIVE;
		mobs.add(hilo);
	}

	@Override
	public String tileName( int tile ) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(FlowerWorldLevel.class, "water_name");
			case Terrain.HIGH_GRASS:
				return Messages.get(FlowerWorldLevel.class, "high_grass_name");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(FlowerWorldLevel.class, "region_deco_name");
			default:
				return super.tileName( tile );
		}
	}

	@Override
	public String tileDesc(int tile) {
		switch (tile) {
			case Terrain.ENTRANCE:
			case Terrain.ENTRANCE_SP:
				return Messages.get(FlowerWorldLevel.class, "entrance_desc");
			case Terrain.EXIT:
				return Messages.get(FlowerWorldLevel.class, "exit_desc");
			case Terrain.WALL_DECO:
			case Terrain.EMPTY_DECO:
				return Messages.get(FlowerWorldLevel.class, "deco_desc");
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
				return Messages.get(FlowerWorldLevel.class, "statue_desc");
			case Terrain.BOOKSHELF:
				return Messages.get(FlowerWorldLevel.class, "bookshelf_desc");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(FlowerWorldLevel.class, "region_deco_desc");
			default:
				return super.tileDesc( tile );
		}
	}
}