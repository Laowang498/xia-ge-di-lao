/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff：濒死反击护盾（每回合衰减5点，存在期间封锁治疗）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;

/**
 * 濒死反击护盾：每回合衰减 5 点；存在期间角色无法获得任何治疗。
 * 护盾耗尽后自动移除（此时角色暴露在致死伤害下，除非击杀敌人免除死亡）。
 */
public class DyingCounterShield extends ShieldBuff {

	{
		revivePersists = true;
	}

	{
		type = buffType.POSITIVE;
	}

	/** 治疗是否被濒死反击护盾封锁（护盾存在期间英雄无法获得任何治疗）。 */
	public static boolean healingBlocked(Char ch) {
		return ch != null && ch instanceof Hero && ch.buff(DyingCounterShield.class) != null;
	}

	@Override
	public boolean act() {
		if (shielding() > 0) {
			decShield(5);
		}
		if (shielding() <= 0) {
			detach();
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public void fx(boolean on) {
		if (on) {
			target.sprite.add(CharSprite.State.SHIELDED);
		} else if (target.buff(Barrier.class) == null && target.buff(GuardianShield.class) == null && target.buff(DyingCounterShield.class) == null) {
			target.sprite.remove(CharSprite.State.SHIELDED);
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.SEAL_SHIELD;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.3f, 0.3f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(shielding());
	}

	@Override
	public String toString() {
		return "濒死反击护盾";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "濒死反击护盾（" + shielding() + "）。护盾存在期间无法获得治疗。";
	}
}