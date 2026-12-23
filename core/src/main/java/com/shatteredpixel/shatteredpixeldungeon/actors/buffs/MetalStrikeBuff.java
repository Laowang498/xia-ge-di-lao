/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 元素精灵·元素之石「金」释放效果：
 * 接下来 3 次攻击附加固定物理伤害；命中时在敌人所在格生成等同实际伤害的金币。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class MetalStrikeBuff extends Buff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	private int bonus = 0;
	private int stacks = 3;

	public void setup( int bonus, int stacks ) {
		this.bonus = Math.max( this.bonus, bonus );
		this.stacks = stacks;
	}

	public int bonus() {
		return bonus;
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
		//不随回合衰减，直到攻击次数用完
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.UPGRADE;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 1f, 0.85f, 0.2f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( stacks );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", bonus, stacks );
	}

	private static final String BONUS = "bonus";
	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BONUS, bonus );
		bundle.put( STACKS, stacks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		bonus = bundle.getInt( BONUS );
		stacks = bundle.getInt( STACKS );
	}
}