/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 「爪痕」：爪类武技「兽爪连击」挂在敌人身上的永久负面状态（无持续时间）。
 * 每次对该敌人施放武技后 +1 层；后续每次该武技对其每段伤害 +BONUS_PER_STACK。
 * 层数以数字显示在状态图标上。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class ClawComboTracker extends Buff {

	public static final int BONUS_PER_STACK = 2;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public int stacks = 0;

	public void addStack(){
		stacks++;
	}

	@Override
	public boolean act(){
		spend( TICK );
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.WEAKNESS;
	}

	@Override
	public void tintIcon(Image icon){
		icon.hardlight(1f, 0.55f, 0.55f);
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString(stacks);
	}

	@Override
	public String desc(){
		return Messages.get(this, "desc", stacks, stacks * BONUS_PER_STACK);
	}

	private static final String STACKS = "stacks";

	@Override
	public void storeInBundle(Bundle bundle){
		super.storeInBundle(bundle);
		bundle.put(STACKS, stacks);
	}

	@Override
	public void restoreFromBundle(Bundle bundle){
		super.restoreFromBundle(bundle);
		stacks = bundle.getInt(STACKS);
	}
}