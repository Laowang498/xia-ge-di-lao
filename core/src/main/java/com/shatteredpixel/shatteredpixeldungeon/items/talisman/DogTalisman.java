/*
 * Shattered Pixel Dungeon
 *
 * 狗符咒：释放后使持有者获得「挺住」BUFF，持续 3 回合内免伤。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.talisman;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.TalismanHold;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class DogTalisman extends Talisman {

	@Override
	protected void beginRelease(Hero hero) {
		Buff.affect(hero, TalismanHold.class, TalismanHold.DURATION);
		GLog.p(Messages.get(this, "release"));
		consumeRelease(hero);
	}
}
