/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 石巨像专用护盾（元素精灵·装甲主动技【石巨像】）：
 * - 石巨像自身：佩戴召唤物戒指时，每 3 次攻击获得「18% 最大生命值」护盾，持续 3 回合；
 * - 英雄：天赋「保护我！」靠近时获得石巨像当前生命值 15/20/25/30% 的护盾，持续 4 回合。
 * 口径：护盾值不衰减，到期整体消失；不与其他护盾叠加（同名 Buff 只刷新数值与时间中的较大者）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class ColossusShieldBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 0;
	}

	/** 剩余回合（到期整体消失）。 */
	private float left = 3f;

	/** 设置护盾并给定持续时间（二者取较大值，不叠加数值）。 */
	public void setShieldFor( int value, float turns ) {
		setShield( value );
		left = Math.max( left, turns );
	}

	public float left(){
		return left;
	}

	@Override
	public boolean act() {
		left -= TICK;
		if (left <= 0f){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.68f, 0.66f, 0.72f );	//岩石灰
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( shielding() );
	}

	@Override
	public void fx( boolean on ) {
		if (on){
			target.sprite.add( CharSprite.State.SHIELDED );
		} else if (target.buff( Barrier.class ) == null){
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}

	@Override
	public String desc() {
		if (target instanceof Hero){
			return Messages.get( this, "desc_hero", shielding() );
		}
		return Messages.get( this, "desc", shielding() );
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		left = bundle.contains( LEFT ) ? bundle.getFloat( LEFT ) : 3f;
	}
}
