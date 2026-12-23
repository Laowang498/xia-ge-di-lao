/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士专属剧情线（EinoStrongmanCutscene）：拯救永野一夏后的悲剧剧情。
 * 用户脚本（2026-11-27）：
 *  1. 永野一夏：「我就知道你会来，我们回家吧」（地图飘字）
 *  2. 大力士（哭的emoji）→「好」→ 间隔
 *  3. 永野一夏身旁刷新死灵法师：「这真是温馨的场景呢」
 *  4. 永野一夏面向死灵法师：「不！！又是他你快跑！」
 *  5. 死灵法师：「已经来不及了」→ 锁链勾住玩家拖到离他最近的悬崖边
 *  6. 死灵法师：「和你的爱人说再见吧傻大个」→ 永野一夏：「不！！」
 *  7. 永野一夏走到大力士旁边空格，与大力士互换位置（她站悬崖边）
 *  8. 死灵法师把她推入深渊 →「看来他去找古神了哈哈哈」→ 消失 → 剧情结束恢复
 *
 * 实现要点：
 *  - 复用 CutsceneDirector 时间轴（渲染线程实时演出，模态窗口锁输入）；
 *  - 剧情期间冻结场上全部怪物（参考围攻事件 PASSIVE 冻结范式），结束恢复原状态
 *    → 玩家在演出期间实际免伤（用户确认项）；
 *  - 锁链勾拉复用 effects.Chains + effects.Pushing（Guard 同款，回调只用钉死的 final 引用，
 *    规避 BUG 记忆 2026-11-15「延迟回调读可变字段」的空指针教训）；
 *  - 坠渊为纯视觉（MobSprite.fall），不走 Chasm.mobFall 的死亡结算/天赋钩子；
 *  - 全部位置计算在 play()（Actor 线程）同步完成，失败返回 false → 上层退回原剧情；
 *  - 演出中任何异常由 CutsceneDirector 步骤级保护兜底，永不卡死。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.effects.story;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.EinoIchinatsu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.EinoStoryNecromancer;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.Chains;
import com.shatteredpixel.shatteredpixeldungeon.effects.Effects;
import com.shatteredpixel.shatteredpixeldungeon.effects.Pushing;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MobSprite;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.PathFinder;

import java.util.ArrayList;

public class EinoStrongmanCutscene {

	//台词颜色：永野一夏（粉）/ 死灵法师（暗紫）/ 大力士沿用 COLOR_HERO
	public static final int COLOR_EINO  = 0xFF9FB6;
	public static final int COLOR_NECRO = 0xB18CD9;

	/**
	 * 启动剧情。所有位置/可行性计算在此（Actor 线程）同步完成，
	 * 返回 false 表示无法启动（上层退回原救援剧情），返回 true 表示已接管。
	 */
	public static boolean play( EinoIchinatsu eino ) {
		Hero hero = Dungeon.hero;
		if (hero == null || !hero.isAlive() || Dungeon.level == null) return false;

		final int shePos = eino.pos;

		//死灵法师出生格：她身旁可通行且无人占用的空格
		final int necroPos = findFreeNeighbour( shePos );
		if (necroPos < 0) return false;

		final EinoStoryNecromancer necro = new EinoStoryNecromancer();
		necro.pos = necroPos;

		//悬崖边落点：距死灵法师最近的「可站立且 4 邻接含深渊」的格子（玩家脚下格除外）
		final int cliffPos = findCliffCell( shePos, necroPos, hero.pos );
		if (cliffPos < 0) return false;

		//她要走到的「大力士旁边空格」：可通行、无人占用、与悬崖边落点相邻
		final int walkTarget = findWalkTarget( cliffPos, hero.pos, necroPos );
		if (walkTarget < 0) return false;

		//她的逐格走位路径（贪心距离图；极端情况可为空表 → 跳过走位直接互换）
		final ArrayList<Integer> walkPath = computeWalkPath( shePos, walkTarget );

		//她坠渊的深渊格：悬崖边落点的 4 邻接深渊格（构造上必然存在）
		final int chasmCell = findChasmNeighbour( cliffPos );
		if (chasmCell < 0) return false;

		//剧情期间冻结场上全部怪物（她本人除外）——结束恢复原状态，玩家实际免伤
		final ArrayList<Mob> frozenMobs = new ArrayList<>();
		final ArrayList<Mob.AiState> frozenStates = new ArrayList<>();
		for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
			if (m == eino || !m.isAlive()) continue;
			frozenMobs.add( m );
			frozenStates.add( m.state );
			m.state = m.PASSIVE;
		}

