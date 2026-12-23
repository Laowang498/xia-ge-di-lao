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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfLeader;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Necromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldVillager;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.WarriorVillager;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.story.CutsceneDirector;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTileSheet;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.watabou.noosa.Tilemap;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

/**
 * 战火世界·第18层 —— 火焰转化剧情层（FlameTransition）。
 *
 * 玩家初入时整层以「繁花世界」外观呈现（以自定义贴图覆盖层逐格重绘地面/墙体的繁花素材），
 * 进层自动演出（进层即音乐停止）：
 *   中央亡灵法师烟雾出场 → 先后向地图左缘上/下两端发射两枚魔法飞弹 →
 *   火焰自左向右逐列燃起（真实火焰 Fire，可站立的空格皆燃；玩家格与初始怪物格不点燃）→
 *   繁花覆盖层逐列移除（地形与墙壁逐列露出战火素材）→ 剧情NPC（精灵/村民战士）被火吞噬 →
 *   演出完毕后：火焰熄灭、初始怪物显型解冻、剩余剧情NPC保底消散、播放战火BGM。
 *
 * 转化结果永久存档（{@link Statistics#flameWorldConverted}）：此后进出该层不再重播演出。
 * 规则对照：玩家演出期间免伤（无回合流逝+玩家格不点火）；初始怪物隐身、冻结、不被火烧；
 * 禁用黑雾（DARK感受，见 {@link Level#create()}）。
 */
public class FlameTransitionLevel extends WarWorldLevel {

	//繁花覆盖层（customTerrain=地面/水，customWalls=墙体）
	private FlowerGroundVisuals flowerGround;
	private FlowerWallVisuals  flowerWalls;

	//演出状态
	private boolean cutsceneScheduled = false;
	private boolean cutsceneActive = false;

	//被冻结的初始怪物（记录原状态，演出完毕恢复）
	private final ArrayList<Mob> frozenMobs = new ArrayList<>();
	private final ArrayList<Mob.AiState> frozenStates = new ArrayList<>();

	//剧情NPC（精灵/村民战士）
	private final ArrayList<Mob> storyNpcs = new ArrayList<>();

	//亡灵法师（剧情替身）
	private Mob caster;

	//**************************** 音乐与演出触发 ****************************

	/**
	 * 战火世界18层：无雾——英雄的视野永远覆盖全图（含未探索区域），迷雾层因此完全透明。
	 * 仅对英雄生效：绝不能影响怪物视野判定（否则怪物会全图索敌）。
	 */
	@Override
	public void updateFieldOfView(Char c, boolean[] fieldOfView) {
		super.updateFieldOfView(c, fieldOfView);
		if (Dungeon.hero != null && c == Dungeon.hero) {
			for (int i = 0; i < fieldOfView.length; i++) {
				fieldOfView[i] = true;
			}
			// 迷雾层同时参考 visited/mapped，一并置真，避免读档后回退成"淡雾"
			for (int i = 0; i < visited.length; i++) {
				visited[i] = true;
				mapped[i] = true;
			}
		}
	}

	@Override
	public void playLevelMusic() {
		if (Statistics.flameWorldConverted) {
			//已转化（或重进）：正常播放战火BGM
			super.playLevelMusic();
			return;
		}
		//未转化：进层即音乐停止，随后自动演出（演出完成后播放战火BGM）
		Music.INSTANCE.stop();
		scheduleCutscene();
	}

	private void scheduleCutscene() {
		if (cutsceneScheduled || cutsceneActive) return;
		cutsceneScheduled = true;
		//Window/特效构造必须发生在渲染线程（GameScene 构造完成后下一帧执行）
		com.watabou.noosa.Game.runOnRenderThread(this::startFlameCutscene);
	}

	//**************************** 覆盖层 ****************************

	@Override
	protected boolean build() {
		if (!super.build()) return false;
		addFlowerOverlaysIfNeeded();
		return true;
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		//兜底：未转化的存档读回时确保覆盖层在列表内（场景构建时会自动创建并显示）
		addFlowerOverlaysIfNeeded();
	}

