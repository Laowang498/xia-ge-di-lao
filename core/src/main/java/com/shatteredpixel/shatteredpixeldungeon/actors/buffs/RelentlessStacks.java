/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 拳击手天赋"无情连打"的敌方叠加状态：每层使你对其近战伤害 +1。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.utils.Bundle;

/**
 * 无情连打（挂在敌人身上）：每次英雄近战命中该敌人，叠加 1 层；
 * 你对该敌人近战伤害 +1/层。一旦超过 2 回合未受到你的近战伤害则消失。
 * 叠加层数对 BOSS 封顶（+1:5 / +2:10 / +3:15），非 BOSS 无上限。
 */
public class RelentlessStacks extends Buff {

	private int left = 2;      //2 回合倒计时，被近战命中时刷新
	private int stacks = 0;

	@Override
	public boolean act() {
		left--;
		if (left <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	/** 近战命中后叠加并刷新 2 回合计时；对 BOSS 按天赋点数封顶。 */
	public void gainStack( int points, Char enemy ){
		int cap = points == 1 ? 5 : (points == 2 ? 10 : 15);
		if (Char.hasProp( enemy, Char.Property.BOSS )){
			stacks = Math.min( cap, stacks + 1 );
		} else {
			stacks++;
		}
		left = 2;
		spend( TICK );
	}

	public int stacks(){
		return stacks;
	}

	@Override
	public String toString() {
		return "无情连打";
	}

	@Override
	public String desc() {
		return "每次被你近战攻击命中都会使层数 +1，你对其近战伤害 +1/层。" +
				"超过 2 回合未受到你的近战伤害后消失。" +
				"\n当前层数：" + stacks;
	}

	private static final String LEFT = "left";
	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put( LEFT, left );
		bundle.put( STACKS, stacks );
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getInt( LEFT );
		stacks = bundle.getInt( STACKS );
	}
}