		//熄灭献祭之火（剧情期间免伤的关键前提）：
		//1) evolve 每 Blob 回合会给火区单位无差别 prolong Marked（2s 到期 → sacrifice 献祭玩家，
		//   而 fire 体积会扩散覆盖桥面全部可通行格，剧情中玩家被强制拖入火区必死）；
		//2) 房间清空时 fire 还会 bonusSpawns 随机刷怪打断演出。
		//悲剧剧情本身已无奖励可言，熄灭火完全不影响玩法（fullyClear + blobs.remove 为地牢之弈同款范式）。
		com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire fire =
				(com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire)
						Dungeon.level.blobs.get( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire.class );
		if (fire != null) {
			fire.fullyClear();
			Dungeon.level.blobs.remove( com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire.class );
		}
		//玩家杀前女友时可能已被标记：一并清除，杜绝剧情中/结束后被献祭
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.detach(
				hero, com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire.Marked.class );

		//渲染线程启动演出（SiegeEventLevel.playIntro 同款范式）
		Game.runOnRenderThread( () -> {
			if (Dungeon.level == null || !hero.isAlive()) return;

			final CutsceneDirector director = new CutsceneDirector();
			final int heroPos0 = hero.pos;
			final float camSpeed = 3f;

			//1. 视角→永野一夏：「我就知道你会来，我们回家吧」
			director.addStep( 2.2f, () -> {
				CutsceneDirector.panCameraTo( shePos, camSpeed );
				CutsceneDirector.floatText( shePos, msg( EinoIchinatsu.class, "story_know" ), COLOR_EINO );
			}, null );

			//2. 视角→大力士：哭的 emoji
			director.addStep( 1.2f, () -> {
				CutsceneDirector.panCameraTo( heroPos0, camSpeed );
				CutsceneDirector.floatText( heroPos0, msg( EinoIchinatsu.class, "story_cry" ), CutsceneDirector.COLOR_HERO );
			}, null );

			//3. 大力士：「好」
			director.addStep( 1.5f, () -> CutsceneDirector.floatText(
					heroPos0, msg( EinoIchinatsu.class, "story_ok" ), CutsceneDirector.COLOR_HERO ), null );

			//4. 视角→永野一夏，她身旁刷出死灵法师（烟雾出场）
			director.addStep( 0.6f, () -> {
				CutsceneDirector.panCameraTo( shePos, camSpeed );
				necro.appearAt( necroPos );
			}, null );

			//5. 死灵法师：「这真是温馨的场景呢」
			director.addStep( 2.2f, () -> {
				CutsceneDirector.panCameraTo( necroPos, camSpeed );
				CutsceneDirector.floatText( necroPos, msg( EinoStoryNecromancer.class, "story_warm" ), COLOR_NECRO );
			}, null );

			//6. 永野一夏面向死灵法师
			director.addStep( 0.4f, () -> {
				if (eino.sprite != null) eino.sprite.turnTo( eino.pos, necroPos );
			}, null );

			//7. 永野一夏：「不！！又是他你快跑！」
			director.addStep( 2.2f, () -> {
				CutsceneDirector.panCameraTo( eino.pos, camSpeed );
				CutsceneDirector.floatText( eino.pos, msg( EinoIchinatsu.class, "story_run" ), COLOR_EINO );
			}, null );

			//8. 死灵法师：「已经来不及了」
			director.addStep( 1.8f, () -> {
				CutsceneDirector.panCameraTo( necroPos, camSpeed );
				CutsceneDirector.floatText( necroPos, msg( EinoStoryNecromancer.class, "story_toolate" ), COLOR_NECRO );
			}, null );

			//9. 锁链勾住玩家拖到悬崖边（Chains 落地回调中位移 + Pushing 滑行；只读钉死的 final 引用）
			director.addStep( 1.8f, () -> {
				Sample.INSTANCE.play( Assets.Sounds.CHAINS );
				boolean fxStarted = false;
				if (necro.sprite != null && hero.sprite != null && necro.sprite.parent != null) {
					necro.sprite.zap( heroPos0 );
					necro.sprite.parent.add( new Chains(
							necro.sprite.center(),
							hero.sprite.destinationCenter(),
							Effects.Type.CHAIN,
							() -> pullHero( hero, heroPos0, cliffPos ) ) );
					fxStarted = true;
				}
				if (!fxStarted) {
					pullHero( hero, heroPos0, cliffPos );
				}
			}, null );

			//10. 死灵法师：「和你的爱人说再见吧傻大个」
			director.addStep( 2.4f, () -> {
				CutsceneDirector.panCameraTo( necroPos, camSpeed );
				CutsceneDirector.floatText( necroPos, msg( EinoStoryNecromancer.class, "story_byebye" ), COLOR_NECRO );
			}, null );

			//11. 永野一夏：「不！！」
			director.addStep( 1.5f, () -> {
				CutsceneDirector.panCameraTo( eino.pos, camSpeed );
				CutsceneDirector.floatText( eino.pos, msg( EinoIchinatsu.class, "story_no" ), COLOR_EINO );
			}, null );

			//12. 永野一夏逐格走到大力士旁边空格
			for (int cell : walkPath) {
				director.addStep( 0.16f, () -> CutsceneDirector.walkStep( eino, cell ), null );
			}

			//13. 与大力士互换位置（互换后她站悬崖边、大力士站她原先的安全格）
			director.addStep( 0.9f, () -> {
				int sheFrom = eino.pos;
				int heroFrom = hero.pos;
				//两方位置互换，精灵滑行表现；玩家落位走引擎登记（献祭之火已在剧情开始时熄灭）
				eino.pos = heroFrom;
				hero.pos = sheFrom;
				Dungeon.level.occupyCell( hero );
				if (eino.sprite != null) eino.sprite.move( sheFrom, heroFrom );
				if (hero.sprite != null) hero.sprite.move( heroFrom, sheFrom );
			}, null );

			//14. 死灵法师把永野一夏推入深渊（纯视觉坠渊，不走死亡结算/天赋钩子）
			director.addStep( 1.8f, () -> {
				CutsceneDirector.walkStep( eino, chasmCell );
				if (eino.sprite instanceof MobSprite) {
					((MobSprite) eino.sprite).fall();
				} else if (eino.sprite != null) {
					eino.sprite.killAndErase();
				}
				eino.finishStory();
			}, null );

			//15. 死灵法师面向大力士：「看来他去找古神了哈哈哈」
			director.addStep( 2.4f, () -> {
				CutsceneDirector.panCameraTo( necroPos, camSpeed );
				if (necro.sprite != null) necro.sprite.turnTo( necroPos, hero.pos );
				CutsceneDirector.floatText( necroPos, msg( EinoStoryNecromancer.class, "story_eldritch" ), COLOR_NECRO );
			}, null );

			//16. 死灵法师消失
			director.addStep( 0.9f, () -> necro.vanish(), null );

			director.onFinish( () -> {
				//兜底：任何异常路径下她都必须完成收尾（幂等）
				eino.finishStory();
				//恢复被冻结的怪物原状态
				for (int i = 0; i < frozenMobs.size(); i++) {
					Mob m = frozenMobs.get( i );
					if (m != null && m.isAlive() && Dungeon.level.mobs.contains( m )) {
						m.state = frozenStates.get( i );
					}
				}
				//刷新视野、相机恢复跟随玩家
				Dungeon.observe();
				if (hero.sprite != null) {
					Camera.main.panFollow( hero.sprite, 5f );
				}
			} );

			director.start();
			GameScene.show( director );
			GameScene.effect( new CutsceneDirector.TimelineDriver( director ) );
		} );

