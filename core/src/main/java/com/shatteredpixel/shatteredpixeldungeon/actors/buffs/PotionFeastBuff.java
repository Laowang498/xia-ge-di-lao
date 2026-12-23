/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 药水狂欢（PotionFeast）Buff：持续 20 回合；
 * 迷醉的炼金能量环绕着英雄，期间视觉效果提示狂欢状态。
 * 秘境精华/爆破/灾厄的实现在 PotionFeast.java 与 Potion 钩子。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class PotionFeastBuff extends Buff {

	public static final float DURATION = 20f;

	private float left = DURATION;

	public void setLeft(float duration){ left = duration; }

	{
		type = Buff.buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		left -= TICK;
		if (target != null && target.sprite != null && left > 0){
			target.sprite.centerEmitter().burst(ShadowParticle.CURSE, 1);
		}
		if (left <= 0){
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.TIME;
	}

	@Override
	public void tintIcon(com.watabou.noosa.Image icon) {
		icon.hardlight(0.9f, 0.3f, 0.5f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, 1f - (left / DURATION));
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", (int)left);
	}

	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat(LEFT);
	}
}