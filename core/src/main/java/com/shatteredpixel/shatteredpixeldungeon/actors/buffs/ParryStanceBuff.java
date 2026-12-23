/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 剑术大师天赋「防守反击」格挡姿态：
 * - 双击自身进入（或刺剑武技位移期间自动生效，见 FeintGuardBuff）
 * - 姿态期间免疫一切伤害（Char.damage 顶部拦截）
 * - 格挡的首次攻击反弹原伤害
 * - 被硬控攻击命中时免疫硬控并反击攻击者眩晕（Char.add 拦截）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class ParryStanceBuff extends FlavourBuff {

	//本次姿态是否已反弹过首次攻击
	public boolean reflected = false;

	//damage 钩子中记录的最近攻击者（用于硬控反击眩晕，不持久化）
	public Char lastAttacker = null;

	{
		type = buffType.POSITIVE;
		announced = true;
	}

	@Override
	public int icon() {
		return BuffIndicator.DUEL_GUARD;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.3f, 0.5f, 1f);
	}

	@Override
	public float iconFadePercent() {
		return Math.max(0, cooldown() / 2f);
	}

	@Override
	public String toString() {
		return "防守反击";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "防守反击：格挡姿态期间免疫一切伤害与硬控，格挡的首次攻击将反弹原伤害。"
				+ "\nBOSS的冲撞/冲刺技能被格挡时，会中断其冲撞、反弹伤害并使其眩晕2回合。";
	}

	private static final String REFLECTED = "reflected";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(REFLECTED, reflected);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		reflected = bundle.getBoolean(REFLECTED);
	}
}
