/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木板（观察者模式·精品陷阱「木板」，玩家需求 2026-10-31）。
 *
 * 玩家口径：
 *   · 该陷阱被视为怪物 —— 占一格、有血条、可被英雄打掉（所以是 Mob，不是 Trap）；
 *   · 血量 100，放下时只有 20，在 3 个回合内逐渐恢复满 100；
 *   · 挡住去路（IMMOVABLE），可以放在出口上，堵住 AI 下楼；
 *   · 模型参考障碍房的木栅栏（见 WoodenPlankSprite）。
 *
 * 为什么继承 {@link BuildingUnit}：
 *  - 占格不动、拒绝一切 Buff（火烧不进、毒不上身）、没有攻击属性（不还手、必中）；
 *  - 阵营保持 NEUTRAL —— HeroAI 的 isFoe() 要求 Alignment.ENEMY，所以所有「索敌」规则
 *    （nearestFoe / visibleFoes / 投掷 / 法杖瞄准…）天然看不见它，只有玩家点名的那条
 *    专用规则（HeroAI 规则1.6）会去砸它。若改成 ENEMY，规则1 会把它当普通怪追着打，
 *    「周围有敌人先清怪」的排序就全乱了。
 *  - NEUTRAL 还顺带保证 Level.mobCount()（只数 ENEMY）不含它，不影响刷怪数量。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.WoodenPlankSprite;
import com.watabou.utils.Bundle;

public class WoodenPlank extends BuildingUnit {

	/** 满血。 */
	public static final int MAX_HP = 100;
	/** 放置后的初始血量（需求：放下时 20）。 */
	public static final int START_HP = 20;
	/** 从 20 回到 100 用的回合数。 */
	public static final int REGEN_TURNS = 3;

	{
		spriteClass = WoodenPlankSprite.class;
		HP = START_HP;
		HT = MAX_HP;
	}

	/** 还剩几个回合的回血。读完档接着回，回满为止。 */
	private int regenLeft = REGEN_TURNS;

	@Override
	public boolean act() {
		if (regenLeft > 0 && HP < HT) {
			//每回合 +27（(100-20)/3 向上取整），第 3 个回合末正好到 100
			int step = (MAX_HP - START_HP + REGEN_TURNS - 1) / REGEN_TURNS;
			HP = Math.min( HT, HP + step );
			regenLeft--;
		}
		spend( TICK );
		return true;
	}

	@Override
	public String name() {
		return "木板";
	}

	@Override
	public String description() {
		return "一堵钉死在原地的木板墙。血量 " + HP + "/" + HT + "，挡住去路，得先砸开才能过去。";
	}

	private static final String REGEN_LEFT = "regen_left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( REGEN_LEFT, regenLeft );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( REGEN_LEFT )) {
			regenLeft = bundle.getInt( REGEN_LEFT );
		}
	}
}
