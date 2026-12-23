/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 火鸡：中立逃跑生物（"火鸡派对"事件 / 普通层初始刷新的中立单位）。
 * - 属性：HP/HT = 6 + 当前楼层；移速 2；不主动攻击，发现玩家/怪物即逃跑（转敌对后依旧是只逃不打）。
 * - 中立：默认 NEUTRAL，且可被玩家点击主动攻击（覆写 heroShouldInteract 恒为 false）；
 *        受到伤害或负面状态后转为敌对（照角羊/巨剑守卫模板）。
 * - 特性：自身视野(FOV)内出现任意"非火鸡"的存活单位（英雄或怪）即远离；脱离视野恢复游荡，不消失。
 * - 闪避：对"远程武器"（投掷武器/弓）攻击，99% 概率完全闪避（被奇袭/麻痹时无法闪避）；近战无额外闪避。
 * - 魔弹回避：被玩家的魔法飞弹命中时，99% 概率往相邻 1 格可躲避处挪一步并免疫本次伤害；
 *            掷点失败或旁边无可躲格则照常受击。
 * - 掉落：必定掉落 1 个生火鸡肉；若死于火焰伤害则改掉 1 个熟火鸡肉。
 *        腐化单位（盟友）死亡不掉落（盟军死亡不掉落物品，杜绝腐化→击杀刷肉）。
 *
 * 注意：转敌对后 Mob.die() 会走"敌方掉落"分支调用 rollToDropLoot()，
 *      而本怪掉落统一在 die() 内手动处理，故覆写 rollToDropLoot() 恒为空，避免重复掉落。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.food.CookedTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.food.RawTurkeyMeat;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfMagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.TurkeySprite;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;

public class Turkey extends Mob {

	/** 对远程武器（投掷/弓）攻击的闪避概率；魔法飞弹的躲避概率同值。 */
	private static final float DODGE_CHANCE = 0.99f;

	// 逃跑防抖：上一步离开的格子。逃跑时禁止立刻踩回去，
	// 避免在门/窄通道处因"最远格"左右对称而两格间来回横跳（表现为"卡门上下移动"）。
	private int lastFleeFrom = -1;

	{
		spriteClass = TurkeySprite.class;

		//血量随楼层成长：6 + 当前楼层
		HP = HT = 6 + Math.max(0, Dungeon.depth);
		baseSpeed = 2f;
		EXP = 0;

		alignment = Alignment.NEUTRAL;
		state = WANDERING;
	}

	@Override
	protected boolean act() {

		// 本方法在逃跑分支会跳过 super.act()，因此需手动刷新自身视野
		if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
			fieldOfView = new boolean[Dungeon.level.length()];
		}
		Dungeon.level.updateFieldOfView( this, fieldOfView );

		if (paralysed > 0) {
			spend( TICK );
			return true;
		}

		Char threat = findThreat();
		if (threat != null) {
			int oldPos = pos;
			if (fleeStep( threat.pos )) {
				// 移速 2 -> 每步占 0.5 回合（一回合可逃 2 格）
				spend( 1f / speed() );
				return moveSprite( oldPos, pos );
			} else {
				// 无路可逃：原地不动，绝不反击
				spend( TICK );
				return true;
			}
		}

