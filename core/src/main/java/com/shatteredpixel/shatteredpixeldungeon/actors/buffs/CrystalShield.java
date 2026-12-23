/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵法师的水晶球-保护：为目标提供的护盾。
 * 前 4 回合不衰减（由附加方调用 delay(4f) 实现），之后每回合衰减 1 点。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

public class CrystalShield extends ShieldBuff {

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		decShield(1);
		if (shielding() <= 0){
			detach();
		}
		spend( TICK );
		return true;
	}

	@Override
	public void fx(boolean on) {
		if (on) {
			target.sprite.add(CharSprite.State.SHIELDED);
		} else if (target.buff(ShieldBuff.class) == null) {
			target.sprite.remove(CharSprite.State.SHIELDED);
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon(Image icon) {
		//紫色调，与水晶球一致
		icon.hardlight(0.55f, 0.4f, 0.95f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(shielding());
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", shielding());
	}
}