		return true;
	}

	/** 锁链落地：玩家逻辑落位 + 滑行表现（只读钉死的 final 引用）。 */
	private static void pullHero( Hero hero, int fromPos, int toPos ) {
		if (hero == null || !hero.isAlive()) return;
		hero.pos = toPos;
		Dungeon.level.occupyCell( hero );
		Actor.add( new Pushing( hero, fromPos, toPos, null ) );
		//英雄被拖拽位移：刷新视野与迷雾（Guard.pullEnemy 同款收尾）
		Dungeon.observe();
		GameScene.updateFog();
	}

	private static String msg( Class<?> cls, String key ) {
		return Messages.get( cls, key );
	}

	//==================== 位置计算（Actor 线程，play() 内同步调用） ====================

	/** 找 base 周围可通行且无人占用的空格（含跨行环绕防护）。 */
	private static int findFreeNeighbour( int base ) {
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = usableNeighbour( base, n );
			if (cell >= 0) return cell;
		}
		return -1;
	}

	/**
	 * 悬崖边落点：在永野一夏周围 RADIUS 格范围内，找「可站立且 4 邻接含深渊」的格子，
	 * 取距 fromPos（死灵法师）最近者；已占用/英雄脚下格跳过。
	 */
	private static final int RADIUS = 6;

	private static int findCliffCell( int shePos, int fromPos, int heroPos ) {
		if (Dungeon.level == null) return -1;
		int w = Dungeon.level.width();
		int best = -1;
		int bestDist = Integer.MAX_VALUE;
		int cx = shePos % w, cy = shePos / w;
		for (int dy = -RADIUS; dy <= RADIUS; dy++) {
			for (int dx = -RADIUS; dx <= RADIUS; dx++) {
				int x = cx + dx, y = cy + dy;
				if (x <= 0 || y <= 0 || x >= w - 1 || y >= Dungeon.level.height() - 1) continue;
				int cell = x + y * w;
				if (cell == heroPos || cell == shePos || cell == fromPos) continue;
				if (!Dungeon.level.passable[cell]) continue;
				if (Actor.findChar( cell ) != null) continue;
				if (hasChasmNeighbour( cell )) {
					int d = Dungeon.level.distance( cell, fromPos );
					if (d < bestDist) {
						bestDist = d;
						best = cell;
					}
				}
			}
		}
		return best;
	}

	/** 她要走的「大力士旁边空格」：可通行、无人占用、与悬崖边落点相邻；优先正交邻格。 */
	private static int findWalkTarget( int cliffPos, int heroPos, int necroPos ) {
		for (int n : PathFinder.NEIGHBOURS4) {
			int cell = usableNeighbour( cliffPos, n );
			if (cell >= 0 && cell != heroPos && cell != necroPos) return cell;
		}
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = usableNeighbour( cliffPos, n );
			if (cell >= 0 && cell != heroPos && cell != necroPos) return cell;
		}
		return -1;
	}

	/** 悬崖边落点的 4 邻接深渊格（构造上必然存在；8 邻接兜底）。 */
	private static int findChasmNeighbour( int cell ) {
		if (Dungeon.level == null) return -1;
		for (int n : PathFinder.NEIGHBOURS4) {
			int c = cell + n;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.map[c] == Terrain.CHASM) return c;
		}
		for (int n : PathFinder.NEIGHBOURS8) {
			int c = cell + n;
			if (c >= 0 && c < Dungeon.level.length() && Dungeon.level.map[c] == Terrain.CHASM) return c;
		}
		return -1;
	}

	private static boolean hasChasmNeighbour( int cell ) {
		return findChasmNeighbour( cell ) >= 0;
	}

	/**
	 * base 的 n 偏移邻格可用性：在关卡内、可通行、无人占用，且带跨行环绕防护
	 * （EinoCaptiveRoom.freeNeighbour 同款口径）。
	 */
	private static int usableNeighbour( int base, int n ) {
		if (Dungeon.level == null) return -1;
		int cell = base + n;
		if (cell < 0 || cell >= Dungeon.level.length()) return -1;
		int w = Dungeon.level.width();
		if (Math.abs( (cell % w) - (base % w) ) > 1) return -1;   //防跨行环绕
		if (!Dungeon.level.passable[cell]) return -1;
		if (Actor.findChar( cell ) != null) return -1;
		return cell;
	}

	/** 贪心距离图路径：from → to，逐格取距离递减的可通行邻格（不可达返回空表）。 */
	private static ArrayList<Integer> computeWalkPath( int from, int to ) {
		ArrayList<Integer> path = new ArrayList<>();
		if (Dungeon.level == null || from < 0 || to < 0 || from == to) return path;

		PathFinder.buildDistanceMap( to, Dungeon.level.passable );
		int cur = from;
		int guard = 0;
		while (cur != to && guard++ < 64) {
			int bestD = PathFinder.distance[cur];
			int best = -1;
			for (int n : PathFinder.NEIGHBOURS8) {
				int nc = usableNeighbour( cur, n );
				if (nc < 0) continue;
				if (nc != to && PathFinder.distance[nc] >= bestD) continue;
				best = nc;
				bestD = PathFinder.distance[nc];
			}
			if (best < 0) break;
			path.add( best );
			cur = best;
		}
		return path;
	}
}