	/** 未转化时确保繁花覆盖层已加入关卡列表（重复调用安全）。 */
	private void addFlowerOverlaysIfNeeded() {
		if (Statistics.flameWorldConverted) return;
		boolean hasGround = false, hasWalls = false;
		for (CustomTilemap c : customTerrain) if (c instanceof FlowerGroundVisuals) { flowerGround = (FlowerGroundVisuals) c; hasGround = true; }
		for (CustomTilemap c : customWalls)   if (c instanceof FlowerWallVisuals)  { flowerWalls  = (FlowerWallVisuals)  c; hasWalls  = true; }
		if (!hasGround) {
			flowerGround = new FlowerGroundVisuals();
			flowerGround.setRect(0, 0, width(), height());
			customTerrain.add(flowerGround);
		}
		if (!hasWalls) {
			flowerWalls = new FlowerWallVisuals();
			flowerWalls.setRect(0, 0, width(), height());
			customWalls.add(flowerWalls);
		}
	}

	private void removeFlowerOverlays() {
		if (flowerGround != null) {
			flowerGround.dispose();
			customTerrain.remove(flowerGround);
			flowerGround = null;
		}
		if (flowerWalls != null) {
			flowerWalls.dispose();
			customWalls.remove(flowerWalls);
			flowerWalls = null;
		}
	}

	//**************************** 演出主流程 ****************************

	private void startFlameCutscene() {
		if (Statistics.flameWorldConverted || cutsceneActive) return;
		//读档兜底：清除上一轮演出遗留在存档里的剧情NPC/亡灵法师（否则会被当初始怪物解冻成常驻怪）
		purgeCutsceneActors();
		//中途强退重进的兜底：清掉可能残留在存档里的火焰
		clearAllFire();
		cutsceneActive = true;
		cutsceneScheduled = false;

		//覆盖层应已随场景创建（build/restore 时加入列表）；极端情况下可能缺失，退化演出但不报错
		addFlowerOverlaysIfNeeded();

		//0) 揭开全图迷雾：镜头平移经过的区域不再漆黑（未探索区域原先为纯黑，玩家会以为卡死）
		revealFloor();

		//1) 冻结初始怪物：隐身 + 冻结 + 不被火烧（记录原状态）
		frozenMobs.clear();
		frozenStates.clear();
		for (Mob m : mobs.toArray(new Mob[0])) {
			frozenMobs.add(m);
			frozenStates.add(m.state);
			m.state = m.PASSIVE;
			if (m.sprite != null) {
				m.sprite.visible = false;
				//无雾模式下 heroFOV 全图可见，必须用 alpha 才能真正隐身
				m.sprite.alpha(0f);
			}
		}

		//2) 刷剧情NPC（4~6只精灵/村民战士，原地站立、不交互）
		spawnStoryNpcs();

		//3) 亡灵法师就位（地图中央附近的开阔空地，烟雾出场）
		caster = null;
		int casterCell = findCasterCell();
		if (casterCell != -1) {
			Necromancer n = new Necromancer();
			n.pos = casterCell;
			n.state = n.PASSIVE;
			GameScene.add(n, 1);
			Buff.affect(n, CutsceneActor.class); //标记：读档后可识别并清除
			if (n.sprite != null) n.sprite.visible = false; //先隐形，待烟雾出场步骤再显示
			caster = n;
		}

		//4) A/B点：地图左缘的上/下两端
		final int pointA = findLeftEdgeCell(1f / 3f);
		final int pointB = findLeftEdgeCell(2f / 3f);

		//5) 时间轴编排
		final CutsceneDirector director = new CutsceneDirector();

		final int casterPos = casterCell;
		if (caster != null) {
			director.addStep(0.6f, () -> CutsceneDirector.panCameraTo(casterPos, 4f), null);
			director.addStep(0.5f, () -> {
				if (caster != null && caster.sprite != null) {
					caster.sprite.visible = true;
					caster.sprite.visibleOutOfFFOV = true; //镜头平移经过时可见
				}
				CutsceneDirector.smokeAt(casterPos);
			}, null);
		}

		//第一枚魔法飞弹 → A点
		director.addStep(1.0f, () -> fireMissileAt(pointA), null);
		//第二枚魔法飞弹 → B点
		director.addStep(1.2f, () -> fireMissileAt(pointB), null);
		//亡灵法师消失
		director.addStep(0.8f, this::vanishCaster, null);

		//逐列燃烧 + 逐列转化（每列约0.12秒）
		final int w = width();
		final int h = height();
		final int midRow = Math.max(0, h / 2);
		for (int col = 0; col < w; col++) {
			final int c = col;
			director.addStep(0.12f, () -> burnColumn(c), null);
			if (col % 5 == 0) {
				director.addStep(0f, () -> {
					revealFloor();
					CutsceneDirector.panCameraTo(c + midRow * w, 6f);
				}, null);
			}
		}

		//收尾：熄灭火焰、显型解冻、保底清场、播放战火BGM
		director.addStep(1.0f, this::finishFlameCutscene, null);

		director.onFinish(() -> cutsceneActive = false);

		director.start();
		GameScene.show(director);
		//兜底驱动：时间轴挂到场景特效层，不依赖 Window.update 被调用
		GameScene.effect(new CutsceneDirector.TimelineDriver(director));
	}

