/*
 * Shattered Pixel Dungeon
 *
 * 强化老鼠（ReinforcedRat）：鼠符咒召唤的盟友。
 *  - 生命 = 玩家最大生命 × 25% + 40；
 *  - 攻击 6~12；双倍移速与攻速；持续 100 回合（由 TalismanSummonAlly 计时）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.utils.Random;

public class ReinforcedRat extends Rat {

	{
		EXP = 0;
	}

	public ReinforcedRat() {
		super();
		HP = HT = 40;
	}

	public ReinforcedRat( Hero hero ) {
		super();
		int bonus = (hero != null) ? Math.round(hero.HT * 0.25f) : 0;
		HP = HT = 40 + bonus;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange(6, 12);
	}

	@Override
	public int attackSkill( Char target ) {
		return 12 + DungeonDepthBonus();
	}

	private int DungeonDepthBonus() {
		return 0;
	}

	@Override
	public float attackDelay() {
		return super.attackDelay() * 0.5f;
	}

	@Override
	public float speed() {
		return super.speed() * 2f;
	}
}
