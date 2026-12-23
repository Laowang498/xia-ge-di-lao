/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 豺狼重盾手·能量护盾：发现英雄后的下一次自身行动回合若仍能看到英雄，则获得 12 点护盾。
 * - 不随回合衰减（act() 仅空转计时）
 * - 脱战（失去目标 / 丢失视野）时由怪物在 Hunting.act 中立即移除
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class GnollEnergyShieldBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 0;
	}

	//设置护盾值（12点）
	public void setValue( int value ) {
		setShield( value );
	}

	//不衰减：仅按回合空转，等待怪物在脱战时移除
	@Override
	public boolean act() {
		spend( TICK );
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.5f, 0.85f, 1f );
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
		return Messages.get( this, "desc", shielding() );
	}
}