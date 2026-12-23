/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Regen buff for custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.BloodTyrantArmor;
import com.watabou.utils.Bundle;

/**
 * 霸王血铠的生命恢复：每5回合恢复 1 + 每5级1 点生命。
 * 仅在穿戴霸王血铠期间生效，卸下时由护甲主动移除（此处兜底自检）。
 */
public class BloodTyrantRegen extends Buff {

	private int ticks = 0;
	private int lastLvl = 0;

	private static final String TICKS = "ticks";

	@Override
	public boolean act() {
		Hero hero = (Hero) target;
		//兜底：未穿戴霸王血铠时移除自身
		if (hero.belongings == null || !(hero.belongings.armor instanceof BloodTyrantArmor)){
			detach();
			return true;
		}
		int lvl = ((BloodTyrantArmor) hero.belongings.armor).buffedLvl();
		//等级变化时（升级卷轴等直接改级路径）刷新最大生命
		if (lvl != lastLvl){
			lastLvl = lvl;
			hero.updateHT( false );
		}
		ticks++;
		if (ticks >= 5){
			ticks = 0;
			int amount = BloodTyrantArmor.regenAmount( lvl );
			//饥饿状态下不再自然恢复（饥饿度>0 才恢复；不弹任何提示）
			if (hero.HP < hero.HT && amount > 0 && !hero.isStarving()){
				hero.HP = Math.min( hero.HT, hero.HP + amount );
			}
		}
		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TICKS, ticks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		ticks = bundle.getInt( TICKS );
	}
}
