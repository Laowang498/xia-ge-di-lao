/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option), any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.Viscosity;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 史莱姆护甲：3阶护甲。
 * +0级抵挡2~10, 每升1级min+1/max+2(+6时8~22), 力量需求14(tier3原生)。
 * 必定携带粘稠附魔。
 * [6级解锁]滑溜: 受到近战攻击(攻击者相邻)且判定命中时, 25%概率重新进行一次闪避判定。
 * 仅由超巨型史莱姆BOSS额外掉落, 不进普通掉落池/商店。
 */
public class SlimeArmor extends Armor {

	{
		image = ItemSpriteSheet.SLIME_ARMOR;
	}

	public SlimeArmor() {
		super( 3 );
		//必定携带粘稠附魔(非诅咒变体)
		inscribe( new Viscosity() );
	}

	@Override
	public int DRMax( int lvl ) {
		return 10 + 2 * lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return 2 + lvl;
	}

	@Override
	public String info() {
		String info = super.info();
		//[6级解锁]滑溜: 未达成6级整条灰色, 达成后数值黄色
		if (buffedLvl() >= 6) {
			info += "\n\n" + Messages.get( this, "slip_unlocked" );
		} else {
			info += "\n\n~~" + Messages.get( this, "slip_locked" ) + "~~";
		}
		return info;
	}
}
