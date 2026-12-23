/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终BOSS「克苏鲁」·速度税（T3）。
 *
 * 口径（玩家 2026-10-29 修订）：
 *  - 战斗开始解除玩家已有加速类 Buff（Haste/GreaterHaste/Stamina/Adrenaline/Momentum/Dread）；
 *  - 战斗期间玩家移速最高 150%、攻击速度最高 150%（攻击间隔不低于 1/1.5）；
 *  - 不再吸取玩家速度，也不再把玩家的速度增量转给 BOSS；
 *  - 只在开战那一层生效，BOSS 死亡 / 离层 / 玩家死亡时立即解除，未激活时对所有调用方零影响。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;

public class CthulhuSpeedTax extends Buff {

	//玩家战斗期间的移速/攻速上限（150%）
	private static final float MAX_SPEED = 1.5f;
	private static final float MIN_DELAY = 1f / MAX_SPEED;

	//静态态：只允许同一时间存在一个「克苏鲁速度税」；未激活时 Hero 侧零影响
	private static boolean active = false;
	private static int bossId = -1;
	private static int depth = -1;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	public static boolean isActive() {
		return active;
	}

	/** 只在「激活且仍停留在开战那一层」时生效；离开层/新开一局自动失效。 */
	private static boolean isActiveHere() {
		return active && depth >= 0 && Dungeon.depth == depth;
	}

	/** 战斗开始：解除玩家加速、挂速度税（幂等）。 */
	public static void begin( Char boss ) {
		Hero hero = Dungeon.hero;
		if (hero == null) return;

		if (active && depth == Dungeon.depth && (boss == null || boss.id() == bossId)) {
			if (hero.buff( CthulhuSpeedTax.class ) == null) {
				Buff.affect( hero, CthulhuSpeedTax.class );
			}
			return;
		}

		Buff.affect( hero, CthulhuSpeedTax.class );
		Buff.detach( hero, Haste.class );
		Buff.detach( hero, GreaterHaste.class );
		Buff.detach( hero, Stamina.class );
		Buff.detach( hero, Adrenaline.class );
		Buff.detach( hero, Momentum.class );
		Buff.detach( hero, Dread.class );

		active = true;
		bossId = boss == null ? -1 : boss.id();
		depth = Dungeon.depth;
	}

	/** 每 BOSS 回合调用：若速度税未激活（读档/初次进入战斗）则补挂。 */
	public static void ensureFor( Char boss ) {
		if (!isActiveHere()) {
			begin( boss );
		} else if (Dungeon.hero != null && Dungeon.hero.buff( CthulhuSpeedTax.class ) == null) {
			Buff.affect( Dungeon.hero, CthulhuSpeedTax.class );
		}
	}

	/** 解除速度税：BOSS 死亡 / 处决 / 离开本层 / 玩家死亡。 */
	public static void end() {
		active = false;
		bossId = -1;
		depth = -1;
		if (Dungeon.hero != null) {
			Buff.detach( Dungeon.hero, CthulhuSpeedTax.class );
		}
	}

	/** Hero.speed() 末尾调用：未激活返回原值，激活时封顶 150%。 */
	public static float modifySpeed( Hero hero, float raw ) {
		if (!isActiveHere()) return raw;
		return Math.min( raw, MAX_SPEED );
	}

	/** Hero.attackDelay() 末尾调用：未激活返回原值，激活时间隔不低于 1/1.5（攻速封顶 150%）。 */
	public static float modifyDelay( Hero hero, float raw ) {
		if (!isActiveHere()) return raw;
		return Math.max( raw, MIN_DELAY );
	}

	@Override
	public boolean act() {
		//永续 Buff：战斗结束由 Cthulhu.die / Hero.die / 离层统一解除
		spend( TICK );
		if (!isActiveHere() || Dungeon.hero == null || Dungeon.hero != target) {
			detach();
			return true;
		}
		if (bossId >= 0 && Actor.findById( bossId ) == null) {
			active = false;
			bossId = -1;
			detach();
		}
		return true;
	}

}
