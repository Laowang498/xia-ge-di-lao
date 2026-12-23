/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「万能的钱」的战斗开始护盾：4 回合不衰竭，之后每回合 -20%（最少 3 点），归零移除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.GuardianShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class MoneyShield extends ShieldBuff {

	/** 前 4 回合不衰竭。 */
	public static final int DELAY_TURNS = 4;
	/** 之后每回合衰竭当前护盾的 20%（2026-11-01 玩家口径），但每回合至少 3 点。 */
	public static final float DECAY_RATIO = 0.2f;
	public static final int DECAY_MIN = 3;
	/** 护盾上限（2026-11-01 玩家口径：万能的钱获得的护盾最多 200 点，含护盾增幅后的结果）。 */
	public static final int MAX_SHIELD = 200;

	/** 发放护盾并按上限封顶：setShield 会吃传奇天赋/词条的护盾增幅，故封顶放在增幅之后。 */
	public void setShieldCapped( int amount ){
		setShield( amount );
		if (shielding() > MAX_SHIELD) setShieldRaw( MAX_SHIELD );
	}

	private int delayTurns = DELAY_TURNS;

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		if (delayTurns > 0) {
			delayTurns--;
		} else if (shielding() > 0) {
			decShield(Math.max(DECAY_MIN, Math.round(shielding() * DECAY_RATIO)));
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
		} else if (target.buff(Barrier.class) == null
				&& target.buff(GuardianShield.class) == null) {
			target.sprite.remove(CharSprite.State.SHIELDED);
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(1f, 0.85f, 0.3f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(shielding());
	}

	@Override
	public String toString() {
		return "万能的钱护盾";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "万能的钱提供的护盾（" + shielding() + "）。"
				+ (delayTurns > 0 ? " " + delayTurns + " 回合后开始衰竭。" : " 护盾正在衰竭。");
	}

	private static final String DELAY_TURNS_KEY = "delay_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DELAY_TURNS_KEY, delayTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		delayTurns = bundle.contains(DELAY_TURNS_KEY) ? bundle.getInt(DELAY_TURNS_KEY) : DELAY_TURNS;
	}
}
