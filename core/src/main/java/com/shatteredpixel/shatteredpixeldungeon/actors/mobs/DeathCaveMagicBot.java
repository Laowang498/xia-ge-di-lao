/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 蕴魔机器人（DeathCaveMagicBot）：死亡洞窟的终极魔法战甲。
 *
 * 属性（用户 2026-11-14 口径）：生命40 / 攻击3~8 / 命中60 / 闪避12 / 魔法伤害减免30% / 过载抗性1 / 经验8。
 * 行为：
 *  - 远程魔法攻击（6 格，需直线视线）；自身两侧悬浮微型魔法球；
 *  - 每回合开始补充 1 颗魔法球（上限 2；传说天赋 + 困难词条挑战时 3）；
 *  - 攻击时所有魔法球飞向敌人，每颗独立命中并造成 3~8 魔法伤害；
 *  - 每 3 次攻击后，回合结束不再产球、散发紫色粒子并暗标记目标位置；
 *    下回合释放穿透紫色激光：路径上所有敌人受到 6~16 + 10% 最大生命的魔法伤害，
 *    并随机获得易伤或虚弱 4 回合；随后恢复产球。
 *  - 困难词条挑战（词条挑战 + 更难的词条挑战）：敌人进入 1 格且冷却完毕时自动爆发蓝色光幕；
 *    自身死亡时若冷却完毕同样爆发（初始冷却 3 回合，触发后 40 回合，按自身回合计）。
 *    光幕为 3×3：命中敌人先受 2~6 魔法伤害，再沿远离方向击退 2 格；
 *    被墙/不可通行地形截停时麻痹 1 回合并追加当前生命 15% 真实伤害。
 *    死亡爆发额外给范围内同阵营友军 2~8 点固定魔抗，持续 10 回合。
 * 掉落：首杀 30% 随机卷轴 + 30% 随机法术结晶（独立判定），后续各 3%；
 *       常驻 3% 随机法杖（整局每种法杖至多经此途径掉 1 把）。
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
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicResistBoost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.EchoWave;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.PurpleParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixRoller;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Alchemize;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.BeaconOfReturning;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.CurseInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.MagicalInfusion;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.PhaseShift;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.ReclaimTrap;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.Recycle;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.SummonElemental;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.TelekineticGrab;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.UnstableSpell;
import com.shatteredpixel.shatteredpixeldungeon.items.spells.WildEnergy;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DeathNoteWand;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveMagicBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

