/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 法杖强化（亡灵术士女巫诅咒 +2/+3 与 药水大师 +2/+3 共用）：
 * - 下次施放的任意法杖按"等级+X"结算（参照原版 ScrollEmpower 的 buffedLvl 加成方式）；
 * - 施放一次（wandUsed）即消耗。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class NecromancerStaffEmpower extends Buff {

	{
		revivePersists = true;
	}

	{
		type = buffType.POSITIVE;
	}

	public int bonus = 0;        //下次施法法杖等级加成（1/2）
	public int left = 0;         //剩余强化次数（当前恒为1次）

	//授予强化：女巫诅咒 / 药水大师
	public static void apply(Hero hero, int levelBonus){
		NecromancerStaffEmpower buff = Buff.affect(hero, NecromancerStaffEmpower.class);
		buff.bonus = Math.max(buff.bonus, levelBonus);
		buff.left = 1;
	}

	//下次施法被消费（原版 ScrollEmpower.use 同构）
	public void use(){
		left--;
		if (left <= 0){
			detach();
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.WAND;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.45f, 0.1f, 0.75f); //暗紫：暗黑之力
	}

	@Override
	public String iconTextDisplay() {
		return "+" + bonus;
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, (1f - left) / 1f);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", bonus);
	}

	private static final String BONUS  = "bonus";
	private static final String LEFT   = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(BONUS, bonus);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		bonus = bundle.getInt(BONUS);
		left = bundle.getInt(LEFT);
	}
}
