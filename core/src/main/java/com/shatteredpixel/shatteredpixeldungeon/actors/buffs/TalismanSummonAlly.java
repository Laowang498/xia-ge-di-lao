/*
 * Shattered Pixel Dungeon
 *
 * 符咒召唤物标记（TalismanSummonAlly）：鼠符咒系召唤物的存在计时。
 *  - 鼠符咒复活的鼠王（RatKingAlly）召唤的老鼠守卫/腐臭老鼠：至多存在 20 回合
 *    （玩家设定 2026-10-18，由 {@link #setLeft(float)} 指定），到期无尸体、无掉落地消散。
 *  - 遗留的"召唤 4 只强化老鼠"路径（无调用方）默认 100 回合，到期仅摘除标记。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RatGuardAlly;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class TalismanSummonAlly extends AllyBuff {

	{
		type = buffType.POSITIVE;
	}

	public static final float DURATION = 100f;

	private float left = DURATION;

	/** 设置剩余存在回合（鼠符咒鼠王的召唤物：至多存在 20 回合）。 */
	public void setLeft( float turns ){
		left = turns;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public boolean act() {
		left--;
		if (left <= 0f) {
			//先摘标记（避免本体消散后再动 buff），再让鼠符咒鼠王的召唤物无尸体、无掉落地消散
			Char host = target;
			detach();
			if (host instanceof RatGuardAlly && host.isAlive()) {
				((RatGuardAlly) host).expire();
			}
			return true;
		}
		spend( TICK );
		return true;
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getFloat( LEFT );
	}
}
