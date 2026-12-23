/*
 * Shattered Pixel Dungeon
 *
 * 兔符咒：释放后使持有者获得原版「瞬间移动」BUFF（复用狂热信徒 BlinkBuff）。
 *  - 战斗中：4 回合；非战斗：8 回合。
 * 说明：原文本「可叠在武器/防具上」未定义贴附效果，故暂不开放贴附（canAffix=false）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.talisman;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

public class RabbitTalisman extends Talisman {

	/** 战斗中持续回合。 */
	public static final float COMBAT_TURNS = 4f;
	/** 非战斗中持续回合。 */
	public static final float PEACE_TURNS = 8f;

	@Override
	protected void beginRelease(Hero hero) {
		boolean inCombat = hero.visibleEnemies() > 0;
		float dur = inCombat ? COMBAT_TURNS : PEACE_TURNS;
		Buff.affect(hero, ZealotTalentFuncs.BlinkBuff.class).setup(dur);
		GLog.p(Messages.get(this, "release", (int)dur));
		consumeRelease(hero);
	}
}
