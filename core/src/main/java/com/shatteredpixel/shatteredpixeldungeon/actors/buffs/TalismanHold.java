/*
 * Shattered Pixel Dungeon
 *
 * 挺住（TalismanHold）：狗符咒释放后获得的 BUFF，持续 3 回合内免伤。
 * 语义参照原版 Invulnerability（无敌）：期间 isInvulnerable 为真，免受伤害。
 * 注意：Char.buff() 为精确类匹配，故 Char.isInvulnerable() 需额外识别本类。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;

public class TalismanHold extends FlavourBuff {

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	public static final float DURATION = 3f;

	@Override
	public void fx(boolean on) {
		if (!target.buffs(ChampionEnemy.class).isEmpty()) return;
		if (on) target.sprite.aura( 0xFFFF00, 5 );
		else target.sprite.clearAura();
	}

	@Override
	public int icon() {
		return BuffIndicator.ANKH;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (DURATION - visualcooldown()) / DURATION);
	}

	{
		immunities.add(Paralysis.class);
		immunities.add(Frost.class);
	}

	@Override
	public boolean attachTo(Char target) {
		if (super.attachTo(target)){
			Buff.detach(target, Paralysis.class);
			Buff.detach(target, Frost.class);
			return true;
		} else {
			return false;
		}
	}
}