		// 无威胁：交回框架游荡（同时会再次刷新 FOV，无副作用）
		return super.act();
	}

	/**
	 * 远离威胁走一步（等价原 getFurther，额外加"不立刻回头"防抖）。
	 * 把"刚离开的那一格"临时设为不可走，避免在门/窄通道两格间来回横跳；
	 * 若因此彻底无路（死角），再放开限制允许回头，保证不会卡死。
	 */
	private boolean fleeStep( int threatPos ) {
		if (rooted || threatPos == pos) {
			return false;
		}

		boolean[] passable = Dungeon.level.passable.clone();
		if (lastFleeFrom >= 0 && lastFleeFrom < passable.length) {
			passable[lastFleeFrom] = false;
		}

		int step = Dungeon.flee( this, threatPos, passable, fieldOfView, true );
		if (step == -1 && lastFleeFrom >= 0) {
			// 兜底：封了回头格导致无路可走时，允许回头，避免卡死
			step = Dungeon.flee( this, threatPos, Dungeon.level.passable, fieldOfView, true );
		}
		if (step == -1) {
			return false;
		}

		lastFleeFrom = pos;
		move( step );
		return true;
	}

	/** 视野内首个"非火鸡"的存活单位（英雄或任意怪） */
	private Char findThreat() {
		if (fieldOfView == null) {
			return null;
		}
		for (Char c : Actor.chars()) {
			if (c == this || c instanceof Turkey || !c.isAlive() || c.invisible > 0) {
				continue;
			}
			if (c.pos < 0 || c.pos >= fieldOfView.length) {
				continue;
			}
			if (fieldOfView[c.pos]) {
				return c;
			}
		}
		return null;
	}

	/**
	 * 对"远程武器"（投掷武器 / 弓）攻击：99% 概率完全闪避（判定为未命中、飘闪避字）。
	 * 被奇袭或麻痹时无法闪避；近战/法术不受影响。
	 * 通过 Char.trySpecialDodge 钩子实现——不走 defenseSkill 数值，避免命中属性/命中累积稀释概率。
	 */
	@Override
	public boolean trySpecialDodge( Char attacker ) {
		if ( !isRangedWeaponAttacker( attacker ) || surprisedBy( attacker ) || paralysed > 0 ) {
			return false;
		}
		return Random.Float() < DODGE_CHANCE;
	}

	/**
	 * 中立但可被玩家主动攻击：点击火鸡 = 攻击。
	 * 默认 Mob 实现对非敌对阵营返回 true，点击只会"交互/换位"，导致打不到它。
	 */
	@Override
	public boolean heroShouldInteract() {
		return false;
	}

	/** 攻击者是否正使用远程武器（投掷武器 / 弓） */
	private boolean isRangedWeaponAttacker( Char enemy ) {
		if ( !(enemy instanceof Hero) ) {
			return false;
		}
		KindOfWeapon wep = ((Hero) enemy).belongings.attackingWeapon();
		return wep instanceof MissileWeapon || wep instanceof SpiritBow;
	}

	@Override
	public void damage( int dmg, Object src ) {
		// 回合外被玩家的魔法飞弹命中：往相邻 1 格可躲避处躲避，本次伤害无效
		if ( isAlive() && src instanceof WandOfMagicMissile && tryDodgeMagicMissile() ) {
			return;
		}
		// 中立：受伤害后转为敌对（照角羊/巨剑守卫模板）
		becomeHostile( src );
		super.damage( dmg, src );
	}

	// 中立：受到负面状态后转为敌对
	@Override
	public boolean add( Buff buff ) {
		if (super.add( buff )) {
			if (buff.type == Buff.buffType.NEGATIVE) {
				becomeHostile( null );
			}
			return true;
		}
		return false;
	}

	/** 中立 -> 敌对：只在首次触发。转敌后本怪的自定义 act() 仍只逃跑、不反击。 */
	private void becomeHostile( Object src ) {
		if (alignment != Alignment.NEUTRAL) {
			return;
		}
		alignment = Alignment.ENEMY;
		if (src instanceof Char && ((Char) src).isAlive()) {
			aggro( (Char) src );
		} else if (Dungeon.hero != null) {
			aggro( Dungeon.hero );
		}
		state = HUNTING;
	}

	/**
	 * 转敌对后 Mob.die() 会走"敌方掉落"分支调用本方法（含财富之戒/幸运/词条混沌地牢等额外掉落）。
	 * 本怪的掉落统一在 die() 内手动处理，这里置空以避免重复掉落与无关额外掉落。
	 */
	@Override
	public void rollToDropLoot() {
		// no-op
	}

	/**
	 * 向相邻 1 格的"可躲避处"（可走、无单位、非射手所在格）挪一步，
	 * 优先远离射手。成功返回 true；99% 掷点失败、或无路可躲时返回 false（照常受击）。
	 * 该位移为瞬时动作，不消耗回合（可在回合外触发）。
	 */
	private boolean tryDodgeMagicMissile() {
		// 99% 概率尝试躲避；掷点失败则照常吃满伤害
		if (Random.Float() >= DODGE_CHANCE) {
			return false;
		}

		Char attacker = Dungeon.hero;

		int best = -1;
		int bestDist = -1;
		for (int dir : PathFinder.NEIGHBOURS8) {
			int cell = pos + dir;
			if (cell < 0 || cell >= Dungeon.level.length()) {
				continue;
			}
			if (attacker != null && cell == attacker.pos) {
				continue;
			}
			if (Dungeon.level.solid[cell] || !(Dungeon.level.passable[cell] || Dungeon.level.avoid[cell])) {
				continue;
			}
			if (Actor.findChar( cell ) != null) {
				continue;
			}
			int d = (attacker == null) ? 0 : Dungeon.level.distance( cell, attacker.pos );
			if (d > bestDist) {
				bestDist = d;
				best = cell;
			}
		}

		if (best == -1) {
			return false;
		}

		//2026-11-29 统一位移拦截：被缠绕/束地时无法瞬移躲避
		if (com.shatteredpixel.shatteredpixeldungeon.actors.DisplacementFuncs.tryDisplace( this )) {
			return false;
		}

		int oldPos = pos;
		move( best, false );        // 瞬时移动，不消耗回合
		moveSprite( oldPos, pos );  // 播放躲避位移
		return true;
	}

	/** 是否"火焰伤害"来源：灼烧 DOT / 火元素 / 火焰法杖。 */
	private boolean isFireDamage( Object src ) {
		return PrismaticArmor.isFireSource( src ) || src instanceof WandOfFireblast;
	}

	@Override
	public void die( Object cause ) {
		//中立/敌方单位：必定掉落 1 个火鸡肉（不依赖 Mob 的敌方掉落分支，也不掉金币）；
		//死于火焰伤害则掉落熟火鸡肉，否则掉落生火鸡肉。
		//腐化单位（盟友）死亡不掉落：照盟军死亡不掉落物品规则，同时杜绝腐化→击杀刷肉
		if (alignment != Alignment.ALLY && Dungeon.level != null) {
			Heap heap = Dungeon.level.drop(
					isFireDamage( cause ) ? new CookedTurkeyMeat() : new RawTurkeyMeat(), pos );
			if (heap != null && heap.sprite != null) {
				heap.sprite.drop();
			}
		}
		super.die( cause );
	}
}