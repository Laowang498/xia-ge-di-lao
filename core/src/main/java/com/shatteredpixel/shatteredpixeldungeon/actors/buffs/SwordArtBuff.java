/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑术大师天赋「剑的艺术」：
 * - 击破破绽后获得，下次攻击有 50% 概率暴击
 * - 暴击伤害 125%/145%/155%（按天赋等级）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class SwordArtBuff extends FlavourBuff {

	//剑的艺术天赋等级（1~3）
	public int pts = 1;

	{
		type = buffType.POSITIVE;
	}

	/** 暴击伤害倍率（125%/145%/155%） */
	public float critMultiplier() {
		switch (pts) {
			case 3: default:
				return 1.55f;
			case 2:
				return 1.45f;
			case 1:
				return 1.25f;
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.PREPARATION;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.85f, 0.15f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, visualcooldown() / 100f);
	}

	@Override
	public String toString() {
		return "剑的艺术";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "剑的艺术：下次攻击有 50% 概率暴击，造成 " + Math.round(critMultiplier() * 100) + "% 伤害。";
	}

	private static final String PTS = "pts";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(PTS, pts);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		pts = bundle.getInt(PTS);
	}
}
