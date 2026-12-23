/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·元素之石「火」释放效果：
 * 下 3 次近战/远程/魔法弹命中时附带灼烧与额外火焰伤害。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class StoneFireImbueBuff extends Buff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	private int minBonus = 1;
	private int maxBonus = 2;
	private float burnTurns = 2f;
	private int stacks = 3;

	public void setup( int minBonus, int maxBonus, float burnTurns, int stacks ) {
		this.minBonus = Math.max( this.minBonus, minBonus );
		this.maxBonus = Math.max( this.maxBonus, maxBonus );
		this.burnTurns = Math.max( this.burnTurns, burnTurns );
		this.stacks = stacks;
	}

	public int rollBonusDamage() {
		return Random.NormalIntRange( minBonus, maxBonus );
	}

	public float burnTurns() {
		return burnTurns;
	}

	public int stacks() {
		return stacks;
	}

	public void consumeStack() {
		stacks--;
		if (stacks <= 0) {
			detach();
		}
	}

	@Override
	public boolean act() {
		//不随回合衰减，直到命中次数用完
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.FIRE;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 1f, 0.55f, 0.2f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( stacks );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", minBonus, maxBonus, dispTurns(burnTurns), stacks );
	}

	private static final String MIN_BONUS = "min_bonus";
	private static final String MAX_BONUS = "max_bonus";
	private static final String BURN_TURNS = "burn_turns";
	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( MIN_BONUS, minBonus );
		bundle.put( MAX_BONUS, maxBonus );
		bundle.put( BURN_TURNS, burnTurns );
		bundle.put( STACKS, stacks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		minBonus = bundle.getInt( MIN_BONUS );
		maxBonus = bundle.getInt( MAX_BONUS );
		burnTurns = bundle.getFloat( BURN_TURNS );
		stacks = bundle.getInt( STACKS );
	}
}