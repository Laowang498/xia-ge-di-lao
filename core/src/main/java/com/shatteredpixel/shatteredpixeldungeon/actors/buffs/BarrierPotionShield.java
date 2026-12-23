/*
 * 家园药水：屏障合剂的限时护盾。
 *
 * 口径（2026-11-19 用户确认）：
 *  - 护盾量 = 最大生命 ×50%（由 BarrierPotion 传入）；
 *  - 前 15 回合保持不衰减；
 *  - 15 回合后每回合衰减 2 点，直到护盾耗尽。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class BarrierPotionShield extends ShieldBuff {

	public static final int HOLD_TURNS = 15;
	public static final int DECAY_PER_TURN = 2;

	private int turns = HOLD_TURNS;

	{
		type = buffType.POSITIVE;
	}

	public static void apply( Char target, int shield ){
		if (target == null || shield <= 0) return;
		BarrierPotionShield b = Buff.affect( target, BarrierPotionShield.class );
		b.setShield( shield );
		b.turns = HOLD_TURNS;
		BuffIndicator.refreshHero();
	}

	@Override
	public boolean act(){
		if (turns > 0){
			turns--;
		} else {
			absorbDamage( DECAY_PER_TURN );
		}

		if (shielding() <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void fx( boolean on ){
		if (target == null || target.sprite == null) return;
		if (on){
			target.sprite.add( CharSprite.State.SHIELDED );
		} else {
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}

	@Override
	public int icon(){
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.5f, 0.9f, 1.4f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( shielding() );
	}

	@Override
	public String desc(){
		if (turns > 0){
			return Messages.get( this, "desc", turns, shielding() );
		}
		return Messages.get( this, "desc_decay", DECAY_PER_TURN, shielding() );
	}

	private static final String TURNS = "turns";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		turns = bundle.getInt( TURNS );
	}
}
