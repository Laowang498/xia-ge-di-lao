/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff：守护者（受击获得护盾并衰减）的护盾。
 * 获得护盾后前 2 回合不衰竭，之后每回合衰竭 1 点，归零自动移除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 守护者天赋提供的护盾。触发后获得 5 + 等级*2 点护盾，
 * 前 2 回合稳定，之后每回合衰竭 1 点直到耗尽。
 */
public class GuardianShield extends ShieldBuff {

	private int delayTurns = 2;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		if (delayTurns > 0) {
			delayTurns--;
		} else if (shielding() > 0) {
			decShield(1);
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
		} else if (target.buff(Barrier.class) == null && target.buff(GuardianShield.class) == null) {
			target.sprite.remove(CharSprite.State.SHIELDED);
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.5f, 1f, 2f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(shielding());
	}

	@Override
	public String toString() {
		return "守护者护盾";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "守护者提供的护盾（" + shielding() + "）。" + (delayTurns > 0 ? " " + delayTurns + " 回合后开始衰竭。" : " 护盾正在衰竭。");
	}

	private static final String DELAY_TURNS = "delay_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DELAY_TURNS, delayTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		delayTurns = bundle.getInt(DELAY_TURNS);
	}
}