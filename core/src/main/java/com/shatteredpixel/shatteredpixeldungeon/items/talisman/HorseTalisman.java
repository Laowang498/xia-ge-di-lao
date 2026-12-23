/*
 * Shattered Pixel Dungeon
 *
 * 马符咒：
 *  - 释放：消耗符咒，移除自身负面效果，立刻回复 50% 最大生命，并在 8 回合内再恢复 50%。
 *  - 贴附护甲：生命低于 15% 时触发并消耗，效果同释放。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.talisman;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TalismanRegen;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class HorseTalisman extends Talisman {

	@Override
	public boolean canAffix(){
		return true;
	}

	@Override
	protected void beginRelease(Hero hero) {
		Buff.affect(hero, TalismanRegen.class).triggerFullEffect();
		GLog.p(Messages.get(this, "release"));
		consumeRelease(hero);
	}

	/** 贴附护甲：登记符咒并在已装备时挂载触发 BUFF。 */
	@Override
	public void affixToArmor(Armor armor){
		super.affixToArmor(armor);
		if (armor != null && armor.checkTalisman() == this && armor.isEquipped(Dungeon.hero)){
			Buff.affect(Dungeon.hero, TalismanRegen.class).setupArmor(armor);
		}
	}
}