	/** 发射一枚魔法飞弹到指定格（亡灵法师施法动作）。 */
	private void fireMissileAt(int cell) {
		if (caster == null || caster.sprite == null || cell < 0) return;
		caster.sprite.zap(cell);
		MagicMissile.boltFromChar(caster.sprite.parent, MagicMissile.MAGIC_MISSILE,
				caster.sprite, cell, null);
		//落点火焰迸溅（左右两端是火线的起点）
		CellEmitter.get(cell).start(FlameParticle.FACTORY, 0.05f, 8);
		Sample.INSTANCE.play(Assets.Sounds.ZAP);
	}

	/** 亡灵法师施法完毕后消散（烟雾+传送音效）。 */
	private void vanishCaster() {
		if (caster == null) return;
		int p = caster.pos;
		CellEmitter.get(p).burst(Speck.factory(Speck.WOOL), 6);
		if (caster.sprite != null) caster.sprite.killAndErase();
		Sample.INSTANCE.play(Assets.Sounds.TELEPORT);
		Actor.remove(caster);
		mobs.remove(caster);
		caster = null;
	}

	/**
	 * 点燃一列：
	 *  - 可站立的空格种下真实火焰（跳过玩家所在格与初始怪物所在格）；
	 *  - 剧情NPC被火吞噬（立刻死亡）；
	 *  - 植物被烧掉；
	 *  - 无论地面还是墙壁，该列覆盖层同步移除（露出战火素材）。
	 */
	private void burnColumn(int col) {
		final int w = width();
		final int h = height();
		boolean anyFire = false;
		for (int y = 0; y < h; y++) {
			int cell = col + y * w;
			if (cell < 0 || cell >= length()) continue;
			int tile = map[cell];
			boolean burnable = passable[cell] && !solid[cell]
					&& tile != Terrain.WATER && tile != Terrain.CHASM;
			if (burnable
					&& cell != Dungeon.hero.pos
					&& !isProtectedMobCell(cell)) {
				Mob npc = storyNpcAt(cell);
				if (npc != null) killStoryNpc(npc);
				Plant plant = plants.get(cell);
				if (plant != null) plant.wither();
				GameScene.add(Blob.seed(cell, 4, Fire.class));
				anyFire = true;
			}
			convertCellVisual(cell);
		}
		if (anyFire && col % 3 == 0) {
			Sample.INSTANCE.play(Assets.Sounds.BURNING);
		}
	}

	/** 移除该格的繁花覆盖（露出底层战火素材）。 */
	private void convertCellVisual(int cell) {
		if (flowerGround != null) flowerGround.hideCell(cell);
		if (flowerWalls != null) flowerWalls.hideCell(cell);
	}

	/**
	 * 演出用揭示：把全图标记为已探明（visited+mapped）并刷新迷雾。
	 * 未探明区域在迷雾层是纯黑（0xFF000000），镜头平移过去会是一整片黑屏；
	 * 揭示后为"已知区域"的暗色外观，地形与火焰清晰可见。
	 * 注意：不修改 heroFOV，避免 afterObserve 把演出期间隐藏的怪物重新显示出来。
	 */
	private void revealFloor() {
		int len = length();
		for (int i = 0; i < len; i++) {
			visited[i] = true;
			mapped[i] = true;
		}
		GameScene.updateFog();
	}

	/** 该格是否是初始怪物（受保护，不被火烧）所在格。 */
	private boolean isProtectedMobCell(int cell) {
		for (Mob m : frozenMobs) {
			if (m != null && m.isAlive() && m.pos == cell) return true;
		}
		return false;
	}

