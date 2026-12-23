/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 战火支线BOSS「RZB-YQ60型终结机器人」召唤物：炸弹小人（RZBBombMinion）
 * - 存活 7 回合（游戏时间口径，移动 0.5 回合/格）、移速 2、Property.NO_COLLISION（可穿过其他角色）；
 * - 2 血；受物理/魔法伤害每击固定 1（绝命头目 Challenges.STRONGER_BOSSES 或词条挑战
 *   Challenges.AFFIX_CHALLENGE 时为 4，减免后取固定值）；
 * - 追踪"视野内可见的"敌人：隐身 / 自身视野外（烟雾遮蔽按 updateFieldOfView 口径计入 LOS）/ 英雄失明 → 不追踪；
 * - 与目标距离 ==1 时停止移动，标记自身十字半径 2（9 格，GameScene.targetedCell，延迟 1 回合）；
 *   下回合十字范围爆炸 20~45 物理（爆炸特效+音效，伤害来源归本召唤物）后自毁；
 * - 存档：持久化 life / armed；不入图鉴（未注册 Bestiary 即被忽略）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BombMinionSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.LinkedHashSet;

public class RZBBombMinion extends Mob {

	/** 存续回合数（游戏时间口径：移动 0.5 回合/格，待机 1 回合）。 */
	public static final float TURNS = 7f;

	/** 十字爆炸伤害区间（物理）。 */
	public static final int BLAST_MIN = 20;
	public static final int BLAST_MAX = 45;

	/** 十字半径（臂长 2 → 共 9 格）。 */
	public static final int CROSS_RADIUS = 2;

	/** 存续剩余（回合）。 */
	public float life = TURNS;

	/** 是否已标记爆炸（标记后的下一回合炸）。 */
	private boolean armed = false;

	{
		//贴图复用工程现有炸弹小人精灵（本次不新增美术资源）
		spriteClass = BombMinionSprite.class;

		EXP = 0;
		maxLvl = 0;

		HP = HT = 2;
		defenseSkill = 0;

		//移速 2：每走 1 格只消耗 0.5 回合行动
		baseSpeed = 2f;

		//没有碰撞体积：其他单位寻路/移动可穿过其所在格
		properties.add( Property.NO_COLLISION );

		//不走 Mob 状态机（覆写 act 自定义行为）：置 WANDERING 避免精灵显示"沉睡"标记
		state = WANDERING;
	}

	//==================== 行为 ====================
	@Override
	protected boolean act() {

		//视野数组维护（与 Char.act 同口径）
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		//已标记：下一回合十字范围爆炸并自毁
		if (armed) {
			explode();
			return true;
		}

		//存续到期：直接消散（不爆炸）
		if (life <= 0f) {
			expire();
			return true;
		}

		//被定身/冻结：本回合不移动（仍计入存续时间）
		if (paralysed > 0) {
			spend( TICK );
			life -= TICK;
			return true;
		}

		//索敌：仅追踪"可见"的敌人；目标死亡/不可见后转最近可见敌人
		if (enemy == null || !enemy.isAlive() || !Actor.chars().contains( enemy ) || !isVisible( enemy )) {
			enemy = findVisibleEnemy();
		}

		if (enemy != null) {

			//与目标距离 ==1：停止移动，标记自身十字半径2（9格），延迟1回合
			if (Dungeon.level.distance( pos, enemy.pos ) <= 1) {
				armCross();
				return true;
			}

			//追踪：无视一切单位阻挡（NO_COLLISION），只尊重地形可通行
			int step = nextStepToward( enemy.pos );
			if (step != -1 && step != pos) {
				int oldPos = pos;
				move( step );
				spend( 1f / speed() );
				life -= 1f / speed();
				if (pos != oldPos) {
					return moveSprite( oldPos, pos );
				}
			}
		}

		//待机：无敌人 / 无路可走（原地等待，仍计入存续时间）
		spend( TICK );
		life -= TICK;
		return true;
	}

