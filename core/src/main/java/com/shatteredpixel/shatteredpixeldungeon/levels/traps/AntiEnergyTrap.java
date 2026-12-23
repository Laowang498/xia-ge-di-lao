package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;

/*
 * 惊天大变（观察者防守）—— 反能陷阱（玩家口径 2026-11-01）。
 *
 * 数值：埋下 10 点能量、放置 1 回合、冷却 15 回合。
 * AI 踩中 → 观察者回 5 点能量，并给英雄挂 10 回合虚弱（攻击力 -25%）。
 *
 * 和能量陷阱一样只认 AI（英雄）踩中，玩家自己放的怪踩上去不触发。
 */
public class AntiEnergyTrap extends Trap {

	{
		color = VIOLET;
		shape = CROSSHAIR;
	}

	@Override
	public void trigger() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.pos != pos) return;
		super.trigger();
	}

	@Override
	public void activate() {
		if (!SpectatorMode.active) return;
		if (playerLaid) SpectatorMode.addEnergy( 5, "反能陷阱" );
		Buff.prolong( Dungeon.hero, Weakness.class, 10f );
	}
}