	//**************************** 收尾 ****************************

	private void finishFlameCutscene() {
		//1) 熄灭全部火焰（含中途残留）
		clearAllFire();
		//2) 保底：地图完全转化后剩余剧情NPC全部死亡
		for (Mob npc : new ArrayList<>(storyNpcs)) {
			if (npc.isAlive()) npc.die(npc);
		}
		storyNpcs.clear();
		//3) 初始怪物显型、解冻（恢复原状态）
		for (int i = 0; i < frozenMobs.size(); i++) {
			Mob m = frozenMobs.get(i);
			if (m == null || !m.isAlive()) continue;
			Mob.AiState st = frozenStates.get(i);
			//中途强退存档的兜底：上次演出冻结时存档的怪物状态为 PASSIVE，恢复为睡眠避免永久被动
			if (st == m.PASSIVE) st = m.SLEEPING;
			m.state = st;
			if (m.sprite != null) {
				m.sprite.visible = true;
				m.sprite.alpha(1f);
			}
		}
		frozenMobs.clear();
		frozenStates.clear();
		//4) 覆盖层回收（逐列燃烧理论上已清空，这里兜底移除）
		removeFlowerOverlays();
		//5) 标记转化完成（存档持久），播放战火BGM
		Statistics.flameWorldConverted = true;
		super.playLevelMusic();
		//6) 全图刷新 + 镜头回到玩家
		GameScene.updateMap();
		Dungeon.observe();
		CutsceneDirector.panCameraTo(Dungeon.hero.pos, 3f);
	}

	/** 熄灭全部火焰：清空 Fire 光焰体积（BlobEmitter 不再发射，回合推进时自然不存在）。 */
	private void clearAllFire() {
		Fire fire = (Fire) Dungeon.level.blobs.get(Fire.class);
		if (fire == null || fire.cur == null) return;
		for (int i = 0; i < fire.cur.length; i++) {
			fire.cur[i] = 0;
		}
		fire.volume = 0;
	}

	//**************************** 剧情NPC ****************************

	/** 演出单位标记：随存档保存，读档后据此识别并清除上一轮遗留的剧情NPC/亡灵法师。 */
	public static class CutsceneActor extends Buff {
		{ revivePersists = false; }
		@Override
		public boolean act() {
			spend( TICK ); //常驻标记，不自行消失
			return true;
		}
	}

	/** 清除上一轮演出遗留在存档里的剧情单位（标记 Buff 可跨读档识别）。 */
	private void purgeCutsceneActors() {
		ArrayList<Char> leftovers = new ArrayList<>();
		for (Char c : Actor.chars()) {
			if (c.buff( CutsceneActor.class ) != null) leftovers.add( c );
		}
		for (Char c : leftovers) {
			if (c.sprite != null) c.sprite.killAndErase();
			Actor.remove( c );
			mobs.remove( c );
		}
		storyNpcs.clear();
		caster = null;
	}

