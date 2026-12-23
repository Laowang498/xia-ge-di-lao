/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 决斗家天赋「液蕴机敏」（新版）：
 * - 击破破绽后获得，接下来若干次攻击各附带额外伤害
 * - +1：下次 1 次攻击 +2 伤害；+2：下次 2 次攻击各 +4 伤害（可叠加）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class KeenEdgeBuff extends FlavourBuff {

	/** 液蕴机敏：层数（加伤攻击次数）最多叠加到 5。 */
	public static final int MAX_USES = 5;

	//剩余加伤攻击次数
	public int uses = 1;
	//每次攻击附加的伤害
	public int dmgPerUse = 2;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public int icon() {
		return BuffIndicator.WEAPON;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.5f, 0f, 1f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, visualcooldown() / 100f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(uses);
	}

	/** 叠加：新增 uses 次攻击（伤害取较高值），并刷新存在时间；层数上限为 5。 */
	public void stack(int addUses, int dmg) {
		uses = Math.min(MAX_USES, uses + addUses);
		dmgPerUse = Math.max(dmgPerUse, dmg);
		spend(100f);
	}

	@Override
	public String toString() {
		return "液蕴机敏";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "液蕴机敏：接下来 " + uses + " 次攻击各造成额外 " + dmgPerUse + " 点伤害（至多叠加 " + MAX_USES + " 次）。";
	}

	private static final String USES = "uses";
	private static final String DMG  = "dmg";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(USES, uses);
		bundle.put(DMG, dmgPerUse);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		uses = bundle.getInt(USES);
		dmgPerUse = bundle.getInt(DMG);
	}
}