public class DeathCaveMagicBot extends DeathCaveRobot implements MobDeathEffect,
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

	@Override
	public void advanceChessOpening(int turns) {
		chessAmplifyCooldown = Math.max(0, chessAmplifyCooldown - turns);
	}

	/** 远程射程 */
	public static final int RANGE = 6;
	/** 单颗魔法球伤害 */
	private static final int ORB_DMG_MIN = 3;
	private static final int ORB_DMG_MAX = 8;
	/** 激光伤害 */
	private static final int LASER_DMG_MIN = 6;
	private static final int LASER_DMG_MAX = 16;
	private static final float LASER_HP_PCT = 0.10f;
	/** 触发激光所需的攻击次数 */
	private static final int ATTACKS_FOR_LASER = 3;

	/** 蓝色光幕：范围（1 = 3×3）、伤害、击退格数、当前生命真实伤害比例 */
	private static final int BURST_RANGE = 1;
	private static final int BURST_DMG_MIN = 2;
	private static final int BURST_DMG_MAX = 6;
	private static final int BURST_KNOCKBACK = 2;
	private static final float BURST_HP_PCT = 0.15f;
	/** 蓝色光幕冷却：初始 3 回合，触发后 40 回合（按自身回合计） */
	private static final int BURST_INITIAL_CD = 3;
	private static final int BURST_COOLDOWN = 40;
	/** 棋局主动技能「蕴魔增幅」冷却 */
	public static final int CHESS_AMPLIFY_CD = 8;
	/** 死亡爆发给友军的魔抗区间与持续时间 */
	private static final int ALLY_RESIST_MIN = 2;
	private static final int ALLY_RESIST_MAX = 8;
	private static final float ALLY_RESIST_DURATION = 10f;

	/** 随机法术结晶池：与营地「随机法术结晶」同口径 */
	private static final Class<?>[] SPELL_POOL = new Class<?>[]{
			UnstableSpell.class,
			WildEnergy.class,
			TelekineticGrab.class,
			PhaseShift.class,
			Alchemize.class,
			CurseInfusion.class,
			MagicalInfusion.class,
			Recycle.class,
			ReclaimTrap.class,
			SummonElemental.class,
			BeaconOfReturning.class
	};

	/** 魔法伤害源（注册到 AntiMagic.RESISTS，走魔法减免/飘字） */
	public static class MagicBolt {}

	static {
		AntiMagic.RESISTS.add(MagicBolt.class);
	}

	/** 当前魔法球数量 */
	private int orbCount = 2;
	/** 自上次激光以来的攻击次数 */
	private int attacks = 0;
	/** 激光已标记、等待下回合释放 */
	private boolean laserPending = false;
	/** 激光标记位置（暗标记，不显示） */
	private int laserMarkCell = -1;

	/** 蓝色光幕剩余冷却（初始 3；触发后 40；随档保存） */
	private int burstCooldown = BURST_INITIAL_CD;
	/** 棋局「蕴魔增幅」剩余冷却 */
	private int chessAmplifyCooldown = 0;

	@Override
	public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
		super.makeChessUnit( unit );
		//2026-12-10 冷却语义统一：无初始冷却的主动技能开局也进入正常冷却（首释发生在冷却回合数之后）
		if ( unit != null ) chessAmplifyCooldown = CHESS_AMPLIFY_CD;
	}
	/** 死亡爆发是否已结算（防止 die() 被重复调用） */
	private boolean deathBurstDone = false;

	public int chessAmplifyCooldownRemaining() {
		return Math.max(0, chessAmplifyCooldown);
	}

	{
		spriteClass = DeathCaveMagicBotSprite.class;

		HP = HT = 40;
		defenseSkill = 12;

		EXP = 8;

		// 视野覆盖射程（远程索敌需要）
		viewDistance = RANGE + 1;
	}

	@Override
	public int overloadResistance() {
		return 1;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(ORB_DMG_MIN, ORB_DMG_MAX);
	}

	@Override
	public int attackSkill(Char target) {
		return 60;
	}

	@Override
	public int drRoll() {
		return super.drRoll();
	}

	@Override
	public void damage(int dmg, Object src) {
		// 魔法伤害减免 30%
		boolean magic = src != null && AntiMagic.RESISTS.contains(src.getClass());
		if (magic && dmg > 0) {
			dmg = Math.max(1, Math.round(dmg * 0.7f));
		}
		super.damage(dmg, src);
	}

	@Override
	public void interruptChargingSkill() {
		laserPending = false;
		laserMarkCell = -1;
		attacks = 0;
	}

	// ==================== 远程攻击 ====================

	@Override
	protected boolean canAttack(Char enemy) {
		if (super.canAttack(enemy)) return true;
		//沉默（2026-12-01）：魔法球齐射属于施法型远程攻击，被沉默时改为靠近/近战
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) return false;
		return Dungeon.level.distance(pos, enemy.pos) <= RANGE
					&& new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
	}

	@Override
	protected boolean doAttack(Char enemy) {
		//沉默（2026-12-01）：禁止魔法球齐射，改为近战
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
			return super.doAttack(enemy);
		}

		if (!laserPending
				&& orbCount > 0
				&& !Dungeon.level.adjacent(pos, enemy.pos)
				&& Dungeon.level.distance(pos, enemy.pos) <= RANGE
				&& new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos) {
			fireOrbs(enemy);
			return true;
		}

		return super.doAttack(enemy);
	}

	/** 所有魔法球飞向敌人：每颗独立命中、独立魔法伤害 */
	private void fireOrbs(Char target) {

		int shots = orbCount;

		if (sprite != null && sprite.parent != null && target.sprite != null) {
			for (int i = 0; i < shots; i++) {
				MagicMissile missile = (MagicMissile) sprite.parent.recycle(MagicMissile.class);
				PointF from = sprite.center();
				from.x += (i % 2 == 0 ? -6 : 6);
				from.y -= 6;
				missile.reset(MagicMissile.PURPLE_CONE, from, target.sprite.destinationCenter(), null);
			}
		}
		Sample.INSTANCE.play(Assets.Sounds.ZAP);

		for (int i = 0; i < shots; i++) {
			if (hit(this, target, true)) {
				int dmg = Random.NormalIntRange(ORB_DMG_MIN, ORB_DMG_MAX);
				dealChessSkillDamage(target, chessSkillDamage(dmg), new MagicBolt());
				if (target.sprite != null) target.sprite.flash();
			} else if (target.sprite != null) {
				target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
			}
		}

		orbCount = 0;
		attacks++;
		syncOrbs();
		spend(attackDelay());
	}

	// ==================== 回合逻辑 ====================

	@Override
	protected boolean act() {

		//沉默（2026-12-01）：紫色激光/蓝色光幕属于主动技能；蓄力中的激光立即作废，冷却停表
		boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
		if (silenced && laserPending) {
			laserPending = false;
			laserMarkCell = -1;
			attacks = 0;
		}

		// 困难词条挑战·蓝色光幕：敌对单位进入 1 格且冷却完毕 → 自动爆发
		// 冷却判定放在递减之前，保证「初始冷却 3 回合」= 前 3 个自身回合不可释放
		if (!silenced && harderAffix() && burstCooldown <= 0 && hasAdjacentFoe()) {
			burstCooldown = BURST_COOLDOWN;
			if (sprite != null) {
				sprite.showStatus(CharSprite.WARNING, "光幕");
			}
			burst(false);
			spend(attackDelay());
			return true;
		}
		if (burstCooldown > 0 && !silenced) {
			burstCooldown--;
		}
		if (chessUnit != null && dueling && chessAmplifyCooldown > 0 && !silenced) {
			chessAmplifyCooldown--;
		}

		// 待释放的激光优先
		if (laserPending) {
			return fireLaser();
		}

		// 棋局主动技能「蕴魔增幅」：魔法球未满且冷却就绪时立刻恢复全部魔法球（耗费本回合）
		if (chessUnit != null && dueling && !silenced && chessAmplifyCooldown <= 0
				&& orbCount < orbCap() && enemy != null && enemy.isAlive()) {
			orbCount = orbCap();
			syncOrbs();
			chessAmplifyCooldown = chessCastCooldown(CHESS_AMPLIFY_CD);
			if (sprite != null) {
				sprite.centerEmitter().burst(PurpleParticle.BURST, 10);
				sprite.showStatus(CharSprite.POSITIVE, "蕴魔增幅!");
			}
			spend(TICK);
			return true;
		}

		// 每三次攻击后：停止产球、紫色粒子、暗标记目标位置
		if (!silenced && attacks >= ATTACKS_FOR_LASER) {
			if (enemy != null && enemy.isAlive()) {
				laserMarkCell = enemy.pos;
				laserPending = true;
				if (sprite != null) {
					sprite.centerEmitter().burst(PurpleParticle.BURST, 12);
					sprite.showStatus(CharSprite.WARNING, "充能");
				}
				spend(attackDelay());
				return true;
			}
			attacks = 0;
		}

		// 2026-12-07：敌人贴近 2 格时优先拉开距离（与集束火箭机器人同口径）。
		// 若放任其近战，存储的魔法球会一直挂着不消耗，远程魔法输出也打不出来。
		if ((chessUnit != null || duelTeam >= 0)
				&& enemy != null && enemy.isAlive() && Dungeon.level.distance(pos, enemy.pos) <= 2) {
			int oldPos = pos;
			if (flee()) {
				spend(1f / speed());
				return moveSprite(oldPos, pos);
			}
		}

		// 每回合开始补充 1 颗（不超过上限）
		if (orbCount < orbCap()) {
			orbCount++;
		}
		syncOrbs();

		return super.act();
	}

	// ==================== 蓝色光幕（困难词条挑战） ====================

	@Override
	public void onDeath( Object cause ) {
		// 死亡爆发：仅困难词条模式且冷却完毕；每只只结算一次
		if (!deathBurstDone) {
			deathBurstDone = true;
			if (harderAffix() && burstCooldown <= 0) {
				burst(true);
			}
		}

	}

	/** 1 格内是否存在敌对单位（存活且未隐形）。 */
	private boolean hasAdjacentFoe() {
		if (Dungeon.level == null) return false;
		for (Char c : Actor.chars()) {
			if (!isHostileTarget(c)) continue;
			if (Dungeon.level.distance(pos, c.pos) <= BURST_RANGE) return true;
		}
		return false;
	}

	/** 敌对目标：非同阵营、非中立、存活、未隐形。 */
	private boolean isHostileTarget(Char c) {
		if (c == null || c == this || !c.isAlive() || c.invisible > 0) return false;
		//2026-12-09：无敌单位不作为攻击目标
		if (c instanceof Mob && ((Mob) c).chessInvulnerable()) return false;
		//2026-12-10 刺客隐匿：1 格以外的隐匿单位不作为目标
		if (c instanceof Mob && ((Mob) c).chessStealthVeiled()
				&& Dungeon.level.distance(pos, c.pos) > 1) return false;
		return chessUnit != null ? isChessOpponent(c)
				: c.alignment != alignment && c.alignment != Alignment.NEUTRAL;
	}

	/**
	 * 蓝色光幕爆发：3×3 内敌人先受 2~6 魔法伤害，再沿远离自身方向击退 2 格；
	 * 被墙/不可通行地形截停时麻痹 1 回合并追加当前生命 15% 真实伤害。
	 * 死亡触发（onDeath=true）额外为范围内同阵营友军施加 2~8 点固定魔抗，持续 10 回合。
	 */
	private void burst( boolean onDeath ) {
		if (Dungeon.level == null) return;

		//蓝色光幕：三圈青蓝波纹扩散到 1 格 + 蓝色闪光（复用现有特效，无新素材）
		EchoWave.show( pos );
		if (sprite != null && sprite.parent != null) {
			new Flare( 6, 24 ).color( 0x4DA6FF, true ).show( sprite, 1.2f );
		}

		//先收集目标，避免伤害结算（可能死亡/复活）过程中修改 Actor 列表
		ArrayList<Char> targets = new ArrayList<>();
		for (Char c : Actor.chars()) {
			if (!isHostileTarget(c)) continue;
			if (Dungeon.level.distance(pos, c.pos) > BURST_RANGE) continue;
			targets.add( c );
		}

		for (Char c : targets) {
			if (!c.isAlive()) continue;

			//1) 魔法伤害
			int damage = Random.NormalIntRange( BURST_DMG_MIN, BURST_DMG_MAX );
			dealChessSkillDamage(c, chessSkillDamage(damage), new MagicBolt());
			if (!c.isAlive()) continue;

			//2) 击退 2 格；撞墙追加麻痹 + 当前生命 15% 真实伤害
			boolean hitWall = burstKnockBack( c );
			if (hitWall && c.isAlive()) {
				Buff.prolong( c, Paralysis.class, 1f );
				int trueDmg = Math.max( 1, Math.round( c.HP * BURST_HP_PCT ) );
				ElementalStoneFuncs.dealTrueDamage( c, trueDmg, this );
			}
		}

		//死亡触发：范围内同阵营友军获得临时固定魔抗
		if (onDeath) {
			for (Char c : Actor.chars()) {
				if (c == this || !c.isAlive()) continue;
				if (c.alignment != alignment) continue;
				if (Dungeon.level.distance(pos, c.pos) > BURST_RANGE) continue;

				//重新附着，确保每次都是 10 回合整
				Buff.detach( c, MagicResistBoost.class );
				MagicResistBoost boost = Buff.affect( c, MagicResistBoost.class, ALLY_RESIST_DURATION );
				if (boost != null) {
					boost.setValue( Random.NormalIntRange( ALLY_RESIST_MIN, ALLY_RESIST_MAX ) );
				}
			}
		}
	}

	/**
	 * 沿「自身 → 目标」方向击退最多 2 格。
	 * 返回 true = 被墙体/不可通行地形截停（撞墙）；被其它单位阻挡时停下但不算撞墙。
	 */
	private boolean burstKnockBack( Char target ) {
		if (Dungeon.level == null) return false;
		if (target.rooted || Char.hasProp( target, Char.Property.IMMOVABLE )) return false;
		if (target instanceof Mob && com.shatteredpixel.shatteredpixeldungeon.ChessKit.blocksChessControl((Mob) target)) return false;

		int w = Dungeon.level.width();
		int sx = pos % w, sy = pos / w;
		int tx = target.pos % w, ty = target.pos / w;
		int dx = Integer.compare( tx, sx );
		int dy = Integer.compare( ty, sy );
		if (dx == 0 && dy == 0) return false;

		int dest = target.pos;
		boolean hitWall = false;
		for (int i = 0; i < BURST_KNOCKBACK; i++) {
			int nx = (dest % w) + dx;
			int ny = (dest / w) + dy;
			if (nx < 0 || nx >= w || ny < 0 || ny >= Dungeon.level.height()) {
				hitWall = true;
				break;
			}
			int next = ny * w + nx;
			if (Dungeon.level.solid[next] || !Dungeon.level.passable[next]) {
				hitWall = true;
				break;
			}
			if (Char.hasProp( target, Char.Property.LARGE ) && !Dungeon.level.openSpace[next]) {
				hitWall = true;
				break;
			}
			if (Actor.findBlockingChar( next ) != null) {
				//被单位挡住：不位移、不算撞墙
				break;
			}
			dest = next;
		}

		if (dest != target.pos) {
			int from = target.pos;
			target.pos = dest;
			if (target.sprite != null) {
				target.sprite.jump( from, dest, 0, 0.1f, null );
			}
			Dungeon.level.occupyCell( target );
			if (target == Dungeon.hero) {
				Dungeon.observe();
				GameScene.updateFog();
			} else if (Dungeon.level.heroFOV[from] != Dungeon.level.heroFOV[dest]) {
				Dungeon.observe();
			}
		}
		return hitWall;
	}

	/** 释放穿透紫色激光 */
	private boolean fireLaser() {

		laserPending = false;
		int cell = laserMarkCell;
		laserMarkCell = -1;

		if (cell < 0 || !Dungeon.level.insideMap(cell)) {
			attacks = 0;
			spend(TICK);
			return true;
		}

		// 紫色穿透光束：纯视觉，任何贴图/类缺失都不能阻断下面的伤害结算，
		// 否则 act() 抛错后 laserPending 会反复进入蓄力，表现为“一直充能不打”。
		try {
			Beam.LightRay ray = new Beam.LightRay(sprite.center(),
					DungeonTilemap.raisedTileCenterToWorld(cell));
			ray.hardlight(0xB44DE0);
			sprite.parent.add(ray);
		} catch (Throwable ignored) {
		}
		Sample.INSTANCE.play(Assets.Sounds.LIGHTNING);

		try {
			// 路径上所有敌人
			Ballistica b = new Ballistica(pos, cell, Ballistica.WONT_STOP);
			for (int c : b.path) {
				if (!Dungeon.level.insideMap(c)) continue;
				Char ch = Actor.findChar(c);
				if (ch == null || ch == this || !ch.isAlive()) continue;
				//只打敌对阵营（英雄/友军）；同阵营机器人与中立单位不受伤
				if (chessUnit != null ? !isChessOpponent(ch)
						: ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL) continue;

				int baseDamage = chessSkillDamage(Random.NormalIntRange(LASER_DMG_MIN, LASER_DMG_MAX));
				int dmg = baseDamage + Math.round(ch.HT * LASER_HP_PCT);
				dealChessSkillDamage(ch, dmg, new MagicBolt());

				if (ch.isAlive()) {
					if (Random.Int(2) == 0) {
						Buff.prolong(ch, Vulnerable.class, 4f);
					} else {
						Buff.prolong(ch, Weakness.class, 4f);
					}
				}

				if (!ch.isAlive() && ch == Dungeon.hero) {
					Dungeon.fail(this);
					com.shatteredpixel.shatteredpixeldungeon.utils.GLog.n("蕴魔机器人的紫色激光将你贯穿……");
				}
			}
		} finally {
			// 无论伤害/特效是否异常，激光状态都必须复位，避免永久卡在蓄力
			attacks = 0;
			orbCount = 0;
			syncOrbs();
			spend(attackDelay());
		}
		return true;
	}

	/** 向远离敌人的相邻空格移动（保持远程魔法球输出）。 */
	private boolean flee() {
		int bestCell = -1;
		int bestDist = Dungeon.level.distance(pos, enemy.pos);
		for (int n : PathFinder.NEIGHBOURS8) {
			int cell = pos + n;
			if (!Dungeon.level.insideMap(cell)) continue;
			if (Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]) continue;
			if (Actor.findChar(cell) != null) continue;
			int d = Dungeon.level.distance(cell, enemy.pos);
			if (d > bestDist) {
				bestDist = d;
				bestCell = cell;
			}
		}
		if (bestCell != -1) {
			move(bestCell);
			return true;
		}
		return false;
	}

	/** 魔法球上限：棋局固定 2；主线 2（传说天赋 + 困难词条挑战时 3） */
	private int orbCap() {
		if (chessUnit != null) return 2;
		return (harderAffix() && Dungeon.legendTalentChosen) ? 3 : 2;
	}

	private static boolean harderAffix() {
		return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && SPDSettings.harderAffixChallenge();
	}

	private void syncOrbs() {
		if (sprite instanceof DeathCaveMagicBotSprite) {
			((DeathCaveMagicBotSprite) sprite).setOrbCount(orbCount);
		}
	}

	@Override
	public boolean attack(Char enemy, float dmgMulti, float dmgBonus, float accMulti) {
		boolean result = super.attack(enemy, dmgMulti, dmgBonus, accMulti);
		syncOrbs();
		return result;
	}

	// ==================== 掉落 ====================

	@Override
	public void rollToDropLoot() {

		boolean firstKill = Statistics.deathCaveMagicBotKills == 0;

		//首杀 30% / 后续 3%：随机卷轴
		if (Random.Float() < (firstKill ? 0.30f : 0.03f)) {
			Dungeon.level.drop(Generator.random(Generator.Category.SCROLL), pos).sprite.drop();
		}

		//首杀 30% / 后续 3%：随机法术结晶（独立判定）
		if (Random.Float() < (firstKill ? 0.30f : 0.03f)) {
			Class<?> spellClass = Random.element(SPELL_POOL);
			Item spell = (Item) Reflection.newInstance(spellClass);
			Dungeon.level.drop(spell, pos).sprite.drop();
		}

		//常驻 3%：随机法杖（整局每种法杖至多经此途径掉 1 把，掉过退池）
		if (Random.Float() < 0.03f) {
			dropUniqueWand();
		}

		Statistics.deathCaveMagicBotKills++;
	}

	/** 从未掉落过的法杖种类中随机一把；所有种类都掉过则不再产出。 */
	private void dropUniqueWand() {
		Class<?>[] wandClasses = Generator.Category.WAND.classes;
		int mask = Statistics.deathCaveMagicBotWandMask;
		ArrayList<Integer> candidates = new ArrayList<>();
		for (int i = 0; i < wandClasses.length && i < 32; i++) {
			if ((mask & (1 << i)) != 0) continue;
			//死亡笔记：已由其它途径掉过时不再进入本池（避免 markDrop 替换后白占名额）
			if (wandClasses[i] == DeathNoteWand.class && Dungeon.LimitedDrops.DEATH_NOTE.count > 0) continue;
			candidates.add(i);
		}
		if (candidates.isEmpty()) return;

		int idx = Random.element(candidates);
		Statistics.deathCaveMagicBotWandMask = mask | (1 << idx);

		Item wand = (Item) Reflection.newInstance(wandClasses[idx]);
		wand = wand.random();
		wand = DeathNoteWand.markDrop(wand);
		AffixRoller.tryAffix(wand);
		Dungeon.level.drop(wand, pos).sprite.drop();
	}

	// ==================== 存档 ====================

	private static final String ORBS = "orbs";
	private static final String ATTACKS = "attacks";
	private static final String LASER_PENDING = "laser_pending";
	private static final String LASER_CELL = "laser_cell";
	private static final String BURST_CD = "burst_cd";
	private static final String CHESS_AMPLIFY_CD_KEY = "chess_amplify_cd";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(ORBS, orbCount);
		bundle.put(ATTACKS, attacks);
		bundle.put(LASER_PENDING, laserPending);
		bundle.put(LASER_CELL, laserMarkCell);
		bundle.put(BURST_CD, burstCooldown);
		if (chessUnit != null) bundle.put(CHESS_AMPLIFY_CD_KEY, chessAmplifyCooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		orbCount = bundle.getInt(ORBS);
		attacks = bundle.getInt(ATTACKS);
		laserPending = bundle.getBoolean(LASER_PENDING);
		laserMarkCell = bundle.getInt(LASER_CELL);
		//旧存档无该键：按初始冷却处理
		burstCooldown = bundle.contains(BURST_CD) ? bundle.getInt(BURST_CD) : BURST_INITIAL_CD;
		chessAmplifyCooldown = bundle.contains(CHESS_AMPLIFY_CD_KEY) ? bundle.getInt(CHESS_AMPLIFY_CD_KEY) : CHESS_AMPLIFY_CD;
		// viewDistance 不随档保存：读档后重算
		viewDistance = RANGE + 1;
		syncOrbs();
	}
}
