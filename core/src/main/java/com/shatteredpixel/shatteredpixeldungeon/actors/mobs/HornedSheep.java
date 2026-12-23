/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 角羊：稀有中立单位（6~9 / 11~14 / 16~19 层，每层 4% 补位）。
 *
 * 三档数值（按楼层）：HP 40/60/80、防御 0~10/1~14/2~18、命中 12/20/30、
 * 闪避 14/20/26、攻击 3~15/6~23/8~30、闪电链 9~15/12~20/15~35；经验 5；移速 1。
 *
 * 被动中立：不主动攻击玩家，受伤害或负面状态后转敌对（照巨剑守卫模板）。
 *
 * 特性·带电（永久至死亡，随档持久化）：
 *   - 受到电流伤害时触发；生成时 2% 概率天生带电
 *   - 角发光 + 电流环绕（每回合火花粒子，不额外增帧）
 *   - 近战命中额外 5~9 点电流伤害
 *   - 解锁远程：可见目标 >= 2 格时发射闪电链（主目标 + 3 跳，每跳固定 50%，不连锁自身），冷却 1 回合
 *
 * 技能1·冲刺（冷却 9）：标记朝目标正交主轴方向 4 格处的空格；下回合沿路径冲刺，
 *   命中第一个敌人即停下，造成 10~20 物理伤害并击退 1 格；无敌人则移动到标记格。
 *   标记格被占用时不释放技能（不进入冷却）。
 *
 * 技能2·闪电团（冷却 12，初始 4）：标记目标周围 1 格（不含其所在格）；
 *   下回合对标记地块释放 ElectricField（4 回合 / 5~7 电流 / 麻痹 2 回合 / 含自伤）。
 *
 * 掉落：必定神秘的肉；20% 电击符石；15% 充能卷轴；带电则必定掉落 电羊回旋角 x1（0 级）。不掉金币。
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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ElectricField;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Lightning;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.SparkParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.food.MysteryMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfRecharging;
import com.shatteredpixel.shatteredpixeldungeon.items.stones.StoneOfShock;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.ElectricHorn;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Door;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HornedSheepSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

