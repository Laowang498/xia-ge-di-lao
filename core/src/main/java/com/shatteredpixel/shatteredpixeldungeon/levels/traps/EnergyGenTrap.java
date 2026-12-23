package com.shatteredpixel.shatteredpixeldungeon.levels.traps;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SpectatorEnergyGen;

/*
 * 惊天大变（观察者防守）—— 生能陷阱（玩家口径 2026-11-01）。
 *
 * 数值：埋下 0 点能量、放置 2 回合、冷却 35 回合。
 * AI 踩中 → 英雄获得「生能」状态：接下来 2 场战斗里，AI 每用一次道具（药水/卷轴/食物/种子/炸弹）
 * 观察者回 2 点能量。触发时若正处在战斗中，当前这场算第 1 场。
 */
public class EnergyGenTrap extends Trap {

	{
		color = TEAL;
		shape = STARS;
	}

	@Override
	public void trigger() {
		if (Dungeon.hero == null || !Dungeon.hero.isAlive() || Dungeon.hero.pos != pos) return;
		super.trigger();
	}

	@Override
	public void activate() {
		if (!SpectatorMode.active) return;
		Buff.affect( Dungeon.hero, SpectatorEnergyGen.class );
	}
}
