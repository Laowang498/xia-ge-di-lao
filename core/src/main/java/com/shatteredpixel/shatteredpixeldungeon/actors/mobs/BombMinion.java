/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 炸弹小人（炸弹工厂·5阶特殊近战武器召唤物）：
 * - 每次普攻消耗 1 充能在英雄身旁 1 格空格召唤；
 * - 持续 7 回合（到期直接消散，不爆炸）；移速 2（每格消耗 0.5 回合行动）；
 * - 没有碰撞体积（Property.NO_COLLISION：其他单位寻路/移动可穿过其所在格）；
 * - 没有血量（任何伤害都不生效）；不可被选取（Property.UNSELECTABLE，点击其所在格无任何反应）；
 * - 追踪目标 = 普攻攻击的目标；目标死后转最近敌人；无敌人则原地待机；
 * - 与任一敌人重合时立即爆炸；佩戴召唤物戒指时敌人进入十字范围（同格或上下左右 1 格）即提前引爆；
 * - 爆炸对十字范围（中心 + 上下左右）内的敌人造成伤害：武器伤害 roll × 炸弹增幅 × 召唤物增幅，
 *   可暴击（召唤瞬间捕获武器暴击率/倍率），不穿墙（仅非实心格），会被盾牌抵挡（持盾单位近战口径格挡）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SmokeParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRing;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.SummonRingFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfTeleportation;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.BombFactory;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BombMinionSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class BombMinion extends Mob {

	/** 存续回合数（游戏时间口径：移动 0.5 回合/格，待机 1 回合）。 */
	public static final float TURNS = 7f;

	/**
	 * 硬兜底：最多行动次数。正常情况下 life 每行动一次至少扣 0.5 回合，7 回合最多约 14 次行动；
	 * 该上限只用于「life 因异常未能递减」时强制自毁，杜绝杀不死又点不到的残骸永久留在场上（2026-12-10 C1）。
	 */
	public static final int HARD_ACTS = 64;

	/** 已行动次数（硬兜底计数，随存档持久化）。 */
	private int acts = 0;

	/** 爆炸伤害区间：召唤瞬间按武器等级固定（min=10+2×lvl，max=20+8×lvl）。 */
	public int dmgMin = 10;
	public int dmgMax = 20;

	/** 可暴击：召唤瞬间捕获的武器暴击率 / 暴击倍率（含传奇天赋·种子暴击加成）。 */
	public float critChance = 0f;
	public float critMult = 1.5f;

	/** 存续剩余（回合）。 */
	public float life = TURNS;

	{
		spriteClass = BombMinionSprite.class;

		EXP = 0;
		maxLvl = 0;

		//移速 2：每走 1 格只消耗 0.5 回合行动 → 等效每回合 2 格
		baseSpeed = 2f;

		//没有碰撞体积 + 不可被选取（均为可复用属性；isUntargetable() 默认读取 UNSELECTABLE）
		properties.add( Property.NO_COLLISION );
		properties.add( Property.UNSELECTABLE );

		//不走 Mob 状态机（覆写 act 自定义行为）：置 WANDERING 避免精灵显示"沉睡"标记
		state = WANDERING;

		alignment = Alignment.ALLY;
	}

	/** 在指定格召唤一个炸弹小人（追踪目标 = 本次普攻攻击的目标；伤害/暴击按武器瞬间口径固定）。 */
	public static BombMinion spawn( Hero hero, int pos, Char target, BombFactory factory ) {

		BombMinion m = new BombMinion();

		int lvl = (factory == null) ? 0 : factory.level();
		m.dmgMin = (factory == null) ? 10 : factory.min( lvl );
		m.dmgMax = (factory == null) ? 20 : factory.max( lvl );

		//可暴击：捕获武器暴击率（含种子暴击传奇天赋）与暴击倍率
		m.critChance = (factory == null) ? 0f
				: AffixStats.critChance( factory )
					+ com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs.seedCritBonusChance();
		m.critMult = (factory == null) ? 1.5f : AffixStats.critMultiplier( factory );

		//追踪目标：仅接受存活的敌对单位（否则首回合自动转最近敌人）
		m.enemy = (target != null && target.isAlive() && target.alignment == Alignment.ENEMY) ? target : null;

		GameScene.add( m );
		ScrollOfTeleportation.appear( m, pos );

		return m;
	}

	//======================================================================
	// 行为
	//======================================================================

	@Override
	protected boolean act() {

		//硬兜底：行动次数超限立即自毁（不依赖 life 是否正常递减）
		if (hardExpired( acts )) {
			expire();
			return true;
		}
		acts++;

		//视野数组初始化（与 Char.act 同口径；本怪寻路不依赖视野，但保持数据完整）
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()){
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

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

		//索敌：优先普攻指定的追踪目标；目标死亡/离场后转为最近的敌人；无敌人则原地待机
		if (enemy == null || !enemy.isAlive() || !Actor.chars().contains(enemy)) {
			enemy = findNearestEnemy();
		}

		if (enemy != null) {

			//爆炸判定：与任一敌人重合立即爆炸；佩戴召唤物戒指时敌人进入十字范围即提前引爆
			if (enemyInBlastRange()) {
				explode();
				return true;
			}

			//追踪：无视一切单位阻挡（可穿过/叠上任意单位），只尊重地形可通行
			int step = nextStepToward( enemy.pos );
			if (step != -1 && step != pos) {
				int oldPos = pos;
				move( step );
				spend( 1f / speed() );
				life -= 1f / speed();
				if (pos != oldPos) {
					//移动后立即复核（可能刚好与敌人重合 / 佩戴戒指时进入十字）
					if (enemyInBlastRange()) {
						explode();
						return true;
					}
					return moveSprite( oldPos, pos );
				}
			}
		}

		//待机：无敌人 / 无路可走（原地等待，仍计入存续时间）
		spend( TICK );
		life -= TICK;
		return true;
	}

	/** 最近的敌人（无则 null；用于追踪目标死亡后的转火）。 */
	private Char findNearestEnemy() {
		if (Dungeon.level == null) return null;
		Char best = null;
		int bestDist = Integer.MAX_VALUE;
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment != Alignment.ENEMY) continue;
			int d = Dungeon.level.distance( pos, ch.pos );
			if (d < bestDist) {
				bestDist = d;
				best = ch;
			}
		}
		return best;
	}

	/** 下一步：沿"无视单位"的路径走向目标（chars=false：可穿过/叠上任意单位）；无路返回 -1。 */
	private int nextStepToward( int target ) {
		if (target < 0 || target == pos) return -1;
		PathFinder.Path p = Dungeon.findPath( this, target, Dungeon.level.passable, fieldOfView, false );
		if (p == null || p.isEmpty()) return -1;
		return p.getFirst();
	}

	/**
	 * 是否满足爆炸条件：与任一存活敌人重合（同格）；
	 * 佩戴召唤物戒指时敌人处于十字范围（同格或上下左右 1 格）亦可（提前引爆）。
	 */
	private boolean enemyInBlastRange() {
		boolean ring = SummonRing.isWorn();
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment != Alignment.ENEMY) continue;
			if (ch.pos == pos) return true;
			if (ring && inCrossRange( pos, ch.pos )) return true;
		}
		return false;
	}

	/** 十字范围判定：同格或上下左右 1 格（不含斜角）。 */
	private static boolean inCrossRange( int a, int b ) {
		int w = Dungeon.level.width();
		int dx = Math.abs( a % w - b % w );
		int dy = Math.abs( a / w - b / w );
		return dx + dy <= 1;
	}

	//======================================================================
	// 爆炸
	//======================================================================

	/** 引爆：对十字范围敌人结算伤害后消散（无尸体/无掉落）。 */
	private void explode() {

		int cell = pos;

		Sample.INSTANCE.play( Assets.Sounds.BLAST );
		if (Dungeon.level.heroFOV[cell]) {
			CellEmitter.center( cell ).burst( BlastParticle.FACTORY, 30 );
		}

		//十字波及格：中心 + 上下左右（不穿墙：地图外圈/实心格跳过）
		ArrayList<Integer> cells = new ArrayList<>();
		cells.add( cell );
		for (int i : PathFinder.NEIGHBOURS4) {
			int c = cell + i;
			if (!Dungeon.level.insideMap( c )) continue;
			if (Dungeon.level.solid[c]) continue;
			cells.add( c );
		}

		for (int c : cells) {
			if (Dungeon.level.heroFOV[c]) {
				CellEmitter.get( c ).burst( SmokeParticle.FACTORY, 4 );
			}
		}

		//逐目标结算（用坐标集合判定，兼容"中心格与敌人重合"的情形）
		for (Char ch : Actor.chars()) {
			if (ch == null || ch == this || !ch.isAlive()) continue;
			if (ch.alignment != Alignment.ENEMY) continue;	//只打敌人（不伤英雄/友军）
			if (!cells.contains( ch.pos )) continue;
			dealExplosionDamage( ch );
		}

		die( null );
	}

	/** 单个目标的爆炸伤害结算：武器 roll → 炸弹增幅 → 召唤物增幅 → 暴击 → 防御 → 盾牌格挡 → damage()。 */
	private void dealExplosionDamage( Char ch ) {

		float dmg = Random.NormalIntRange( dmgMin, dmgMax );

		//词条挑战：炸弹增幅
		dmg *= AffixStats.bombMultiplier();

		//召唤物增幅（召唤物戒指倍率 + "召唤物增幅"词条，统一走召唤物口径）
		dmg = SummonRingFuncs.applyAttackBonus( this, dmg );

		//暴击（召唤瞬间捕获的武器暴击率/倍率；飘字与武器暴击同款）
		boolean crit = critChance > 0f && Random.Float() < critChance;
		if (crit) {
			dmg *= critMult;
		}

		//护甲减免（与近战武器命中同口径：楼层缩放 → BOSS词条 → 怪物词条防御）
		int drRaw = Math.round( ch.drRoll() * AscensionChallenge.statModifier( ch ) );
		drRaw = Math.round( drRaw
				* com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs.drMultiplier( ch ) );
		if (ch instanceof Mob) {
			drRaw += com.shatteredpixel.shatteredpixeldungeon.actors.mobaffix.MobAffixFuncs.defenseBonusRoll( ch );
		}
		int finalDmg = Math.round( dmg ) - drRaw;

		if (finalDmg > 0) {
			//会被盾牌抵挡：持盾单位（老鼠守卫/持盾骷髅等）按近战口径走格挡判定（完全格挡则不结算伤害）
			if (ch instanceof Mob) {
				ShieldPool pool = ((Mob) ch).shieldPool();
				if (pool != null && !pool.broken()) {
					finalDmg = ch.defenseProc( this, finalDmg );
				}
			}
			if (finalDmg > 0) {
				ch.critDamageFloat = crit;
				try {
					ch.damage( finalDmg, this );
				} finally {
					ch.critDamageFloat = false;
				}
			}
		}
	}

	//======================================================================
	// 存续 / 免疫
	//======================================================================

	/** 到期消散：放出白烟后直接消失（不爆炸）。 */
	private void expire() {
		if (sprite != null && sprite.parent != null) {
			sprite.emitter().burst( SmokeParticle.FACTORY, 6 );
		}
		die( null );
	}

	/** 硬兜底判定（纯函数，便于无头夹具验证）：行动次数是否已达上限。 */
	public static boolean hardExpired( int acts ){
		return acts >= HARD_ACTS;
	}

	/** 没有血量：任何伤害都不生效（不可被打死；存续只由 life 到期 / 爆炸决定）。 */
	@Override
	public void damage( int dmg, Object src ) {
		//无血量单位：完全免疫伤害（不扣血、不死亡、无受击反馈）
	}

	/** 无血量单位不参与受击反应（不转移索敌、不计偷袭/吸血等）。 */
	@Override
	public int defenseProc( Char enemy, int damage ) {
		return damage;
	}

	@Override
	public void rollToDropLoot() {
		//召唤物不掉落
	}

	//======================================================================
	// 序列化
	//======================================================================

	private static final String LIFE        = "life";
	private static final String DMG_MIN     = "dmg_min";
	private static final String DMG_MAX     = "dmg_max";
	private static final String CRIT_CHANCE = "crit_chance";
	private static final String CRIT_MULT   = "crit_mult";
	private static final String ACTS        = "acts";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LIFE, life );
		bundle.put( DMG_MIN, dmgMin );
		bundle.put( DMG_MAX, dmgMax );
		bundle.put( CRIT_CHANCE, critChance );
		bundle.put( CRIT_MULT, critMult );
		bundle.put( ACTS, acts );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		life = bundle.getFloat( LIFE );
		dmgMin = bundle.getInt( DMG_MIN );
		dmgMax = bundle.getInt( DMG_MAX );
		critChance = bundle.getFloat( CRIT_CHANCE );
		critMult = bundle.getFloat( CRIT_MULT );
		acts = bundle.getInt( ACTS );
		//存档里的残值不得越界：life 夹回 [0, TURNS]，行动次数不得为负
		if (life > TURNS) life = TURNS;
		if (life < 0f) life = 0f;
		if (acts < 0) acts = 0;
	}
}