@SuppressWarnings({"rawtypes"})
public class HornedSheep extends Mob implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	// ==================== 三档数值 ====================
	//2026-11-06 玩家口径：基础生命 +50（原 40/60/80）
	private static final int[] HP_T    = {90, 110, 130};
	private static final int[] DR_MIN  = {0, 1, 2};
	private static final int[] DR_MAX  = {10, 14, 18};
	private static final int[] ACC     = {12, 20, 30};
	private static final int[] EVA     = {14, 20, 26};
	private static final int[] DMG_MIN = {3, 6, 8};
	private static final int[] DMG_MAX = {15, 23, 30};
	private static final int[] CH_MIN  = {9, 12, 15};
	private static final int[] CH_MAX  = {15, 20, 35};

	// 远程闪电链冷却
	private static final int ZAP_CD = 1;
	// 冲刺技能
	private static final int DASH_CD = 9;
	private static final int DASH_LEN = 4;
	private static final int DASH_DMG_MIN = 10;
	private static final int DASH_DMG_MAX = 20;
	// 闪电团技能
	private static final int FIELD_CD = 12;
	private static final int FIELD_INITIAL_CD = 4;
	// 带电近战附加电流
	private static final int MELEE_ELEC_MIN = 5;
	private static final int MELEE_ELEC_MAX = 9;
	// 天生带电概率
	private static final float NATIVE_CHARGED_CHANCE = 0.02f;
	private static final float TIME_TO_ZAP = 1f;

	/**
	 * 电流伤害来源集合：以原版 Char.Property.ELECTRIC 的免疫集为权威定义，
	 * 再加上本 mod 的电羊回旋角、自建电能场、以及本怪自身的闪电链标记。
	 */
	private static final HashSet<Class> ELECTRIC_SOURCES = new HashSet<>();

	static {
		ELECTRIC_SOURCES.addAll(Char.Property.ELECTRIC.immunities());
		ELECTRIC_SOURCES.add(LightningBolt.class);
		ELECTRIC_SOURCES.add(ElectricField.class);
		ELECTRIC_SOURCES.add(ElectricHorn.class);
	}

	/** 本怪闪电链的伤害标记（同时登记进 AntiMagic.RESISTS 以支持抗魔减免） */
	public static class LightningBolt {
	}

	/** 棋局角羊电流伤害标记（不进入 AntiMagic.RESISTS，不受法术增幅，吃电流抗性并按元素类统计）。 */
	public static class ChessLightningDamage {
	}

	/** 棋局红色闪电链附加 20% 真实伤害标记。 */
	public static class ChessRedLightningTrueDamage {
	}

	// ==================== 棋局常量与状态（2026-12-11） ====================
	public static final int CHESS_RANGE = 5;
	public static final int CHESS_RED_EVERY = 3; // 每 3 次攻击后第 4 次发射红色闪电链

	private int chessAttackCount = 0;

	public int chessAttacksUntilRed() {
		int mod = chessAttackCount % (CHESS_RED_EVERY + 1);
		return CHESS_RED_EVERY - mod;
	}

	public static int chessRedMaxChain(int star) {
		return star >= 3 ? 5 : star == 2 ? 2 : 1;
	}

	public static int chessRedDecayPct(int star) {
		return star >= 3 ? 15 : star == 2 ? 20 : 25;
	}

	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null) {
			tier = Math.max(0, Math.min(2, unit.tier - 2)); // 3阶→档1(20/20)，4阶→档2(30/26)
			defenseSkill = EVA[tier];
			charged = true;
			nativeChargeRolled = true;
			zapCooldown = 0;
			dashing = false;
			fieldMarkCells.clear();
			chessAttackCount = 0;
		}
	}

	/** 楼层 -> 档位：6~9=0，11~14=1，16~19=2 */
	public static int tierFor(int depth) {
		if (depth >= 16) return 2;
		if (depth >= 11) return 1;
		return 0;
	}

	// 档位（随档持久化）
	private int tier = 0;

	// 带电状态（永久至死亡，随档持久化）
	public boolean charged = false;
	// 天生带电判定是否已执行（随档持久化）
	private boolean nativeChargeRolled = false;
	private boolean checkLoadedOverlap = false;

	// 冷却与技能状态
	private int zapCooldown = 0;
	private int dashCooldown = 0;
	private int fieldCooldown = FIELD_INITIAL_CD;
	private boolean dashing = false;
	private int dashMarkCell = -1;
	private int dashDir = 0;
	private ArrayList<Integer> fieldMarkCells = new ArrayList<>();

	{
		spriteClass = HornedSheepSprite.class;

		EXP = 5;
		maxLvl = 24;

		alignment = Alignment.NEUTRAL;
		state = PASSIVE;
	}

	public HornedSheep() {
		super();
		tier = tierFor(Dungeon.depth);
		HP = HT = HP_T[tier];
		// 词条模式：最大生命值 +50%（仅生成时生效，随档持久化）
		if (Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)) {
			HT = Math.round(HT * 1.5f);
			HP = HT;
		}
		defenseSkill = EVA[tier];
	}

	// ==================== 属性 ====================

	@Override
	public int damageRoll() {
		if (chessUnit != null) {
			return Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax);
		}
		return Random.NormalIntRange(DMG_MIN[tier], DMG_MAX[tier]);
	}

	@Override
	public int attackSkill(Char target) {
		return ACC[tier];
	}

	@Override
	public int drRoll() {
		if (chessUnit != null) {
			return super.drRoll();
		}
		return Random.NormalIntRange(DR_MIN[tier], DR_MAX[tier]);
	}

	// 灵视属性面板：给出纯函数包络区间
	@Override
	public int[] displayDamageRange() {
		return new int[]{DMG_MIN[tier], DMG_MAX[tier]};
	}

	private int chainMin() {
		return CH_MIN[tier];
	}

	private int chainMax() {
		return CH_MAX[tier];
	}

	// ==================== 带电 ====================

	private void setCharged(boolean value) {
		if (charged == value) {
			return;
		}
		charged = value;
		if (value && sprite != null) {
			sprite.emitter().burst(SparkParticle.FACTORY, 10);
			if (Dungeon.level != null && Dungeon.level.heroFOV[pos]) {
				sprite.showStatus(CharSprite.POSITIVE, Messages.get(this, "charged"));
			}
		}
	}

	private static boolean isElectric(Object src) {
		if (src == null) {
			return false;
		}
		return ELECTRIC_SOURCES.contains(src.getClass());
	}

	// ==================== 中立 -> 敌对 ====================

	/**
	 * 中立但可被玩家主动攻击：点击角羊 = 攻击。
	 * 默认 Mob 实现对非敌对阵营返回 true，点击只会"交互/换位"，导致打不到它
	 * （与火鸡/木偶/火焰史莱姆同口径）。
	 */
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	private void becomeHostile(Object src) {
		if (alignment != Alignment.NEUTRAL) {
			return;
		}
		alignment = Alignment.ENEMY;
		if (src instanceof Char && ((Char) src).isAlive()) {
			aggro((Char) src);
		} else if (Dungeon.hero != null) {
			aggro(Dungeon.hero);
		}
		state = HUNTING;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (dmg > 0 && isElectric(src)) {
			setCharged(true);
		}
		becomeHostile(src);
		super.damage(dmg, src);
	}

	@Override
	public boolean add(Buff buff) {
		if (super.add(buff)) {
			if (buff.type == Buff.buffType.NEGATIVE) {
				becomeHostile(null);
			}
			return true;
		}
		return false;
	}

	// 中立：不接受引诱
	@Override
	public void beckon(int cell) {
		if (state != PASSIVE) {
			super.beckon(cell);
		}
	}

	// ==================== 回合逻辑 ====================

	@Override
	protected boolean act() {
		if (chessUnit != null) {
			if (!dueling) {
				spend(TICK);
				return true;
			}
			return super.act();
		}

		repairLoadedOverlap();

		// 天生带电：首次行动时判定一次（2%）
		if (!nativeChargeRolled) {
			nativeChargeRolled = true;
			if (Random.Float() < NATIVE_CHARGED_CHANCE) {
				setCharged(true);
			}
		}

		// 带电常驻表现：角发光 + 电流环绕（火花粒子）
		if (charged && sprite != null && sprite.visible) {
			sprite.emitter().burst(SparkParticle.FACTORY, 2);
		}

		// 沉默（2026-12-01）：冲刺/电场属于主动技能；预警中的标记立即作废，冷却停表
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced) {
			if (dashing) {
				dashing = false;
				dashMarkCell = -1;
				dashDir = 0;
			}
			fieldMarkCells.clear();
		}

		// 冷却递减（被麻痹时不推进；沉默时停表）
		if (paralysed <= 0 && !silenced) {
			if (zapCooldown > 0) zapCooldown--;
			if (dashCooldown > 0) dashCooldown--;
			if (fieldCooldown > 0) fieldCooldown--;
		}

		// 待结算技能优先级最高（被麻痹则暂停推进，不重置标记）
		if (paralysed <= 0) {
			if (dashing) {
				return resolveDash();
			}
			if (!fieldMarkCells.isEmpty()) {
				return resolveField();
			}
		}

		//主动技能触发（仅敌对且存在存活敌人时）
		//补 alignment 判定（2026-10-16）：注释本意就是"仅敌对"，且腐化/盟友化后本怪身上还留着
		//旧的敌方目标(玩家)、而技能块跑在 super.act() 重新索敌**之前** → 腐化当回合仍可能朝玩家放技能。
		if (alignment == Alignment.ENEMY && state == HUNTING && paralysed <= 0 && !silenced
				&& enemy != null && enemy.isAlive()) {
			if (fieldCooldown <= 0 && tryStartField()) {
				return true;
			}
			if (dashCooldown <= 0 && tryStartDash()) {
				return true;
			}
		}

		return super.act();
	}

	// ==================== 攻击 ====================

	@Override
	public void interruptChargingSkill() {
		dashing = false;
		dashMarkCell = -1;
		dashDir = 0;
		fieldMarkCells.clear();
	}

	@Override
	protected boolean canAttack(Char enemy) {
		if (chessUnit != null) {
			return Dungeon.level.distance(pos, enemy.pos) <= CHESS_RANGE + chessExtraReach()
					&& new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
		}
		if (super.canAttack(enemy)) {
			return true;
		}
		// 带电解锁远程：>= 2 格且有直线视野
		return charged
				&& zapCooldown <= 0
				&& Dungeon.level.distance(pos, enemy.pos) >= 2
				&& new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
	}

	//==================== 远程收尾闸（2026-10-16 修复"电羊远程攻击必定卡死"）====================
	//远程分支是原版萨满模板：`sprite.zap(); return false;` —— return false = 本拍**不推进时间**，
	//收尾靠 zap 动画完成事件回调 onZapComplete()（精灵侧本次已补上）。
	//而本引擎的 actor 线程由 GameScene 每 1/60s notify 一次，未收尾前每帧都会重新选中本怪：
	//旧代码既没有 onZapComplete 回调、精灵又**没有 zap 帧**（play(null)，完成事件永不出现），
	//于是每帧重入 doAttack 重复结算闪电链，且 actor 线程永久停在本怪上 = 硬卡死。
	//闸门：同一发未结算前不再补发。兜底：动画完成事件有概率丢（BUG 062/066 同源），
	//被连问 ZAP_REENTRY_LIMIT 拍仍没等到回调就放弃这一发并 spend(TICK) 推进一拍 ——
	//绝不让本怪永久停在最小时刻（那会把英雄的回合一起饿死）。
	private boolean zapping = false;
	private int zapWaits = 0;
	/** ≈2 秒（每帧一次询问）。弹道按格推进，百帧已是极宽余量。 */
	private static final int ZAP_REENTRY_LIMIT = 120;

	@Override
	protected boolean doAttack(Char enemy) {
		if (chessUnit != null) {
			if (sprite != null && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {
				if (zapping) {
					if (++zapWaits >= ZAP_REENTRY_LIMIT) {
						zapping = false;
						zapWaits = 0;
						spend(TICK);
						return true;
					}
					return false;
				}
				zapping = true;
				zapWaits = 0;
				sprite.zap(enemy.pos);
				return false;
			} else {
				resolveZap();
				return true;
			}
		}

		if (charged
				&& zapCooldown <= 0
				&& Dungeon.level.distance(pos, enemy.pos) >= 2
				&& new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos) {

			if (sprite != null && (sprite.visible || (enemy.sprite != null && enemy.sprite.visible))) {

				if (zapping) {
					//等 zap 动画收尾：本拍不推进时间（推进与结算都在 onZapComplete）
					if (++zapWaits >= ZAP_REENTRY_LIMIT) {
						zapping = false;
						zapWaits = 0;
						spend(TICK);
						return true;
					}
					return false;
				}

				zapping = true;
				zapWaits = 0;
				sprite.zap(enemy.pos);
				return false;

			} else {
				//精灵不可见：跳过演出直接结算，绝不因表现层而丢攻击
				resolveZap();
				return true;
			}
		}

		return super.doAttack(enemy);
	}

	/** 远程闪电链结算：推进时间 + 冷却 + 伤害（由 onZapComplete / 不可见分支调用）。 */
	private void resolveZap() {
		if (chessUnit != null) {
			spendRangedAttack(TIME_TO_ZAP);
			Invisibility.dispel(this);
			Char target = enemy;
			if (target != null && target.isAlive() && isChessOpponent(target)) {
				applyChessLightning(target);
			}
			return;
		}
		spend(TIME_TO_ZAP);
		Invisibility.dispel(this);
		zapCooldown = ZAP_CD;
		Char target = enemy;
		if (target != null && target.isAlive()) {
			applyChainLightning(target);
		}
	}

	/**
	 * 棋局闪电攻击（不受法术增幅）：
	 * - 普攻：单体 6~8 / 7~10 / 8~12 电流伤害；
	 * - 每 3 次攻击后下一次为红色闪电链：额外造成 20% 真实伤害，
	 *   并连锁目标 1 范围至多 1/2/5 个敌方单位（初始 75% 伤害，每次弹射衰减 25%/20%/15%）。
	 */
	private void applyChessLightning(Char mainTarget) {
		if (!hit(this, mainTarget, true)) {
			if (mainTarget.sprite != null) {
				mainTarget.sprite.showStatus(CharSprite.NEUTRAL, mainTarget.defenseVerb());
			}
			return;
		}
		chessAttackCount++;
		boolean red = (chessAttackCount % (CHESS_RED_EVERY + 1) == 0);
		int baseDmg = Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax);

		ArrayList<Lightning.Arc> arcs = new ArrayList<>();
		if (sprite != null && mainTarget.sprite != null) {
			arcs.add(new Lightning.Arc(sprite.center(), mainTarget.sprite.center()));
		}

		dealChessElectricHit(mainTarget, baseDmg, false);
		if (red && mainTarget.isAlive()) {
			int trueBonus = Math.max(1, Math.round(baseDmg * 0.20f));
			dealChessElectricHit(mainTarget, trueBonus, true);
		}

		if (red) {
			int maxTargets = chessRedMaxChain(chessUnit.star);
			float decay = chessRedDecayPct(chessUnit.star) / 100f;
			HashSet<Char> visited = new HashSet<>();
			visited.add(this);
			visited.add(mainTarget);

			ArrayList<Char> queue = new ArrayList<>();
			queue.add(mainTarget);
			int chainedCount = 0;

			while (!queue.isEmpty() && chainedCount < maxTargets) {
				Char origin = queue.remove(0);
				// 查找 origin 1 格范围内（含斜角）所有未连锁敌方棋子
				ArrayList<Mob> near = new ArrayList<>();
				for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
					if (m == null || !m.isAlive() || visited.contains(m)) continue;
					if (!isChessOpponent(m) || m.chessInvulnerable()) continue;
					if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isBenchCell(m.pos)) continue;
					if (Dungeon.level.distance(origin.pos, m.pos) <= 1) {
						near.add(m);
					}
				}
				near.sort((a, b) -> Integer.compare(a.pos, b.pos));
				for (Mob next : near) {
					if (chainedCount >= maxTargets) break;
					visited.add(next);
					queue.add(next);
					float mult = 0.75f * (float) Math.pow(1f - decay, chainedCount);
					int chainDmg = Math.max(1, Math.round(baseDmg * mult));
					if (origin.sprite != null && next.sprite != null) {
						arcs.add(new Lightning.Arc(origin.sprite.center(), next.sprite.center()));
					}
					dealChessElectricHit(next, chainDmg, false);
					chainedCount++;
				}
			}
		}

		if (!arcs.isEmpty() && sprite != null && sprite.parent != null) {
			if (red) {
				for (Lightning.Arc arc : arcs) {
					arc.tint(0xFF3333);
				}
			}
			sprite.parent.addToFront(new Lightning(arcs, null));
			Sample.INSTANCE.play(Assets.Sounds.LIGHTNING, 0.75f);
		}
	}

	private void dealChessElectricHit(Char victim, int amount, boolean trueDmg) {
		if (victim == null || !victim.isAlive() || amount <= 0 || !isChessOpponent(victim)) return;
		com.shatteredpixel.shatteredpixeldungeon.ChessKit kit =
				com.shatteredpixel.shatteredpixeldungeon.ChessKit.of(this);
		int hpBefore = victim.HP;
		if (victim instanceof Mob) {
			com.shatteredpixel.shatteredpixeldungeon.ChessKit.recordCombatDamage(this, (Mob) victim);
		}
		Char prev = victim.lastHitAttacker;
		victim.lastHitAttacker = this;
		if (trueDmg) victim.trueDamageFloat = true;
		try {
			victim.damage(amount, trueDmg ? new ChessRedLightningTrueDamage() : new ChessLightningDamage());
		} finally {
			if (trueDmg) victim.trueDamageFloat = false;
			victim.lastHitAttacker = prev == this ? null : prev;
		}
		if (victim.sprite != null && victim.sprite.visible) {
			victim.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
			victim.sprite.flash();
		}
		if (kit != null) {
			int lost = Math.max(0, hpBefore - Math.max(0, victim.HP));
			kit.lifeSteal(this, lost);
		}
	}

	/** zap 动画完成回调（由 HornedSheepSprite.onComplete 调用）：结算并收尾本回合。 */
	public void onZapComplete() {
		zapping = false;
		zapWaits = 0;
		resolveZap();
		next();
	}

	/**
	 * 闪电链：主目标全额 + 最多 3 跳，每跳固定为主伤害的 50%，不连锁角羊本体。
	 * 每跳以其为中心取周围 1 格（正交，与闪电法杖一致）。
	 */
	private void applyChainLightning(Char mainTarget) {

		int mainDmg = Random.NormalIntRange(chainMin(), chainMax());

		ArrayList<Lightning.Arc> arcs = new ArrayList<>();
		if (sprite != null && mainTarget.sprite != null) {
			arcs.add(new Lightning.Arc(sprite.center(), mainTarget.sprite.center()));
		}

		ArrayList<Char> chained = new ArrayList<>();
		HashSet<Char> seen = new HashSet<>();
		seen.add(this);
		seen.add(mainTarget);

		ArrayList<Char> frontier = new ArrayList<>();
		frontier.add(mainTarget);

		for (int jump = 0; jump < 3 && !frontier.isEmpty(); jump++) {
			ArrayList<Char> next = new ArrayList<>();
			for (Char src : frontier) {
				//只扫正交 4 邻格（等价原 PathFinder.buildDistanceMap(...,1) 的「距离≤1」语义），
				//原实现每跳都重建全图距离图并遍历全长度数组，属明显性能浪费；
				//用 x/y 校验左右贴边，避免环绕命中邻行错格
				int w = Dungeon.level.width();
				int sx = src.pos % w, sy = src.pos / w;
				for (int k = 0; k < 4; k++) {
					int nx = sx + (k == 0 ? -1 : k == 1 ? 1 : 0);
					int ny = sy + (k == 2 ? -1 : k == 3 ? 1 : 0);
					if (nx < 0 || ny < 0 || nx >= w || ny >= Dungeon.level.height()) continue;
					int cell = ny * w + nx;
					if (Dungeon.level.solid[cell]) continue;

					Char n = Actor.findChar(cell);
					if (n == null || !n.isAlive() || seen.contains(n)) {
						continue;
					}
					seen.add(n);
					next.add(n);
					if (src.sprite != null && n.sprite != null) {
						arcs.add(new Lightning.Arc(src.sprite.center(), n.sprite.center()));
					}
				}
			}
			chained.addAll(next);
			frontier = next;
		}

		// 主目标：全额
		mainTarget.damage(mainDmg, new LightningBolt());
		if (mainTarget.sprite != null) {
			mainTarget.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
			mainTarget.sprite.flash();
		}
		if (mainTarget == Dungeon.hero) {
			PixelScene.shake(2, 0.3f);
		}

		// 连锁：每跳固定 50%（不逐跳递减）
		int chainDmg = Math.max(1, Math.round(mainDmg * 0.5f));
		for (Char c : chained) {
			c.damage(chainDmg, new LightningBolt());
			if (c.sprite != null) {
				c.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
				c.sprite.flash();
			}
		}

		// 电流特效
		if (!arcs.isEmpty() && sprite != null && sprite.parent != null) {
			sprite.parent.addToFront(new Lightning(arcs, null));
		}
		Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);
	}

	// 带电：近战命中额外 5~9 电流
	@Override
	public int attackProc(Char enemy, int damage) {
		damage = super.attackProc(enemy, damage);
		if (charged && enemy != null && enemy.isAlive()) {
			int elec = Random.NormalIntRange(MELEE_ELEC_MIN, MELEE_ELEC_MAX);
			enemy.damage(elec, new LightningBolt());
			if (enemy.sprite != null) {
				enemy.sprite.centerEmitter().burst(SparkParticle.FACTORY, 3);
			}
		}
		return damage;
	}

	// ==================== 技能1：冲刺 ====================

	/** 朝目标的正交主轴方向；返回 0 表示无法判定 */
	private int mainAxisDir(int targetPos) {
		Point a = Dungeon.level.cellToPoint(pos);
		Point b = Dungeon.level.cellToPoint(targetPos);
		int w = Dungeon.level.width();
		int dx = b.x - a.x;
		int dy = b.y - a.y;
		if (Math.abs(dx) >= Math.abs(dy)) {
			if (dx > 0) return +1;
			if (dx < 0) return -1;
		} else {
			if (dy > 0) return +w;
			if (dy < 0) return -w;
		}
		return 0;
	}

	/** 标记冲刺：标记格必须为空格且路径可通行，否则不释放（也不进冷却） */
	private boolean tryStartDash() {

		if (enemy == null || !enemy.isAlive()) {
			return false;
		}

		int dir = mainAxisDir(enemy.pos);
		if (dir == 0) {
			return false;
		}

		int target = pos;
		for (int i = 0; i < DASH_LEN; i++) {
			int nxt = target + dir;
			if (!Dungeon.level.insideMap(nxt)
					|| Dungeon.level.solid[nxt]
					|| !Dungeon.level.passable[nxt]
					|| Actor.findChar(nxt) != null) {
				return false;
			}
			target = nxt;
		}

		dashDir = dir;
		dashMarkCell = target;
		dashing = true;
		dashCooldown = DASH_CD;

		if (sprite != null) {
			sprite.showStatus(CharSprite.WARNING, Messages.get(this, "!!!"));
		}
		// 预告：标记格与路径撒火花
		int c = pos;
		while (c != target) {
			c += dir;
			CellEmitter.get(c).burst(SparkParticle.FACTORY, 3);
		}

		spend(attackDelay());
		return true;
	}

	/** 旧档冲刺停在被击退失败的单位身上时，仅将重叠角羊移至相邻安全空格。 */
	private void repairLoadedOverlap() {
		if (!checkLoadedOverlap || Dungeon.level == null) return;
		boolean overlaps = false;
		for (Char other : Actor.chars()) {
			if (other != this && other.pos == pos && other.isAlive()
					&& !Char.hasProp(other, Property.NO_COLLISION)) {
				overlaps = true;
				break;
			}
		}
		if (!overlaps) {
			checkLoadedOverlap = false;
			return;
		}

		Level level = Dungeon.level;
		for (int offset : PathFinder.NEIGHBOURS8) {
			int cell = pos + offset;
			if (!level.insideMap(cell) || !level.passable[cell] || level.solid[cell]
					|| level.avoid[cell] || level.pit[cell] || level.traps.get(cell) != null
					|| Actor.findChar(cell) != null) continue;
			pos = cell;
			if (sprite != null) sprite.place(cell);
			// 旧冲刺预告基于原坐标；其他技能、冷却和生命均保持不变。
			dashing = false;
			dashMarkCell = -1;
			dashDir = 0;
			checkLoadedOverlap = false;
			return;
		}
		// 周围全被占时不腾挪其他单位，等正常回合出现安全空格再处理。
	}

	/** 结算冲刺：沿路径推进到首个敌人（停下并结算）或标记格 */
	private boolean resolveDash() {

		dashing = false;
		int markCell = dashMarkCell;
		int dir = dashDir;
		dashMarkCell = -1;
		dashDir = 0;

		if (markCell < 0 || dir == 0) {
			spend(TICK);
			return true;
		}

		Level level = Dungeon.level;
		int from = pos;
		int to = pos;
		Char hit = null;

		for (int step = 0; step < DASH_LEN && to != markCell; step++) {
			int nxt = to + dir;
			if (!level.insideMap(nxt) || level.solid[nxt] || !level.passable[nxt]) break;
			Char ch = Actor.findChar(nxt);
			if (ch != null && ch != this && ch.isAlive()) {
				hit = ch;
				break;
			}
			to = nxt;
		}

		if (hit != null) {
			int hitCell = hit.pos;
			int knock = hitCell + dir;
			if (level.insideMap(knock) && !level.solid[knock]
					&& (level.passable[knock] || (level.avoid[knock] && hit.flying))
					&& Actor.findChar(knock) == null) {
				if (hit.sprite != null) hit.sprite.jump(hitCell, knock, 0, 0.1f, null);
				hit.pos = knock;
				level.occupyCell(hit);
				// 例如门口传送机关可能令单位重新占回原格，检查实际占位。
				if (Actor.findChar(hitCell) == null) to = hitCell;
			}
		}

		// 击退失败时留在最后一个空格，不能与受击者共享位置。
		if (from != to) {
			if (level.map[from] == Terrain.OPEN_DOOR) Door.leave(from);
			if (sprite != null) sprite.jump(from, to, 0, 0.15f, null);
			pos = to;
			level.occupyCell(this);
		}
		Dungeon.observe();

		if (hit != null && hit.isAlive()) {
			hit.damageFromPhysicalAttack(Random.NormalIntRange(DASH_DMG_MIN, DASH_DMG_MAX), this);
			if (hit.sprite != null) hit.sprite.burst(0xDDDDFF, 4);
			Sample.INSTANCE.play(Assets.Sounds.HIT_STAB);
		}

		spend(attackDelay());
		return true;
	}

	// ==================== 技能2：闪电团 ====================

	/** 标记目标周围 1 格（不含其所在格）*/
	private boolean tryStartField() {

		if (enemy == null || !enemy.isAlive()) {
			return false;
		}

		ArrayList<Integer> cells = ringCells(enemy.pos);
		if (cells.isEmpty()) {
			return false;
		}

		fieldMarkCells = cells;
		fieldCooldown = FIELD_CD;

		if (sprite != null) {
			sprite.showStatus(CharSprite.WARNING, Messages.get(this, "!!!"));
		}
		for (int c : cells) {
			CellEmitter.get(c).burst(SparkParticle.FACTORY, 3);
		}
		if (Dungeon.level.heroFOV[pos]) {
			GLog.n(Messages.get(this, "warn_field"));
		}

		spend(attackDelay());
		return true;
	}

	/** 下回合对标记格释放电能场 */
	private boolean resolveField() {

		ArrayList<Integer> cells = fieldMarkCells;
		fieldMarkCells = new ArrayList<>();

		for (int c : cells) {
			if (Dungeon.level.insideMap(c) && !Dungeon.level.solid[c]) {
				GameScene.add(Blob.seed(c, ElectricField.TURNS, ElectricField.class));
			}
		}
		Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);

		spend(attackDelay());
		return true;
	}

	/** 目标周围 1 格（不含目标所在格）的可落场格 */
	private ArrayList<Integer> ringCells(int center) {
		ArrayList<Integer> cells = new ArrayList<>();
		Point p = Dungeon.level.cellToPoint(center);
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				if (dx == 0 && dy == 0) {
					continue;
				}
				int x = p.x + dx;
				int y = p.y + dy;
				if (x < 0 || x >= Dungeon.level.width() || y < 0 || y >= Dungeon.level.height()) {
					continue;
				}
				int c = Dungeon.level.pointToCell(new Point(x, y));
				if (!Dungeon.level.insideMap(c) || Dungeon.level.solid[c]) {
					continue;
				}
				cells.add(c);
			}
		}
		return cells;
	}

	// ==================== 掉落 ====================

	/**
	 * 掉落：必掉神秘的肉；20% 电击符石；15% 充能卷轴；带电必掉电羊回旋角 x1（0 级）。
	 * 不调用 super（本怪不掉金币）；三次判定相互独立。
	 */
	@Override
	public void rollToDropLoot() {

		Dungeon.level.drop(new MysteryMeat(), pos).sprite.drop();

		if (Random.Float() < 0.20f) {
			Dungeon.level.drop(new StoneOfShock(), pos).sprite.drop();
		}
		if (Random.Float() < 0.15f) {
			Dungeon.level.drop(new ScrollOfRecharging(), pos).sprite.drop();
		}
		if (charged) {
			Item horn = new ElectricHorn();
			Dungeon.level.drop(horn, pos).sprite.drop();
		}
	}

	// ==================== 序列化 ====================

	private static final String TIER = "tier";
	private static final String CHARGED = "charged";
	private static final String NATIVE_ROLLED = "native_charge_rolled";
	private static final String ZAP_CD_K = "zap_cd";
	private static final String DASH_CD_K = "dash_cd";
	private static final String FIELD_CD_K = "field_cd";
	private static final String DASHING = "dashing";
	private static final String DASH_MARK = "dash_mark";
	private static final String DASH_DIR = "dash_dir";
	private static final String FIELD_CELLS = "field_cells";
	private static final String CHESS_ATK_COUNT = "chess_atk_count";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TIER, tier);
		bundle.put(CHARGED, charged);
		bundle.put(NATIVE_ROLLED, nativeChargeRolled);
		bundle.put(ZAP_CD_K, zapCooldown);
		bundle.put(DASH_CD_K, dashCooldown);
		bundle.put(FIELD_CD_K, fieldCooldown);
		bundle.put(DASHING, dashing);
		bundle.put(DASH_MARK, dashMarkCell);
		bundle.put(DASH_DIR, dashDir);
		int[] cells = new int[fieldMarkCells.size()];
		for (int i = 0; i < cells.length; i++) {
			cells[i] = fieldMarkCells.get(i);
		}
		bundle.put(FIELD_CELLS, cells);
		if (chessUnit != null) bundle.put(CHESS_ATK_COUNT, chessAttackCount);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		tier = bundle.getInt(TIER);
		charged = bundle.getBoolean(CHARGED);
		nativeChargeRolled = bundle.getBoolean(NATIVE_ROLLED);
		checkLoadedOverlap = true;
		zapCooldown = bundle.getInt(ZAP_CD_K);
		dashCooldown = bundle.getInt(DASH_CD_K);
		fieldCooldown = bundle.getInt(FIELD_CD_K);
		dashing = bundle.getBoolean(DASHING);
		dashMarkCell = bundle.getInt(DASH_MARK);
		dashDir = bundle.getInt(DASH_DIR);
		fieldMarkCells = new ArrayList<>();
		if (bundle.contains(FIELD_CELLS)) {
			for (int c : bundle.getIntArray(FIELD_CELLS)) {
				fieldMarkCells.add(c);
			}
		}
		if (bundle.contains(CHESS_ATK_COUNT)) {
			chessAttackCount = Math.max(0, bundle.getInt(CHESS_ATK_COUNT));
		}
		// 档位相关属性不随档保存，读档后按档重算
		defenseSkill = EVA[tier];
		// 敌对状态但阵营仍为中立时修正
		if (state != PASSIVE && alignment == Alignment.NEUTRAL) {
			alignment = Alignment.ENEMY;
		}
	}
}
