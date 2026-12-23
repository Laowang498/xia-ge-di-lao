/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终之地·黑暗持盾战甲【铜墙铁壁】的临时护盾：
 * 固定护盾值 + 固定持续回合，到期整体消失，不随时间衰减。
 * 先于血量吸收伤害；真实伤害仍走独立通道穿透。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class BulwarkShieldBuff extends ShieldBuff {

	{
		type = buffType.POSITIVE;
		shieldUsePriority = 0;
	}

	private float left = 6f;

	/** 设置护盾值并刷新持续时间（不叠加数值，只取较长的剩余时间）。 */
	public void setShieldFor( int value, float turns ) {
		setShield( value );
		left = Math.max( left, turns );
	}

	public float left() {
		return left;
	}

	@Override
	public boolean act() {
		left -= TICK;
		if (left <= 0f) {
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void fx( boolean on ) {
		if (on) {
			target.sprite.add( CharSprite.State.SHIELDED );
		} else {
			//仅当没有其它护盾 Buff 时才移除护盾光环
			boolean otherShield = false;
			for (Buff b : target.buffs( ShieldBuff.class )) {
				if (b != this) {
					otherShield = true;
					break;
				}
			}
			if (!otherShield) {
				target.sprite.remove( CharSprite.State.SHIELDED );
			}
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon( Image icon ) {
		icon.hardlight( 0.55f, 0.6f, 0.78f );
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString( shielding() );
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc", shielding(), (int)Math.ceil( left ) );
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
		left = bundle.contains( LEFT ) ? bundle.getFloat( LEFT ) : 6f;
	}
}
