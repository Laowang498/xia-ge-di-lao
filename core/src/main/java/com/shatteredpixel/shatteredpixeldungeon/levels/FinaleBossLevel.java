/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·第 30 层（克苏鲁最终 BOSS 层）
 *
 * 玩家口径 2026-10-26（T2 落地）：
 *  - 复用第 25 层古神保留；第 30 层不再使用古神占位，改由「克苏鲁」坐镇；
 *  - 场地为 13×13 竞技场（CONSENSUS §场地几何），BOSS 中心 (16,12)，出口 (16,9)；
 *  - 玩家从底部走廊进入（入口 (16,26)），入口/出口外的区域保持不可达；
 *  - 删除「我还没做好」弹层；
 *  - BOSS 死亡后打开出口，通向第 31 层真结局。
 *
 * 不复用 HallsBossLevel.build()/seal()：那一套是第 25 层的随机大厅 + 古神生成，
 * 参数化改写会带来 25 层回归风险；本类自建固定竞技场，并保留原版封印演出要素
 * （入口封死 + 粒子 + Dungeon.observe + BOSS SLAIN 横幅）。
 */

package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.LockedFloor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Cthulhu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.FlameParticle;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class FinaleBossLevel extends HallsBossLevel {

	/** 地图尺寸（与父类一致，保持 32×32 的图集/相机坐标约定）。 */
	private static final int MAP_WIDTH = 32;
	private static final int MAP_HEIGHT = 32;

	/** 竞技场 13×13：x = 10..22，y = 6..18（宽高各 13）。 */
	public static final int ARENA_LEFT = 10;
	public static final int ARENA_TOP = 6;
	public static final int ARENA_SIZE = 13;

	/** BOSS 出生点 / 三阶段终结斩中心。 */
	public static final int CENTER_X = 16;
	public static final int CENTER_Y = 12;

	/** 出口（向下通往第 31 层）。 */
	public static final int EXIT_X = 16;
	public static final int EXIT_Y = 9;

	/** 入口走廊：5 格宽，从竞技场底边 (y=18) 向下延伸到 y=26。 */
	public static final int CORRIDOR_X = 14;
	public static final int CORRIDOR_WIDTH = 5;
	public static final int CORRIDOR_TOP = ARENA_TOP + ARENA_SIZE;   // 19
	public static final int CORRIDOR_BOTTOM = 26;
	private static final int ENTRANCE_X = 16;
	private static final int ENTRANCE_Y = CORRIDOR_BOTTOM;

	/**
	 * 克苏鲁亲手制造的深渊格（南极崩裂斩 / 虚无 / 坠落 / 绝望吧）。
	 * <p>
	 * 这些地形是永久的，BOSS 死亡、读档、阶段判定失效之后依然留在图上；
	 * 原来的判定只看「BOSS 活着且 phase>=2」，一旦 BOSS 死亡就退化成普通坠层（掉到 31 层），
	 * 所以改由本层记录「哪些格是克苏鲁的深渊」，坠落时按格子判定直接处决。
	 * <p>
	 * 随层存档；绝望吧到期还原地形后格子不再是 CHASM，标记自然失效（无需清理）。
	 */
	private java.util.HashSet<Integer> cthulhuChasms = new java.util.HashSet<>();

	/** 记录克苏鲁制造的深渊格。 */
	public void markCthulhuChasm( int cell ) {
		if (cell >= 0 && cell < length()) cthulhuChasms.add( cell );
	}

	public void markCthulhuChasm( int[] cells ) {
		if (cells == null) return;
		for (int cell : cells) markCthulhuChasm( cell );
	}

	/** 该格是否是「克苏鲁制造的、且当前仍为深渊」的格子。 */
	public boolean isCthulhuChasm( int cell ) {
		return cell >= 0 && cell < length()
				&& cthulhuChasms.contains( cell )
				&& map[cell] == Terrain.CHASM;
	}

	/**
	 * 克苏鲁死亡后：BOSS 房（13×13 竞技场）全部地块还原为初始特殊地板。
	 * 南极崩裂斩 / 虚无 / 坠落等制造的深渊不再残留，出口不会被坑洞围住。
	 */
	public void restoreArenaTerrain() {
		for (int y = ARENA_TOP; y < ARENA_TOP + ARENA_SIZE; y++) {
			for (int x = ARENA_LEFT; x < ARENA_LEFT + ARENA_SIZE; x++) {
				Level.set( y * width() + x, Terrain.EMPTY_SP );
			}
		}
		buildFlagMaps();
		cleanWalls();
		GameScene.updateMap();
		if (Dungeon.hero != null) Dungeon.observe();
	}

	/** 该格是否在克苏鲁竞技场内（用于旧档兜底：未记录但 BOSS 二阶段起制造的深渊）。 */
	public boolean inArena( int cell ) {
		if (cell < 0 || cell >= length()) return false;
		int x = cell % width();
		int y = cell / width();
		return x >= ARENA_LEFT && x < ARENA_LEFT + ARENA_SIZE
				&& y >= ARENA_TOP && y < ARENA_TOP + ARENA_SIZE;
	}

	{
		//最终之地：紫黑 + 暗红；覆盖 HallsBossLevel 的大厅色调
		color1 = 0x120A18;
		color2 = 0x3A1020;

		viewDistance = Math.min(4, viewDistance);
	}

	@Override
	public String tilesTex() {
		return Assets.Environment.TILES_FINALE;
	}

	@Override
	public String waterTex() {
		return Assets.Environment.WATER_HALLS;
	}

	// ==================================================================
	// 地图
	// ==================================================================

	@Override
	protected boolean build() {
		setSize( MAP_WIDTH, MAP_HEIGHT );

		//13×13 竞技场：特殊地板（与原版 BOSS 平台一致，不可放置陷阱）
		Painter.fill( this, ARENA_LEFT, ARENA_TOP, ARENA_SIZE, ARENA_SIZE, Terrain.EMPTY_SP );

		//底部入口走廊（与竞技场底边直接连通，无门）
		Painter.fill( this, CORRIDOR_X, CORRIDOR_TOP, CORRIDOR_WIDTH,
				CORRIDOR_BOTTOM - CORRIDOR_TOP + 1, Terrain.EMPTY );

		//入口（进入本层时英雄落在最下方）
		int entranceCell = ENTRANCE_Y * width() + ENTRANCE_X;
		LevelTransition entrance = new LevelTransition( this, entranceCell, LevelTransition.Type.REGULAR_ENTRANCE );
		transitions.add( entrance );
		map[entranceCell] = Terrain.ENTRANCE;

		//出口：可站立区域为 (15..17, 9..10)，中心 (16,9)
		int exitCell = EXIT_Y * width() + EXIT_X;
		LevelTransition exit = new LevelTransition( this, exitCell, LevelTransition.Type.REGULAR_EXIT );
		//出口可站立区域：文档口径 y = 9..10（向下一格），左右各扩一格
		exit.bottom++;
		exit.left--;
		exit.right++;
		transitions.add( exit );

		for (int i = 0; i < length; i++) {
			passable[i] = (Terrain.flags[map[i]] & Terrain.PASSABLE) != 0;
		}

		//入口/出口必须连通，否则 build 失败会触发重抽（本层是固定布局，失败即为实现错误）
		return PathFinder.getStep( entrance(), exit(), passable ) != -1;
	}

	// ==================================================================
	// 封印 / 生成 BOSS
	// ==================================================================

	@Override
	public void seal() {
		if (!locked) {
			locked = true;
			if (Dungeon.hero != null && Dungeon.hero.isAlive()) {
				Buff.affect( Dungeon.hero, LockedFloor.class );
			}
		}

		Statistics.qualifiedForBossChallengeBadge = true;

		//入口落石封死（沿用原版表现），BOSS 战期间英雄无法原路返回
		int entrance = entrance();
		set( entrance, Terrain.EMPTY_SP );
		GameScene.updateMap( entrance );
		CellEmitter.get( entrance ).start( FlameParticle.FACTORY, 0.1f, 10 );
		Dungeon.observe();

		Cthulhu boss = new Cthulhu();
		boss.pos = exit() + width() * 3;   //(16,9) → (16,12) 竞技场中心

		//中心被其它单位占用时，把它们推到相邻空格（与原版 BOSS 生成一致）
		if (Actor.findChar( boss.pos ) != null) {
			ArrayList<Integer> candidates = new ArrayList<>();
			for (int i : PathFinder.NEIGHBOURS8) {
				if (Actor.findChar( boss.pos + i ) == null) {
					candidates.add( boss.pos + i );
				}
			}
			Char ch = Actor.findChar( boss.pos );
			if (!candidates.isEmpty()) {
				ch.pos = Random.element( candidates );
			} else {
				ch.pos = boss.pos + 2 * width();
			}
			Actor.add( new Pushing( ch, boss.pos, ch.pos ) );
		}

		GameScene.add( boss );
	}

	/** 第 30 层不做古神层的四柱/坍塌演出。 */
	@Override
	public void startFinale() {
		// no-op
	}

	@Override
	public Actor addRespawner() {
		//BOSS 只在 seal() 时生成一次；入口封死后无需补充刷怪器
		return null;
	}

	// ==================================================================
	// 存档：克苏鲁深渊格（BOSS 死亡/读档后仍要能判定「掉进去=处决」）
	// ==================================================================

	private static final String CTHULHU_CHASMS = "cthulhu_chasms";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		int[] cells = new int[cthulhuChasms.size()];
		int i = 0;
		for (Integer cell : cthulhuChasms) cells[i++] = cell;
		bundle.put( CTHULHU_CHASMS, cells );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		cthulhuChasms.clear();
		if (bundle.contains( CTHULHU_CHASMS )) {
			for (int cell : bundle.getIntArray( CTHULHU_CHASMS )) {
				if (cell >= 0 && cell < length()) cthulhuChasms.add( cell );
			}
		}
	}

	// ==================================================================
	// 音乐：按阶段切换
	// ==================================================================

	@Override
	public void playLevelMusic() {
		if (locked) {
			int phase = 1;
			for (Mob m : mobs) {
				if (m instanceof Cthulhu) {
					phase = ((Cthulhu) m).phase;
					break;
				}
			}
			switch (phase) {
				case 2:
					Music.INSTANCE.play( Assets.Music.FINALE_BOSS_B, true );
					break;
				case 3:
					Music.INSTANCE.play( Assets.Music.FINALE_CHASE, true );
					break;
				default:
					Music.INSTANCE.play( Assets.Music.FINALE_BOSS_A, true );
					break;
			}
		} else {
			Music.INSTANCE.play( Assets.Music.FINALE_AMBIENT, true );
		}
	}
}
