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
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Bones;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.TrialMode;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfArcher;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ElfLeader;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LongquanyiDragon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.LongquanyiDragonEgg;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ObsidianPillar;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogDzewa;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.PucciStarryArena;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Bestiary;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BossHealthBar;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Tilemap;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.audio.Sample;
import com.watabou.noosa.particles.Emitter;
import com.watabou.gltextures.TextureCache;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class HallsBossLevel extends Level {

	{
		color1 = 0x801500;
		color2 = 0xa68521;

		viewDistance = Math.min(4, viewDistance);
	}

	private static final int WIDTH = 32;
	private static final int HEIGHT = 32;

	private static final int ROOM_LEFT		= WIDTH / 2 - 4;
	private static final int ROOM_RIGHT		= WIDTH / 2 + 4;
	private static final int ROOM_TOP		= 8;
	private static final int ROOM_BOTTOM	= ROOM_TOP + 8;

	//===== 最终演出：四柱与中央坍塌（2026-10-22） =====
	/** 四角黑曜石之柱（用户确认：台子外圈四角）。 */
	private static final int[] PILLAR_X = {11, 21, 11, 21};
	private static final int[] PILLAR_Y = {8, 8, 16, 16};

	/** 中央坍塌 3×3（以古神格 16,12 为中心）。 */
	private static final int COLLAPSE_LEFT = 15;
	private static final int COLLAPSE_TOP  = 11;
	private static final int COLLAPSE_SIZE = 3;

	/** 演出阶段：0未触发 / 1血字等待 / 2升柱 / 3可点燃 / 4已坍塌。 */
	private int finaleStage = 0;
	private boolean[] pillarLit = new boolean[4];
	private int huYinGuardianId = -1;
	private int pucciGuardianId = -1;
	private int dragonGuardianId = -1;
	private boolean dragonTriggeredByEgg = false;
	private boolean starryArena = false;
	private transient PucciStarryArena starryVisual;

	private static final String FINALE_STAGE = "finale_stage";
	private static final String PILLAR_LIT   = "pillar_lit";
	private static final String HU_YIN_GUARDIAN = "hu_yin_guardian";
	private static final String PUCCI_GUARDIAN  = "pucci_guardian";
	private static final String DRAGON_GUARDIAN = "dragon_guardian";
	private static final String STARRY_ARENA    = "starry_arena";

	/** 血字出现前等待 BOSS SLAIN 横幅播完（0.3+5+0.3=5.6s，留一点余量）。 */
	private static final float FINALE_START_DELAY = 5.8f;
	/** 血字开始后到柱子开始升起的间隔。 */
	private static final float FINALE_TEXT_TO_PILLARS = 2.5f;
	/** 柱子升起动画完成所需时间（5帧 × 1/6s，留一点余量）。 */
	private static final float FINALE_PILLAR_RISE = 1.0f;

	@Override
	public void playLevelMusic() {
		if (locked && BossHealthBar.isAssigned()){
			Pucci pucci = findPucciGuardian();
			if (pucci != null || starryArena) {
				if (starryArena || BossHealthBar.isBleeding()) {
					Music.INSTANCE.play(Assets.Music.PUCCI_PHASE2, true);
				} else {
					Music.INSTANCE.play(Assets.Music.HALLS_BOSS, true);
				}
			} else if (BossHealthBar.isBleeding()){
				Music.INSTANCE.play(Assets.Music.HALLS_BOSS_FINALE, true);
			} else {
				Music.INSTANCE.play(Assets.Music.HALLS_BOSS, true);
			}
		//if exit isn't unlocked
		} else if (map[exit()] != Terrain.EXIT || (Statistics.amuletObtained && !Dungeon.endless)){
			//2026-11-16 无尽模式：旧循环的护符不应让新循环的 BOSS 层静音
			Music.INSTANCE.end();
		} else {
			Music.INSTANCE.playTracks(HallsLevel.HALLS_TRACK_LIST, HallsLevel.HALLS_TRACK_CHANCES, false);
		}
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_HALLS;
	}

	@Override
	public String waterTex() {
		return starryArena ? Assets.Environment.WATER_STARRY : Assets.Environment.WATER_HALLS;
	}

	private static boolean isPucciStage5Context() {
		boolean main = Dungeon.depth == 25 && Dungeon.branch == 0;
		boolean trial = TrialMode.active && Dungeon.branch == TrialMode.TRIAL_BRANCH && Dungeon.depth == 15;
		return (main || trial) && Dungeon.pucciInHalls();
	}

	@Override
	protected boolean build() {

		setSize(WIDTH, HEIGHT);

		for (int i = 0; i < 5; i++) {

			int top;
			int bottom;

			if (i == 0 || i == 4){
				top = Random.IntRange(ROOM_TOP-1, ROOM_TOP+3);
				bottom = Random.IntRange(ROOM_BOTTOM+2, ROOM_BOTTOM+6);
			} else if (i == 1 || i == 3){
				top = Random.IntRange(ROOM_TOP-5, ROOM_TOP-1);
				bottom = Random.IntRange(ROOM_BOTTOM+6, ROOM_BOTTOM+10);
			} else {
				top = Random.IntRange(ROOM_TOP-6, ROOM_TOP-3);
				bottom = Random.IntRange(ROOM_BOTTOM+8, ROOM_BOTTOM+12);
			}

			Painter.fill(this, 4 + i * 5, top, 5, bottom - top + 1, Terrain.EMPTY);

			if (i == 2) {
				int entrance = (6 + i * 5) + (bottom - 1) * width();
				transitions.add(new LevelTransition(this, entrance, LevelTransition.Type.REGULAR_ENTRANCE));
			}

		}

		int exitCell = width/2 + ((ROOM_TOP+1) * width);
		int bossPos = exitCell + width*3;

		boolean[] patch = Patch.generate(width, height, 0.20f, 0, true);
		for (int i = 0; i < length(); i++) {
			if (map[i] == Terrain.EMPTY && patch[i]) {
				map[i] = distance(i, bossPos)+Random.Int(5) >= 10 ? Terrain.REGION_DECO : Terrain.STATUE;
			}
		}

		map[entrance()] = Terrain.ENTRANCE;

		Painter.fill(this, ROOM_LEFT-1, ROOM_TOP-1, 11, 11, Terrain.EMPTY );

		patch = Patch.generate(width, height, 0.30f, 3, true);
		for (int i = 0; i < length(); i++) {
			if ((map[i] == Terrain.EMPTY || map[i] == Terrain.STATUE || map[i] == Terrain.REGION_DECO) && patch[i]) {
				map[i] = Terrain.WATER;
			}
		}

		for (int i = 0; i < length(); i++) {
			if (map[i] == Terrain.EMPTY && Random.Int(4) == 0) {
				map[i] = Terrain.EMPTY_DECO;
			}
		}

		Painter.fill(this, ROOM_LEFT, ROOM_TOP, 9, 9, Terrain.EMPTY_SP );

		Painter.fill(this, ROOM_LEFT, ROOM_TOP, 9, 2, Terrain.WALL_DECO );
		Painter.fill(this, ROOM_LEFT, ROOM_BOTTOM-1, 2, 2, Terrain.WALL_DECO );
		Painter.fill(this, ROOM_RIGHT-1, ROOM_BOTTOM-1, 2, 2, Terrain.WALL_DECO );

		Painter.fill(this, ROOM_LEFT+3, ROOM_TOP+2, 3, 4, Terrain.EMPTY );

		//最终演出：四角柱格必须是干净地面（避免随机水/装饰导致柱子站在水里）
		for (int i = 0; i < PILLAR_X.length; i++){
			Painter.set(this, PILLAR_X[i], PILLAR_Y[i], Terrain.EMPTY);
		}

		LevelTransition exit = new LevelTransition(this, exitCell, LevelTransition.Type.REGULAR_EXIT);
		exit.top--;
		exit.left--;
		exit.right++;
		transitions.add(exit);

		CustomTilemap vis = new CenterPieceVisuals();
		vis.pos(ROOM_LEFT, ROOM_TOP+1);
		customTiles.add(vis);

		vis = new CenterPieceWalls();
		vis.pos(ROOM_LEFT, ROOM_TOP);
		customWalls.add(vis);

		for (int i = 0; i < length(); i++) {
			if (map[i] == Terrain.REGION_DECO && Random.Int(2) == 0) {
				map[i] = Terrain.REGION_DECO_ALT;
			}
		}

		//第五阶段随机到「普奇」时，除中央 9×9 BOSS 平台、出入口与墙体外，其余地表均替换为水
		if (isPucciStage5Context()) {
			for (int i = 0; i < length(); i++) {
				int x = i % width();
				int y = i / width();
				if (x >= ROOM_LEFT && x <= ROOM_RIGHT && y >= ROOM_TOP && y <= ROOM_BOTTOM) continue;
				if (i == entrance() || i == exitCell) continue;
				if (map[i] == Terrain.EMPTY || map[i] == Terrain.EMPTY_DECO
						|| map[i] == Terrain.STATUE || map[i] == Terrain.REGION_DECO
						|| map[i] == Terrain.REGION_DECO_ALT) {
					map[i] = Terrain.WATER;
				}
			}
		}

		//basic version of building flag maps for the pathfinder test
		for (int i = 0; i < length; i++){
			passable[i]	= ( Terrain.flags[map[i]] & Terrain.PASSABLE) != 0;
		}

		//ensures a path to the exit exists
		return (PathFinder.getStep(entrance(), exit(), passable) != -1);
	}

	@Override
	protected void createMobs() {
		if (!isDragonStage5Context()) return;
		ArrayList<Integer> cells = dragonEggCells();
		for (int cell : cells) {
			LongquanyiDragonEgg egg = new LongquanyiDragonEgg();
			egg.pos = cell;
			mobs.add(egg);
		}
	}

	private boolean isDragonStage5Context() {
		boolean main = Dungeon.depth == 25 && Dungeon.branch == 0;
		boolean trial = TrialMode.active && Dungeon.branch == TrialMode.TRIAL_BRANCH && Dungeon.depth == 15;
		return (main || trial) && Dungeon.dragonInHalls();
	}

	/** Picks four separated 2×2-safe cells near the visual corners. */
	private ArrayList<Integer> dragonEggCells() {
		ArrayList<Integer> result = new ArrayList<>();
		int[][] corners = {{1, 1}, {WIDTH - 3, 1}, {1, HEIGHT - 3}, {WIDTH - 3, HEIGHT - 3}};
		for (int[] corner : corners) {
			int best = -1;
			int bestDistance = Integer.MAX_VALUE;
			for (int y = 1; y < HEIGHT - 2; y++) {
				for (int x = 1; x < WIDTH - 2; x++) {
					int cell = x + y * width();
					if (!passable[cell] || !openSpace[cell] || result.contains(cell)) continue;
					boolean separated = true;
					for (int old : result) if (distance(cell, old) < 5) separated = false;
					if (!separated) continue;
					int d = Math.abs(x - corner[0]) + Math.abs(y - corner[1]);
					if (d < bestDistance) {
						bestDistance = d;
						best = cell;
					}
				}
			}
			if (best >= 0) result.add(best);
		}
		// Rare layouts can have fewer than four open 2×2 areas. Fill from any legal cell so the
		// encounter still has four hatch sources instead of failing level generation.
		for (int cell = 0; result.size() < 4 && cell < length(); cell++) {
			if (passable[cell] && Actor.findChar(cell) == null && !result.contains(cell)) result.add(cell);
		}
		return result;
	}

	/** Used by dragon eggs to trigger the encounter with egg-priority intro rows. */
	public void sealFromEgg() {
		dragonTriggeredByEgg = true;
		seal();
	}

	/** Used by dragon eggs to distinguish the sealed pre-battle map from the active encounter. */
	public boolean isBossBattleStarted() {
		return locked;
	}

	@Override
	public Actor addRespawner() {
		if (finaleStage == 4) {
			//已坍塌：确保地形仍是悬崖；若柱子因旧档缺失则补生成（不再播演出）
			ensureCollapse();
			if (!allPillarsSpawned()) {
				schedule(new Runnable() {
					@Override public void run() { spawnPillars(false); }
				}, 0.3f);
			}
		} else if (finaleStage >= 1 && finaleStage < 3) {
			//血字/升柱途中退出或读档：直接补到"可点燃"阶段，避免卡在不可交互
			finaleStage = 3;
			schedule(new Runnable() {
				@Override public void run() { spawnPillars(false); }
			}, 0.3f);
		} else if (finaleStage == 3 && allPillarsLit()) {
			//异常兜底：四根已点亮但没能走到坍塌（例如存档发生在0.8s延迟内）→ 直接补坍塌
			finaleStage = 4;
			ensureCollapse();
		} else if (finaleStage == 3 && !allPillarsSpawned()) {
			schedule(new Runnable() {
				@Override public void run() { spawnPillars(false); }
			}, 0.3f);
		} else if (!TrialMode.active && finaleStage == 0 && map[exit()] == Terrain.EXIT
				&& findYog() == null && findHuYinGuardian() == null && findPucciGuardian() == null
				&& findDragonGuardian() == null) {
			//旧档兼容：古神已死但存档没有新字段 → 不重播血字，直接进入可交互阶段
			finaleStage = 3;
			schedule(new Runnable() {
				@Override public void run() { spawnPillars(false); }
			}, 0.3f);
		}
		return null;
	}

	/** 古神死亡（unseal）后只触发一次最终演出。 */
	public void startFinale() {
		if (finaleStage != 0) return;
		finaleStage = 1;
		schedule(new Runnable() {
			@Override public void run() { beginFinaleShow(); }
		}, FINALE_START_DELAY);
	}

	/**
	 * 控制台：直接把本层补到「古神已击败 + 中央坍塌」进度，不播演出、不生成柱子。
	 * 只在英雄当前就在本层时生效；供「控制台直接传送最终之地」前的进度补齐。
	 */
	public void consoleCompleteFinale() {
		if (Dungeon.level != this) return;

		finaleStage = 4;

		for (int y = COLLAPSE_TOP; y < COLLAPSE_TOP + COLLAPSE_SIZE; y++) {
			for (int x = COLLAPSE_LEFT; x < COLLAPSE_LEFT + COLLAPSE_SIZE; x++) {
				int cell = x + y * width();
				Char ch = Actor.findChar(cell);
				if (ch != null) pushOut(ch, cell, true);
				Level.set(cell, Terrain.CHASM, this);
				GameScene.updateMap(cell);
			}
		}

		for (CustomTilemap t : customTiles) {
			if (t instanceof CenterPieceVisuals) {
				((CenterPieceVisuals) t).updateState();
			}
		}
	}

	private void beginFinaleShow() {
		if (Dungeon.level != this || finaleStage != 1) return;

		Sample.INSTANCE.play(Assets.Sounds.BOSS, 0.6f, 0.8f);

		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				if (Dungeon.level != HallsBossLevel.this) return;
				try {
					//预热柱子纹理（读盘/解码）：避免柱子首次绘制时在渲染帧内读文件。
					TextureCache.get(Assets.Sprites.OBSIDIAN_PILLAR);
					PixelScene.shake(4f, 0.9f);
					GameScene.showFinaleQuestion();
				} catch (Throwable t) {
					//渲染线程回调里抛出的异常会直接结束整个应用（桌面端表现为闪退/定格）：
					//演出可以少一段，但绝不能带走这一局存档。
					com.watabou.utils.DeviceCompat.log("Finale", "beginFinaleShow 渲染侧失败: " + t);
				}
			}
		});

		schedule(new Runnable() {
			@Override public void run() { spawnPillars(true); }
		}, FINALE_TEXT_TO_PILLARS);
	}

	/** 四角生成黑曜石之柱；advanceStage=true 时负责 1 秒后进入可点燃阶段。 */
	private void spawnPillars(boolean advanceStage) {
		if (Dungeon.level != this) return;

		if (advanceStage) finaleStage = 2;

		//推离占格单位：纯逻辑操作，保持在 actor 线程
		for (int i = 0; i < PILLAR_X.length; i++) {
			int cell = pillarCell(i);
			Char occupant = Actor.findChar(cell);
			if (occupant != null) {
				pushOut(occupant, cell, false);
			}
		}

		//实体创建、精灵挂载、粒子与震屏统一交给渲染线程：
		//柱子精灵首次创建会读取纹理并挂进场景图，若在 actor 线程执行，
		//会与渲染线程的 mobs.update/draw 并发竞态，表现为生成瞬间卡死、切屏后才恢复。
		//视野刷新留在 actor 线程（Dungeon.observe 会改 heroFOV/visited，与英雄回合并发会串数据）。
		Dungeon.observe();
		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				if (Dungeon.level != HallsBossLevel.this) return;
				try {
					for (int i = 0; i < PILLAR_X.length; i++) {
						int cell = pillarCell(i);

						ObsidianPillar pillar = findPillar(i);
						if (pillar == null) {
							pillar = new ObsidianPillar(i);
							pillar.pos = cell;
							pillar.setLit(pillarLit[i]);
							GameScene.add(pillar);
						} else {
							pillar.pos = cell;
							if (pillar.sprite != null) pillar.sprite.place(cell);
						}

						burstCell(cell, Speck.factory(Speck.ROCK), 8);
						burstCell(cell, SmokeParticle.FACTORY, 6);
					}

					PixelScene.shake(3f, 0.6f);
				} catch (Throwable t) {
					//同 beginFinaleShow：渲染线程的异常会带走整个应用，这里只记一行。
					com.watabou.utils.DeviceCompat.log("Finale", "spawnPillars 渲染侧失败: " + t);
				}
			}
		});

		Sample.INSTANCE.play(Assets.Sounds.ROCKS, 0.6f, 1.15f);

		if (advanceStage) {
			schedule(new Runnable() {
				@Override public void run() {
					if (Dungeon.level == HallsBossLevel.this) finaleStage = 3;
				}
			}, FINALE_PILLAR_RISE);
		} else {
			finaleStage = Math.max(finaleStage, 3);
		}
	}

	/** 柱子是否已升起、可以点击点燃。 */
	public boolean pillarsReady() {
		return finaleStage >= 3;
	}

	/** 由 ObsidianPillar.interact 调用；返回是否成功点燃。 */
	public boolean lightPillar(int index) {
		if (finaleStage != 3 || index < 0 || index >= pillarLit.length || pillarLit[index]) {
			return false;
		}

		pillarLit[index] = true;

		ObsidianPillar pillar = findPillar(index);
		if (pillar != null) pillar.setLit(true);

		int cell = pillarCell(index);
		Sample.INSTANCE.play(Assets.Sounds.BURNING, 0.7f, 1.2f);
		PixelScene.shake(1.5f, 0.25f);
		burstCell(cell, FlameParticle.FACTORY, 12);

		if (allPillarsLit()) {
			//先锁住点燃阶段，再延迟坍塌，避免第4根被重复点击
			finaleStage = 4;
			schedule(new Runnable() {
				@Override public void run() { collapseArena(); }
			}, 0.8f);
		}
		return true;
	}

	private boolean allPillarsLit() {
		for (boolean b : pillarLit) if (!b) return false;
		return true;
	}

	/** 中央 3×3 坍塌：先推离占领单位，再改地形为悬崖。 */
	private void collapseArena() {
		if (Dungeon.level != this) return;

		finaleStage = 4;

		for (int y = COLLAPSE_TOP; y < COLLAPSE_TOP + COLLAPSE_SIZE; y++) {
			for (int x = COLLAPSE_LEFT; x < COLLAPSE_LEFT + COLLAPSE_SIZE; x++) {
				int cell = x + y * width();
				Char ch = Actor.findChar(cell);
				if (ch != null) {
					pushOut(ch, cell, true);
				}
			}
		}

		for (int y = COLLAPSE_TOP; y < COLLAPSE_TOP + COLLAPSE_SIZE; y++) {
			for (int x = COLLAPSE_LEFT; x < COLLAPSE_LEFT + COLLAPSE_SIZE; x++) {
				int cell = x + y * width();
				Level.set(cell, Terrain.CHASM, this);
				GameScene.updateMap(cell);

				burstCell(cell, SmokeParticle.FACTORY, 10);
				burstCell(cell, Speck.factory(Speck.ROCK), 10);
			}
		}

		//中心台子的 eye 自定义贴图是不透明地板，会盖住刚改成的 CHASM；
		//地形变化后必须让它按新地图重算一次，否则玩家看不到深渊洞口（2026-10-23）。
		for (CustomTilemap t : customTiles){
			if (t instanceof CenterPieceVisuals){
				((CenterPieceVisuals) t).updateState();
			}
		}

		PixelScene.shake(6f, 1.1f);
		Sample.INSTANCE.play(Assets.Sounds.ROCKS, 0.9f, 0.75f);
		Dungeon.observe();
	}

	/** 轻量修复：已坍塌阶段确保 3×3 是悬崖（读档/旧档兜底）。 */
	private void ensureCollapse() {
		for (int y = COLLAPSE_TOP; y < COLLAPSE_TOP + COLLAPSE_SIZE; y++) {
			for (int x = COLLAPSE_LEFT; x < COLLAPSE_LEFT + COLLAPSE_SIZE; x++) {
				int cell = x + y * width();
				if (map[cell] != Terrain.CHASM) {
					Level.set(cell, Terrain.CHASM, this);
					GameScene.updateMap(cell);
				}
			}
		}
	}

	/** 最终之地的唯一入口：已坍塌的中央 3×3。其余跳崖仍走原版 depth++。 */
	@Override
	public int fallDestination(int cell) {
		if (finaleStage == 4 && isCollapseCell(cell)) {
			//最终之地入口：跳到第27层（27~30 为正式楼层，30 的楼梯通向第31层 FinaleLevel）
			return 27;
		}
		return -1;
	}

	private boolean isCollapseCell(int cell) {
		int x = cell % width();
		int y = cell / width();
		return x >= COLLAPSE_LEFT && x < COLLAPSE_LEFT + COLLAPSE_SIZE
				&& y >= COLLAPSE_TOP && y < COLLAPSE_TOP + COLLAPSE_SIZE;
	}

	/**
	 * 最终演出结束后，中央 3×3 深渊是否可以跳入。
	 * GameScene.handleCell 用它把「点击深坑」直接变成跳坑确认——
	 * 坑是 CHASM（不可通行），从远处点击时寻路找不到落点，玩家会觉得"深坑很难点"。
	 */
	public boolean isFinalePitCell(int cell) {
		return finaleStage == 4 && isCollapseCell(cell);
	}

	private int pillarCell(int index) {
		return PILLAR_X[index] + PILLAR_Y[index] * width();
	}

	private ObsidianPillar findPillar(int index) {
		for (Mob m : mobs) {
			if (m instanceof ObsidianPillar && ((ObsidianPillar) m).index() == index) {
				return (ObsidianPillar) m;
			}
		}
		return null;
	}

	private boolean allPillarsSpawned() {
		for (int i = 0; i < PILLAR_X.length; i++) {
			if (findPillar(i) == null) return false;
		}
		return true;
	}

	private YogDzewa findYog() {
		for (Mob m : mobs) {
			if (m instanceof YogDzewa) return (YogDzewa) m;
		}
		return null;
	}

	private HuYin findHuYinGuardian() {
		if (huYinGuardianId == -1) return null;
		for (Mob mob : mobs) {
			if (mob instanceof HuYin && mob.id() == huYinGuardianId) return (HuYin) mob;
		}
		return null;
	}

	private Pucci findPucciGuardian() {
		if (pucciGuardianId == -1) return null;
		for (Mob mob : mobs) {
			if (mob instanceof Pucci && mob.id() == pucciGuardianId) return (Pucci) mob;
		}
		return null;
	}

	private LongquanyiDragon findDragonGuardian() {
		if (dragonGuardianId == -1) return null;
		for (Mob mob : mobs) {
			if (mob instanceof LongquanyiDragon && mob.id() == dragonGuardianId) return (LongquanyiDragon) mob;
		}
		return null;
	}

	/** 把占格单位推到最近的安全格；avoidCollapse=true 时不推进坍塌区。 */
	private void pushOut(Char ch, int from, boolean avoidCollapse) {
		int safe = findSafeCell(from, avoidCollapse);
		if (safe == -1) {
			safe = entrance();
		}
		if (safe == from || safe == -1) return;

		int old = ch.pos;
		if (ch == Dungeon.hero) Dungeon.hero.interrupt();
		ch.pos = safe;
		Actor.add(new Pushing(ch, old, safe));
	}

	private int findSafeCell(int from, boolean avoidCollapse) {
		for (int i : PathFinder.NEIGHBOURS8) {
			int c = from + i;
			if (c < 0 || c >= length()) continue;
			if (avoidCollapse && isCollapseCell(c)) continue;
			if (passable[c] && !pit[c] && map[c] != Terrain.CHASM && Actor.findChar(c) == null) {
				return c;
			}
		}

		for (int c = 0; c < length(); c++) {
			if (avoidCollapse && isCollapseCell(c)) continue;
			if (passable[c] && !pit[c] && map[c] != Terrain.CHASM
					&& Actor.findChar(c) == null && distance(c, from) <= 6) {
				return c;
			}
		}
		return -1;
	}

	private void burstCell(int cell, Emitter.Factory factory, int count) {
		Emitter emitter = GameScene.emitter();
		if (emitter == null) return;

		PointF p = DungeonTilemap.tileToWorld(cell);
		emitter.pos(p.x, p.y, DungeonTilemap.SIZE, DungeonTilemap.SIZE);
		emitter.burst(factory, count);
	}

	/** 终局演出节拍：走**真实时间**（秒），不是游戏回合。
	 *  原先用 Actor.addDelayed：玩家击杀古神后站着不动，或处于缠绕状态点地面移动失败
	 *  （移动失败不消耗回合），血字与升柱的节拍就永远不触发 —— 玩家看到的是"演出刚开始
	 *  整局定格、点什么都没反应"。真实秒数由渲染线程推进，到点仍把动作投回 actor 线程执行。 */
	private void schedule(final Runnable action, float delay) {
		Actor.scheduleRealtime(delay, action);
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FINALE_STAGE, finaleStage);
		bundle.put(PILLAR_LIT, pillarLit);
		bundle.put(HU_YIN_GUARDIAN, huYinGuardianId);
		bundle.put(PUCCI_GUARDIAN, pucciGuardianId);
		bundle.put(DRAGON_GUARDIAN, dragonGuardianId);
		bundle.put(STARRY_ARENA, starryArena);
	}

	@Override
	protected void createItems() {
		Random.pushGenerator(Random.Long());
			ArrayList<Item> bonesItems = Bones.get();
			if (bonesItems != null) {
				int pos;
				do {
					pos = randomRespawnCell(null);
				} while (pos == entrance());
				for (Item i : bonesItems) {
					drop(i, pos).setHauntedIfCursed().type = Heap.Type.REMAINS;
				}
			}
		Random.popGenerator();
	}

	@Override
	public int randomRespawnCell( Char ch ) {
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i : PathFinder.NEIGHBOURS8){
			int cell = entrance() + i;
			if (passable[cell]
					&& Actor.findChar(cell) == null
					&& (!Char.hasProp(ch, Char.Property.LARGE) || openSpace[cell])){
				candidates.add(cell);
			}
		}

		if (candidates.isEmpty()){
			return -1;
		} else {
			return Random.element(candidates);
		}
	}

	@Override
	public void occupyCell( Char ch ) {
		if (map[entrance()] == Terrain.ENTRANCE && map[exit()] != Terrain.EXIT
				&& ch == Dungeon.hero && Dungeon.level.distance(ch.pos, entrance()) >= 2) {
			seal();
		}

		super.occupyCell( ch );
	}

	@Override
	public void seal() {
		if (locked) return;
		super.seal();
		Statistics.qualifiedForBossChallengeBadge = true;
		int entrance = entrance();
		set( entrance, Terrain.EMPTY_SP );
		GameScene.updateMap( entrance );
		CellEmitter.get( entrance ).start( FlameParticle.FACTORY, 0.1f, 10 );

		Dungeon.observe();

		boolean main = Dungeon.depth == 25 && Dungeon.branch == 0;
		boolean trial = TrialMode.active && Dungeon.branch == TrialMode.TRIAL_BRANCH && Dungeon.depth == 15;
		Mob boss;
		if ((main || trial) && Dungeon.pucciInHalls()) {
			boss = new Pucci();
		} else if ((main || trial) && Dungeon.huYinInHalls()) {
			boss = new HuYin();
		} else if ((main || trial) && Dungeon.dragonInHalls()) {
			boss = new LongquanyiDragon();
		} else {
			boss = new YogDzewa();
		}
		if (boss instanceof LongquanyiDragon) {
			int eggs = 0;
			for (Mob mob : mobs) if (mob instanceof LongquanyiDragonEgg && mob.isAlive()) eggs++;
			if (eggs == 0) {
				for (int cell : dragonEggCells()) {
					LongquanyiDragonEgg egg = new LongquanyiDragonEgg();
					egg.pos = cell;
					mobs.add(egg);
				}
			}
		}
		boss.pos = exit() + width*3;

		//push any char that is already here away
		if (Actor.findChar(boss.pos) != null){
			ArrayList<Integer> candidates = new ArrayList<>();
			for (int i : PathFinder.NEIGHBOURS8){
				if (Actor.findChar(boss.pos + i) == null){
					candidates.add(boss.pos + i);
				}
			}
			Char ch = Actor.findChar(boss.pos);
			if (!candidates.isEmpty()){
				ch.pos = Random.element(candidates);
			} else {
				ch.pos = boss.pos+2*width;
			}
			Actor.add(new Pushing(ch, boss.pos, ch.pos));
		}

		GameScene.add( boss );
		if (boss instanceof HuYin) {
			huYinGuardianId = boss.id();
			((HuYin) boss).startHallsEncounter(Dungeon.hero);
			com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(boss);
			BossHealthBar.assignBoss(boss);
			Game.runOnRenderThread(() -> {
				if (Dungeon.level == this && locked) playLevelMusic();
			});
		} else if (boss instanceof Pucci) {
			pucciGuardianId = boss.id();
			((Pucci) boss).startHallsEncounter(Dungeon.hero);
			com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(boss);
			BossHealthBar.assignBoss(boss);
			Game.runOnRenderThread(() -> {
				if (Dungeon.level == this && locked) playLevelMusic();
			});
		} else if (boss instanceof LongquanyiDragon) {
			dragonGuardianId = boss.id();
			((LongquanyiDragon) boss).startHallsEncounter(Dungeon.hero, dragonTriggeredByEgg);
			com.shatteredpixel.shatteredpixeldungeon.ui.BossIntro.begin(boss);
			BossHealthBar.assignBoss(boss);
			Game.runOnRenderThread(() -> {
				if (Dungeon.level == this && locked) playLevelMusic();
			});
		}
	}

	private boolean hasLivingElfReinforcement() {
		for (Mob mob : mobs) {
			if (mob == null || (mob.getClass() != ElfArcher.class && mob.getClass() != ElfLeader.class)) continue;
			if (mob.alignment == Char.Alignment.ALLY && mob.HP > 0 && mob.isAlive()
					&& insideMap(mob.pos) && !BossAffixFuncs.isMirror(mob)) return true;
		}
		return false;
	}

	public void finishHuYinFight(HuYin guardian, Object cause) {
		if (Dungeon.level != this || !locked || huYinGuardianId != guardian.id()
				|| mobs.contains(guardian)) return;
		huYinGuardianId = -1;

		try {
			// Snapshot before cleanup: deaths during cleanup must not affect the result.
			boolean elfPresent = hasLivingElfReinforcement();
			boolean wasSkipping = Bestiary.skipCountingEncounters;
			Bestiary.skipCountingEncounters = true;
			try {
				for (Mob mob : mobs.toArray(new Mob[0])) {
					if (mob.isAlive() && mob.alignment == Char.Alignment.ENEMY) mob.die(cause);
				}
			} finally {
				Bestiary.skipCountingEncounters = wasSkipping;
			}
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && Statistics.spawnersAlive == 4) {
				Badges.validateBossChallengeCompleted();
			} else {
				Statistics.qualifiedForBossChallengeBadge = false;
			}
			Statistics.bossScores[4] += 5000 + 1250 * Statistics.spawnersAlive;
			GameScene.bossSlain();
			if (!BossAffixFuncs.isMirror(guardian)) Badges.countHuYinVictory(elfPresent);
		} finally {
			unseal();
		}
	}

	public void activateStarryArena(final int originCell) {
		starryArena = true;
		Game.runOnRenderThread(() -> {
			if (Dungeon.level != this) return;
			GameScene.swapWaterTexture(Assets.Environment.WATER_STARRY);
			if (starryVisual != null) {
				GameScene.addWaterBackdrop(starryVisual.backdrop());
				starryVisual.triggerWave(originCell);
			}
			if (locked) playLevelMusic();
		});
	}

	public boolean isStarryArena() {
		return starryArena;
	}

	public void finishPucciFight(Pucci guardian, Object cause) {
		if (Dungeon.level != this || !locked || pucciGuardianId != guardian.id()
				|| mobs.contains(guardian)) return;
		pucciGuardianId = -1;

		try {
			boolean wasSkipping = Bestiary.skipCountingEncounters;
			Bestiary.skipCountingEncounters = true;
			try {
				for (Mob mob : mobs.toArray(new Mob[0])) {
					if (mob.isAlive() && mob.alignment == Char.Alignment.ENEMY) mob.die(cause);
				}
			} finally {
				Bestiary.skipCountingEncounters = wasSkipping;
			}
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && Statistics.spawnersAlive == 4) {
				Badges.validateBossChallengeCompleted();
			} else {
				Statistics.qualifiedForBossChallengeBadge = false;
			}
			Statistics.bossScores[4] += 5000 + 1250 * Statistics.spawnersAlive;
			GameScene.bossSlain();
		} finally {
			unseal();
		}
	}

	public void finishDragonFight(LongquanyiDragon guardian, Object cause) {
		if (Dungeon.level != this || !locked || dragonGuardianId != guardian.id()
				|| mobs.contains(guardian)) return;
		dragonGuardianId = -1;
		try {
			boolean wasSkipping = Bestiary.skipCountingEncounters;
			Bestiary.skipCountingEncounters = true;
			try {
				for (Mob mob : mobs.toArray(new Mob[0])) {
					if (mob.isAlive() && mob.alignment == Char.Alignment.ENEMY) mob.die(cause);
				}
			} finally {
				Bestiary.skipCountingEncounters = wasSkipping;
			}
			if (Dungeon.isChallenged(Challenges.STRONGER_BOSSES) && Statistics.spawnersAlive == 4) {
				Badges.validateBossChallengeCompleted();
			} else {
				Statistics.qualifiedForBossChallengeBadge = false;
			}
			Statistics.bossScores[4] += 5000 + 1250 * Statistics.spawnersAlive;
			GameScene.bossSlain();
		} finally {
			unseal();
		}
	}

	@Override
	public void unseal() {
		super.unseal();
		set( entrance(), Terrain.ENTRANCE );
		GameScene.updateMap( entrance() );

		set( exit(), Terrain.EXIT );
		GameScene.updateMap( exit() );

		CellEmitter.get(exit()-1).burst(ShadowParticle.UP, 25);
		CellEmitter.get(exit()).burst(ShadowParticle.UP, 100);
		CellEmitter.get(exit()+1).burst(ShadowParticle.UP, 25);
		for( CustomTilemap t : customTiles){
			if (t instanceof CenterPieceVisuals){
				((CenterPieceVisuals) t).updateState();
			}
		}
		for( CustomTilemap t : customWalls){
			if (t instanceof CenterPieceWalls){
				((CenterPieceWalls) t).updateState();
			}
		}

		Dungeon.observe();

		Game.runOnRenderThread(new Callback() {
			@Override
			public void call() {
				Music.INSTANCE.fadeOut(5f, new Callback() {
					@Override
					public void call() {
						Music.INSTANCE.play(Assets.Music.THEME_FINALE, true);
					}
				});
			}
		});

		//最终演出：古神死亡后只触发一次（延迟到 BOSS SLAIN 横幅结束）；试炼第 15 层楼梯直通第 16 层，不播主线四柱坍塌演出
		if (!TrialMode.active) {
			startFinale();
		}
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		huYinGuardianId = bundle.contains(HU_YIN_GUARDIAN) ? bundle.getInt(HU_YIN_GUARDIAN) : -1;
		pucciGuardianId = bundle.contains(PUCCI_GUARDIAN) ? bundle.getInt(PUCCI_GUARDIAN) : -1;
		dragonGuardianId = bundle.contains(DRAGON_GUARDIAN) ? bundle.getInt(DRAGON_GUARDIAN) : -1;
		starryArena = bundle.getBoolean(STARRY_ARENA);
		HuYin guardian = findHuYinGuardian();
		if (locked && guardian != null) {
			BossHealthBar.assignBoss(guardian);
			BossHealthBar.bleed(guardian.isInFinalPhase());
		}
		Pucci pucci = findPucciGuardian();
		if (locked && pucci != null) {
			pucci.linkPriest(this);
			BossHealthBar.assignBoss(pucci);
			BossHealthBar.bleed(pucci.isPhase2());
		}
		LongquanyiDragon dragon = findDragonGuardian();
		if (locked && dragon != null) {
			BossHealthBar.assignBoss(dragon);
		}

		if (bundle.contains(FINALE_STAGE)) {
			finaleStage = bundle.getInt(FINALE_STAGE);
		}
		if (bundle.contains(PILLAR_LIT)) {
			boolean[] lit = bundle.getBooleanArray(PILLAR_LIT);
			if (lit != null && lit.length == 4) {
				pillarLit = lit;
			}
		}

		for (Mob m : mobs){
			if (m instanceof YogDzewa){
				((YogDzewa) m).updateVisibility(this);
			}
		}
	}

	@Override
	public boolean activateTransition(Hero hero, LevelTransition transition) {
		if (transition.type == LevelTransition.Type.REGULAR_ENTRANCE
				&& hero.belongings.getItem(Amulet.class) != null
				&& hero.buff(AscensionChallenge.class) == null
				//2026-11-16 无尽模式：旧循环的护符不应让新循环每次经过 20 层入口都弹“是否上升”
				&& !Dungeon.endless) {

			Game.runOnRenderThread(new Callback() {
				@Override
				public void call() {
					GameScene.show( new WndOptions( new ItemSprite(ItemSpriteSheet.AMULET),
							Messages.get(Amulet.class, "ascent_title"),
							Messages.get(Amulet.class, "ascent_desc"),
							Messages.get(Amulet.class, "ascent_yes"),
							Messages.get(Amulet.class, "ascent_no")){
						@Override
						protected void onSelect(int index) {
							if (index == 0){
								Buff.affect(hero, AscensionChallenge.class);
								Statistics.highestAscent = 25;
								HallsBossLevel.super.activateTransition(hero, transition);
							}
						}
					} );
				}
			});
			return false;

		} else {
			return super.activateTransition(hero, transition);
		}
	}

	@Override
	public String tileName( int tile ) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(HallsLevel.class, "water_name");
			case Terrain.GRASS:
				return Messages.get(HallsLevel.class, "grass_name");
			case Terrain.HIGH_GRASS:
				return Messages.get(HallsLevel.class, "high_grass_name");
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
				return Messages.get(HallsLevel.class, "statue_name");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(HallsLevel.class, "region_deco_name");
			default:
				return super.tileName( tile );
		}
	}

	@Override
	public String tileDesc(int tile) {
		switch (tile) {
			case Terrain.WATER:
				return Messages.get(HallsLevel.class, "water_desc");
			case Terrain.STATUE:
			case Terrain.STATUE_SP:
				return Messages.get(HallsLevel.class, "statue_desc");
			case Terrain.BOOKSHELF:
				return Messages.get(HallsLevel.class, "bookshelf_desc");
			case Terrain.REGION_DECO:
			case Terrain.REGION_DECO_ALT:
				return Messages.get(HallsLevel.class, "region_deco_desc");
			default:
				return super.tileDesc( tile );
		}
	}

	@Override
	public Group addVisuals () {
		super.addVisuals();
		HallsLevel.addHallsVisuals( this, visuals );
		starryVisual = new PucciStarryArena(starryArena);
		GameScene.addWaterBackdrop(starryVisual.backdrop());
		visuals.add(starryVisual);
		return visuals;
	}

	public static class CenterPieceVisuals extends CustomTilemap {

		{
			texture = Assets.Environment.HALLS_SP;

			tileW = 9;
			tileH = 8;
		}

		private static final int[] map = new int[]{
				 8,  9, 10, 11, 11, 11, 12, 13, 14,
				16, 17, 18, 27, 19, 27, 20, 21, 22,
				24, 25, 26, 19, 19, 19, 28, 29, 30,
				24, 25, 26, 19, 19, 19, 28, 29, 30,
				24, 25, 26, 19, 19, 19, 28, 29, 30,
				24, 25, 34, 35, 35, 35, 34, 29, 30,
				40, 41, 36, 36, 36, 36, 36, 40, 41,
				48, 49, 36, 36, 36, 36, 36, 48, 49
		};

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			updateState();
			return v;
		}

		private void updateState(){
			if (vis != null){
				int[] data = map.clone();
				if (Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT) {
					data[4] = 19;
					data[12] = data[14] = 31;
				}
				//中央 3×3 坍塌后，该范围的本层贴图必须置空（-1），让底下的 CHASM 露出来；
				//否则不透明地板会把洞口完全遮住（2026-10-23）。
				int w = Dungeon.level.width();
				for (int i = 0; i < data.length; i++){
					int cell = (tileX + i % tileW) + (tileY + i / tileW) * w;
					if (cell >= 0 && cell < Dungeon.level.map.length
							&& Dungeon.level.map[cell] == Terrain.CHASM){
						data[i] = -1;
					}
				}
				vis.map(data, tileW);
			}
		}
	}

	public static class CenterPieceWalls extends CustomTilemap {

		{
			texture = Assets.Environment.HALLS_SP;

			tileW = 9;
			tileH = 9;
		}

		private static final int[] map = new int[]{
				-1, -1, -1, -1, -1, -1, -1, -1, -1,
				-1, -1, -1, -1, -1, -1, -1, -1, -1,
				-1, -1, -1, -1, -1, -1, -1, -1, -1,
				-1, -1, -1, -1, -1, -1, -1, -1, -1,
				-1, -1, -1, -1, -1, -1, -1, -1, -1,
				-1, -1, -1, -1, -1, -1, -1, -1, -1,
				32, 33, -1, -1, -1, -1, -1, 32, 33,
				40, 41, -1, -1, -1, -1, -1, 40, 41,
		};

		@Override
		public Tilemap create() {
			Tilemap v = super.create();
			updateState();
			return v;
		}

		private void updateState(){
			if (vis != null){
				int[] data = map.clone();
				if (Dungeon.level.map[Dungeon.level.exit()] == Terrain.EXIT) {
					data[3] = 1;
					data[4] = 0;
					data[5] = 2;
					data[13] = 23;
				}
				vis.map(data, tileW);
			}
		}

	}
}
