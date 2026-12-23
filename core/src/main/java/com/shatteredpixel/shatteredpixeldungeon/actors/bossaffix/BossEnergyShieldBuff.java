/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条「能量护盾」的开局护盾：
 * - 战斗开始时获得最大生命 25% 的护盾；
 * - 永续：不自然衰减，直到被完全打碎（detachesAtZero 默认 true → 破碎即消失）；
 * - 抵扣规则沿用 ShieldBuff.processDamage（先扣盾、后扣血）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class BossEnergyShieldBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 0;
	}

	@Override
	public boolean act(){
		if (shielding() <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public int icon(){
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ){
		icon.hardlight( 0.5f, 0.72f, 1f );
	}

	@Override
	public String iconTextDisplay(){
		return Integer.toString( shielding() );
	}

	@Override
	public void fx( boolean on ){
		if (on){
			target.sprite.add( CharSprite.State.SHIELDED );
		} else if (target.buff( Barrier.class ) == null && target.buff( ArmorShieldBuff.class ) == null){
			target.sprite.remove( CharSprite.State.SHIELDED );
		}
	}
}