	/** 最近的"可见"敌人（无则 null）。 */
	private Char findVisibleEnemy() {
		if (Dungeon.level == null) return null;
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL) continue;
			if (!isVisible( ch )) continue;
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	/**
	 * 目标是否"可见"：
	 * - 隐身 → 看不见；
	 * - 自身视野之外 → 看不见（Dungeon.level.updateFieldOfView 对本怪（非友方单位）
	 *   已把"烟雾遮蔽 + 墙体遮挡"计入 LOS 阻挡，故烟雾遮蔽自然生效）；
	 * - 英雄处于失明状态 → 本回合不追踪（口径见报告，列为实机验证项）。
	 */
	private boolean isVisible( Char target ) {
		if (target == null || !target.isAlive()) return false;
		if (target.invisible > 0) return false;
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length() || !fieldOfView[target.pos]) {
			return false;
		}
		if (target == Dungeon.hero && Dungeon.hero.buff( Blindness.class ) != null) return false;
		return true;
	}

	/** 下一步：沿"无视单位"的路径走向目标（chars=false：可穿过/叠上任意单位）；无路返回 -1。 */
	private int nextStepToward( int target ) {
		if (target < 0 || target == pos) return -1;
		PathFinder.Path p = Dungeon.findPath( this, target, Dungeon.level.passable, fieldOfView, false );
		if (p == null || p.isEmpty()) return -1;
		return p.getFirst();
	}

	//==================== 标记 → 爆炸 ====================

	/** 标记自身十字半径2（9格）并消耗 1 回合（下回合结算爆炸）。 */
	private void armCross() {
		armed = true;
		for (int c : crossCells( pos )) {
			GameScene.targetedCell( c, 1f );
		}
		spend( TICK );
	}

	/** 十字范围（中心 + 上下左右各 2 格，共 9 格；越界/换行已剔除）。 */
	private ArrayList<Integer> crossCells( int center ) {
		LinkedHashSet<Integer> cells = new LinkedHashSet<>();
		int w = Dungeon.level.width();
		int h = Dungeon.level.height();
		int cx = center % w;
		int cy = center / w;
		for (int i = -CROSS_RADIUS; i <= CROSS_RADIUS; i++) {
			int hx = cx + i;		//水平臂
			if (hx >= 0 && hx < w) cells.add( cy * w + hx );
			int vy = cy + i;		//垂直臂
			if (vy >= 0 && vy < h) cells.add( vy * w + cx );
		}
		return new ArrayList<>( cells );
	}

	/** 十字范围爆炸：对范围内敌方单位（英雄/其盟友）造成 20~45 物理后自毁。 */
	private void explode() {
		int cell = pos;

		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		if (Dungeon.level.heroFOV[cell]) {
			CellEmitter.center( cell ).burst( BlastParticle.FACTORY, 30 );
		}

		ArrayList<Integer> cells = crossCells( cell );
		for (int c : cells) {
			if (Dungeon.level.heroFOV[c]) {
				CellEmitter.get( c ).burst( SmokeParticle.FACTORY, 4 );
			}
		}

		int dmg = Random.NormalIntRange( BLAST_MIN, BLAST_MAX );
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL) continue;	//只打敌方（不伤BOSS/友军）
			if (!cells.contains( ch.pos )) continue;
			ch.damage( dmg, this );		//伤害来源归本召唤物
		}

		die( null );
	}

	/** 到期消散：放出白烟后直接消失（不爆炸）。 */
	private void expire() {
		if (sprite != null && sprite.parent != null) {
			sprite.emitter().burst( SmokeParticle.FACTORY, 6 );
		}
		die( null );
	}

	//==================== 受击（每击固定伤害） ====================
	@Override
	public void damage( int dmg, Object src ) {
		if (dmg <= 0 || !isAlive()) return;
		//受物理/魔法伤害每击固定值：常规 1；绝命头目/词条挑战 4（减免后取固定值）
		int fixed = (Dungeon.isChallenged( Challenges.STRONGER_BOSSES )
				|| Dungeon.isChallenged( Challenges.AFFIX_CHALLENGE )) ? 4 : 1;
		super.damage( fixed, src );
	}

	@Override
	public void rollToDropLoot() {
		//召唤物不掉落
	}

	/** 召唤物名称（无 messages 词条，硬编码中文，避免 !!!NO TEXT FOUND!!!，口径同 TimeLord.Mirror）。 */
	@Override
	public String name() {
		return "炸弹小人";
	}

	@Override
	public String toString() {
		return name();
	}

	//==================== 序列化 ====================
	private static final String LIFE  = "life";
	private static final String ARMED = "armed";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LIFE, life );
		bundle.put( ARMED, armed );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		life = bundle.getFloat( LIFE );
		armed = bundle.getBoolean( ARMED );
	}
}