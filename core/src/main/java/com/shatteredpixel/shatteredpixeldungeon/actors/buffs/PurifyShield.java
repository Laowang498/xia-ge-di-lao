/*
 * 虾哥地牢 —— 剑仙「千万剑决·净化」物理免疫状态。
 *
 * 净化天赋 +2/+3 时获得 1/2 回合物理免疫；实际免疫在 Char.damage() 中判定。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class PurifyShield extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.LIGHT_SHIELD;
	}

	@Override
	public String name() {
		return Messages.get( this, "name" );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", dispTurns() );
	}

	/** 物理免疫触发时的飘字。 */
	public void showImmune() {
		if (target != null && target.sprite != null) {
			target.sprite.showStatus( CharSprite.POSITIVE, Messages.get( this, "immune" ) );
		}
	}
}