	private void spawnStoryNpcs() {
		final int count = 4 + Random.Int(3); //4~6只
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int cell = 0; cell < length(); cell++) {
			if (!passable[cell] || solid[cell]) continue;
			if (map[cell] == Terrain.WATER || map[cell] == Terrain.CHASM) continue;
			if (cell == entrance() || cell == exit()) continue;
			if (cell == Dungeon.hero.pos) continue;
			if (Actor.findChar(cell) != null) continue;
			candidates.add(cell);
		}
		Random.shuffle(candidates);
		int placed = 0;
		for (int cell : candidates) {
			if (placed >= count) break;
			Mob npc;
			switch (Random.Int(4)) {
				case 0: default: npc = new ElfArcher(); break;
				case 1: npc = new ElfLeader(); break;
				case 2: npc = new WarriorVillager(); break;
				case 3: npc = new ShieldVillager(); break;
			}
			npc.pos = cell;
			npc.state = npc.PASSIVE;
			GameScene.add(npc, 1);
			Buff.affect(npc, CutsceneActor.class); //标记：读档后可识别并清除
			if (npc.sprite != null) npc.sprite.visibleOutOfFFOV = true; //镜头平移经过时可见
			storyNpcs.add(npc);
			placed++;
		}
	}

	private Mob storyNpcAt(int cell) {
		for (Mob npc : storyNpcs) {
			if (npc != null && npc.isAlive() && npc.pos == cell) return npc;
		}
		return null;
	}

	/** 剧情NPC被火焰吞噬：立刻死亡（播放死亡动画）。 */
	private void killStoryNpc(Mob npc) {
		if (npc == null || !npc.isAlive()) return;
		CellEmitter.get(npc.pos).start(FlameParticle.FACTORY, 0.06f, 6);
		npc.die(npc);
	}

	//**************************** 位置解析 ****************************

	/**
	 * 亡灵法师站位：地图中央附近的「大块开阔空地」（优先7x7、其次5x5的连续可站立空间），
	 * 且绝不落在任何事件房间（特殊/秘密/商店等非普通房间）内。
	 */
	private int findCasterCell() {
		final int w = width();
		final int h = height();
		final int cx = w / 2, cy = h / 2;
		int best = -1;
		double bestScore = Double.MAX_VALUE;
		for (int radius = 3; radius >= 2 && best == -1; radius--) {
			int need = (2 * radius + 1) * (2 * radius + 1) - 4; //允许极少量缺口
			for (int cell = 0; cell < length(); cell++) {
				if (!passable[cell] || solid[cell]) continue;
				if (map[cell] == Terrain.WATER || map[cell] == Terrain.CHASM) continue;
				if (Actor.findChar(cell) != null) continue;
				if (inEventRoom(cell)) continue;
				int open = openSpaceCount(cell, radius);
				if (open < need) continue;
				int dx = (cell % w) - cx;
				int dy = (cell / w) - cy;
				double score = Math.sqrt(dx * dx + dy * dy) - open * 0.35; //近中心 + 越开阔越好
				if (score < bestScore) {
					bestScore = score;
					best = cell;
				}
			}
		}
		if (best == -1) best = findCenterStandableCell();
		return best;
	}

	/** 以 cell 为中心、半径 radius 的方形区域内可站立（非墙）格子数。 */
	private int openSpaceCount(int cell, int radius) {
		final int w = width();
		final int h = height();
		int x0 = cell % w, y0 = cell / w;
		int count = 0;
		for (int y = y0 - radius; y <= y0 + radius; y++) {
			for (int x = x0 - radius; x <= x0 + radius; x++) {
				if (x < 0 || y < 0 || x >= w || y >= h) continue;
				int c = x + y * w;
				if (passable[c] && !solid[c]) count++;
			}
		}
		return count;
	}

	/** 该格是否位于事件房间（非普通房间：特殊/秘密/商店/任务/出入口等）内。 */
	private boolean inEventRoom(int cell) {
		Point p = cellToPoint(cell);
		for (Room r : rooms) {
			if (r instanceof StandardRoom) continue; //普通房间不算事件房
			if (r.inside(p)) return true;
		}
		return false;
	}

	/** 兜底：地图中央附近最近的可站立空格。 */
	private int findCenterStandableCell() {
		final int w = width();
		final int cx = w / 2, cy = height() / 2;
		int best = -1;
		int bestD = Integer.MAX_VALUE;
		for (int cell = 0; cell < length(); cell++) {
			if (!passable[cell] || solid[cell]) continue;
			if (map[cell] == Terrain.WATER || map[cell] == Terrain.CHASM) continue;
			if (Actor.findChar(cell) != null) continue;
			int dx = (cell % w) - cx;
			int dy = (cell / w) - cy;
			int d = dx * dx + dy * dy;
			if (d < bestD) { bestD = d; best = cell; }
		}
		return best;
	}

	/** 地图左缘（最左可站立列）在目标高度附近的空格：A/B两点。 */
	private int findLeftEdgeCell(float yFrac) {
		final int w = width();
		final int h = height();
		final int targetY = Math.max(1, Math.min(h - 2, Math.round(h * yFrac)));
		for (int col = 1; col < w; col++) {
			for (int dy = 0; dy <= 4; dy++) {
				int[] rows = (dy == 0) ? new int[]{targetY} : new int[]{targetY - dy, targetY + dy};
				for (int sy : rows) {
					if (sy < 0 || sy >= h) continue;
					int cell = col + sy * w;
					if (passable[cell] && !solid[cell]
							&& map[cell] != Terrain.WATER && map[cell] != Terrain.CHASM) {
						return cell;
					}
				}
			}
		}
		return entrance();
	}

	//**************************** 繁花覆盖层实现 ****************************

	/**
	 * 繁花·地面覆盖层：与 {@link com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTerrainTilemap}
	 * 相同的自动拼接逻辑，逐格显示繁花图集的地面/水/门/墙脚/抬升物。
	 * 转化时 hideCell(cell) 移除该格覆盖，露出底层战火图集。
	 */
	public static class FlowerGroundVisuals extends CustomTilemap {

		private int[] data;

		{
			texture = Assets.Environment.TILES_FLOWER;
		}

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			final int[] map = Dungeon.level.map;
			final int w = Dungeon.level.width();
			final int len = Dungeon.level.length();
			int[] d = new int[tileW * tileH];
			for (int pos = 0; pos < len && pos < d.length; pos++) {
				int tile = map[pos];
				int visual = DungeonTileSheet.directVisuals.get(tile, -1);
				if (visual != -1) {
					d[pos] = DungeonTileSheet.getVisualWithAlts(visual, pos);
					continue;
				}
				if (tile == Terrain.WATER) {
					d[pos] = DungeonTileSheet.stitchWaterTile(
							map[pos + PathFinder.CIRCLE4[0]],
							map[pos + PathFinder.CIRCLE4[1]],
							map[pos + PathFinder.CIRCLE4[2]],
							map[pos + PathFinder.CIRCLE4[3]]);
					continue;
				}
				if (tile == Terrain.CHASM) {
					d[pos] = DungeonTileSheet.stitchChasmTile(pos > w ? map[pos - w] : -1);
					continue;
				}
				if (DungeonTileSheet.doorTile(tile)) {
					d[pos] = DungeonTileSheet.getRaisedDoorTile(tile, map[pos - w]);
				} else if (DungeonTileSheet.wallStitcheable(tile)) {
					d[pos] = DungeonTileSheet.getRaisedWallTile(
							tile, pos,
							(pos + 1) % w != 0 ? map[pos + 1] : -1,
							pos + w < len ? map[pos + w] : -1,
							pos % w != 0 ? map[pos - 1] : -1);
				} else if (tile == Terrain.STATUE) {
					d[pos] = DungeonTileSheet.RAISED_STATUE;
				} else if (tile == Terrain.STATUE_SP) {
					d[pos] = DungeonTileSheet.RAISED_STATUE_SP;
				} else if (tile == Terrain.REGION_DECO) {
					d[pos] = DungeonTileSheet.RAISED_REGION_DECO;
				} else if (tile == Terrain.REGION_DECO_ALT) {
					d[pos] = DungeonTileSheet.RAISED_REGION_DECO_ALT;
				} else if (tile == Terrain.ALCHEMY) {
					d[pos] = DungeonTileSheet.RAISED_ALCHEMY_POT;
				} else if (tile == Terrain.BARRICADE) {
					d[pos] = DungeonTileSheet.RAISED_BARRICADE;
				} else if (tile == Terrain.HIGH_GRASS) {
					d[pos] = DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.RAISED_HIGH_GRASS, pos);
				} else if (tile == Terrain.FURROWED_GRASS) {
					d[pos] = DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.RAISED_FURROWED_GRASS, pos);
				} else {
					d[pos] = -1;
				}
			}
			data = d;
			v.map(d, w);
			return v;
		}

		/** 移除单格覆盖（转化）。 */
		public void hideCell(int cell) {
			if (data != null && cell >= 0 && cell < data.length) {
				data[cell] = -1;
				if (vis != null) vis.updateMapCell(cell);
			}
		}

		/** 回收整个覆盖层。 */
		public void dispose() {
			if (vis != null) {
				vis.killAndErase();
				vis = null;
			}
		}
	}

	/**
	 * 繁花·墙体覆盖层：与 {@link com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonWallsTilemap}
	 * 相同的自动拼接逻辑，逐格显示繁花图集的墙体（内部墙/悬垂/侧门/装饰墙）。
	 */
	public static class FlowerWallVisuals extends CustomTilemap {

		private int[] data;

		{
			texture = Assets.Environment.TILES_FLOWER;
		}

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			final int[] map = Dungeon.level.map;
			final int w = Dungeon.level.width();
			final int len = Dungeon.level.length();
			int[] d = new int[tileW * tileH];
			for (int pos = 0; pos < len && pos < d.length; pos++) {
				int tile = map[pos];
				int visual = -1;
				if (DungeonTileSheet.wallStitcheable(tile)) {
					if (pos + w < len && !DungeonTileSheet.wallStitcheable(map[pos + w])) {
						if (map[pos + w] == Terrain.DOOR) {
							visual = DungeonTileSheet.DOOR_SIDEWAYS;
						} else if (map[pos + w] == Terrain.LOCKED_DOOR) {
							visual = DungeonTileSheet.DOOR_SIDEWAYS_LOCKED;
						} else if (map[pos + w] == Terrain.HERO_LKD_DR) {
							visual = DungeonTileSheet.DOOR_SIDEWAYS_LOCKED;
						} else if (map[pos + w] == Terrain.CRYSTAL_DOOR) {
							visual = DungeonTileSheet.DOOR_SIDEWAYS_CRYSTAL;
						} else if (map[pos + w] == Terrain.OPEN_DOOR) {
							visual = DungeonTileSheet.NULL_TILE;
						}
					} else {
						visual = DungeonTileSheet.stitchInternalWallTile(
								tile,
								(pos + 1) % w != 0 ? map[pos + 1] : -1,
								(pos + 1) % w != 0 && pos + w < len ? map[pos + 1 + w] : -1,
								pos + w < len ? map[pos + w] : -1,
								pos % w != 0 && pos + w < len ? map[pos - 1 + w] : -1,
								pos % w != 0 ? map[pos - 1] : -1);
					}
				} else if (map[pos] == Terrain.LOCKED_EXIT || map[pos] == Terrain.UNLOCKED_EXIT) {
					visual = DungeonTileSheet.EXIT_UNDERHANG;
				} else if (pos + w < len && DungeonTileSheet.wallStitcheable(map[pos + w])) {
					visual = DungeonTileSheet.stitchWallOverhangTile(
							tile,
							(pos + 1) % w != 0 ? map[pos + 1 + w] : -1,
							map[pos + w],
							pos % w != 0 ? map[pos - 1 + w] : -1);
				} else if (pos + w < len && map[pos + w] == Terrain.DOOR) {
					visual = DungeonTileSheet.DOOR_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.LOCKED_DOOR) {
					visual = DungeonTileSheet.DOOR_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.HERO_LKD_DR) {
					visual = DungeonTileSheet.DOOR_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.OPEN_DOOR) {
					visual = DungeonTileSheet.DOOR_OVERHANG_OPEN;
				} else if (pos + w < len && map[pos + w] == Terrain.CRYSTAL_DOOR) {
					visual = DungeonTileSheet.DOOR_OVERHANG_CRYSTAL;
				} else if (pos + w < len && map[pos + w] == Terrain.STATUE) {
					visual = DungeonTileSheet.STATUE_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.STATUE_SP) {
					visual = DungeonTileSheet.STATUE_SP_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.REGION_DECO) {
					visual = DungeonTileSheet.REGION_DECO_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.REGION_DECO_ALT) {
					visual = DungeonTileSheet.REGION_DECO_ALT_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.ALCHEMY) {
					visual = DungeonTileSheet.ALCHEMY_POT_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.BARRICADE) {
					visual = DungeonTileSheet.BARRICADE_OVERHANG;
				} else if (pos + w < len && map[pos + w] == Terrain.HIGH_GRASS) {
					visual = DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.HIGH_GRASS_OVERHANG, pos + w);
				} else if (pos + w < len && map[pos + w] == Terrain.FURROWED_GRASS) {
					visual = DungeonTileSheet.getVisualWithAlts(DungeonTileSheet.FURROWED_OVERHANG, pos + w);
				}
				d[pos] = visual;
			}
			data = d;
			v.map(d, w);
			return v;
		}

		/** 移除单格覆盖（转化）。 */
		public void hideCell(int cell) {
			if (data != null && cell >= 0 && cell < data.length) {
				data[cell] = -1;
				if (vis != null) vis.updateMapCell(cell);
			}
		}

		/** 回收整个覆盖层。 */
		public void dispose() {
			if (vis != null) {
				vis.killAndErase();
				vis = null;
			}
		}
	}
}