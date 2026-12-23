/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 蓄能体魄（巨型蓄能史莱姆增幅）：最大生命值临时提升，持续40回合。
 * 到期强制回落（当前血量超出原上限则降回）；不叠加（已有该buff时不再增加）。
 */
public class ChargeHPBuff extends Buff {

	private float left = 40f;
	private int bonusHT = 0;

	private static final String LEFT  = "left";
	private static final String BONUS = "bonus";

	//设置临时上限（不叠加：新值<=当前加成时不生效）
	public void setAmount( int amount ) {
		if (amount <= bonusHT) {
			return;
		}
		int diff = amount - bonusHT;
		target.HT += diff;
		target.HP = Math.min( target.HP + diff, target.HT );
		bonusHT = amount;
		left = 40f;
		spend( TICK );
	}

	@Override
	public boolean act() {
		left--;
		if (left <= 0) {
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public void detach() {
		super.detach();
		//到期/移除：恢复上限并强制回落当前血量
		target.HT -= bonusHT;
		target.HP = Math.min( target.HP, target.HT );
		bonusHT = 0;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 1f, 0.8f, 0.2f );
	}

	@Override
	public String toString() {
		return "蓄能体魄";
	}

	@Override
	public String desc() {
		return "最大生命值临时提升 " + bonusHT + " 点，持续 " + (int) Math.ceil( left ) + " 回合。";
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
		bundle.put( BONUS, bonusHT );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.getFloat( LEFT );
		bonusHT = bundle.getInt( BONUS );
	}
}
