/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 腐莓触手「存续」状态（元素精灵·木灵专精召唤物）：
 * - 仅用于显示：图标 TIME（与其它召唤物 SummonTimer 同款）、图标文字 = 剩余回合数、长按显示说明；
 * - 真实存活逻辑仍由 Tendril.life 字段承担，本状态不扣回合、不参与生死判定（default act → diactivate）。
 * - 触手死亡/移除时随 Char 一并 detach；无自有字段，不入存档。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tendril;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class TendrilLife extends Buff {

	{
		type = buffType.POSITIVE;
	}

	@Override
	public int icon(){
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon( Image icon ){
		//绿色系，与触手呼应
		icon.hardlight( 0.45f, 0.85f, 0.35f );
	}

	/** 剩余回合数（向上取整，最小值 0）。 */
	private int turnsLeft(){
		if (target instanceof Tendril){
			return Math.max( 0, (int)Math.ceil( ((Tendril) target).life ) );
		}
		return 0;
	}

	/** 状态数字：图标上显示剩余回合数。 */
	@Override
	public String iconTextDisplay(){
		if (target instanceof Tendril){
			return Integer.toString( turnsLeft() );
		}
		return "";
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", turnsLeft() );
	}
}