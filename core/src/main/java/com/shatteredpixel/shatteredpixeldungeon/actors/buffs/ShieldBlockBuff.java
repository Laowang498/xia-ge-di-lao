/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 盾牌格挡状态：英雄回合结束未造成近战伤害时获得（普通小木盾、六边形木盾、巨型盾牌及新增盾牌系）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 格挡：英雄回合结束未造成近战攻击伤害时获得，持续到自己下个回合开始。
 * 期间抵挡至多 block 点伤害（优先于其它护盾消耗）。
 */
public class ShieldBlockBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 2;
	}

	private float left = 1f;

	//设置格挡值与持续时间（每次触发「回合结束未造成近战伤害」都会刷新为满值）
	public void setBlock( int value ){
		setShield( value );
		left = 1f;
	}

	@Override
	public boolean act() {
		left -= HoldFast.buffDecayFactor( target );
		if (left <= 0){
			detach();
		} else {
			spend( TICK );
		}
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.DUEL_GUARD;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.5f, 0.7f, 1f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( shielding() );
	}

	@Override
	public void fx( boolean on ){
		if (on){
			target.sprite.add( CharSprite.State.SHIELDED );
		} else if (target.buff( Barrier.class ) == null){
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}

	@Override
	public String desc(){
		return Messages.get( this, "desc", shielding() );
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( LEFT, left );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		left = bundle.getFloat( LEFT );
	}
}
