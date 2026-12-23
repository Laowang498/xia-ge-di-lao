/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DyingCounterShield;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 余烬恢复：带有灼烧的敌人死亡时触发。
 * 4 回合内回复 4 点血量（可叠加：重复触发累积回复量，但持续时间不超过 4 回合）。
 * 触发时图标明亮，随着回复殆尽逐渐变暗。
 */
public class EmberRegen extends Buff {

	{
		revivePersists = true;
	}

	/** 剩余总回复量。 */
	private int healLeft = 0;
	/** 剩余持续时间（回合）。 */
	private int turns = 0;

	/** 触发一次：叠加指定回复量（2026-11-14 用户口径：余烬恢复量 = 死亡敌人剩余灼烧时长），持续时间追加但不超过 4 回合。 */
	public static void trigger(Hero hero, int healAmount) {
		EmberRegen regen = Buff.affect(hero, EmberRegen.class);
		regen.healLeft += Math.max( 1, healAmount );
		regen.turns = Math.min(4, regen.turns + 4);
		BuffIndicator.refreshHero();
	}

	@Override
	public boolean act() {
		if (target == null || !target.isAlive()) {
			detach();
			return true;
		}
		if (turns <= 0 || healLeft <= 0) {
			detach();
			return true;
		}
		//传奇天赋：濒死反击护盾存在期间无法获得治疗（余烬恢复暂停，护盾消失后继续）
		if (DyingCounterShield.healingBlocked(target)){
			spend(TICK);
			return true;
		}
		//把剩余回复量均摊到剩余回合，最后一回合一次回满
		int healPerTurn = (int) Math.ceil((float) healLeft / turns);
		healPerTurn = Math.min(healPerTurn, healLeft);
		healLeft -= healPerTurn;
		turns--;

		target.HP = Math.min(target.HT, target.HP + healPerTurn);
		target.sprite.showStatus(CharSprite.POSITIVE, Integer.toString(healPerTurn));

		if (turns <= 0 || healLeft <= 0) {
			detach();
		} else {
			BuffIndicator.refreshHero();
		}
		spend(TICK);
		return true;
	}

	private static final String HEAL_LEFT = "heal_left";
	private static final String TURNS = "turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HEAL_LEFT, healLeft);
		bundle.put(TURNS, turns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		healLeft = bundle.getInt(HEAL_LEFT);
		turns = bundle.getInt(TURNS);
	}

	@Override
	public int icon() {
		return BuffIndicator.HEALING;
	}

	@Override
	public void tintIcon(Image icon) {
		//触发时图标亮，回复量耗尽后逐渐变暗
		float bright = Math.min(1f, 0.45f + 0.55f * (float) healLeft / 4f);
		icon.hardlight(bright, bright, bright);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(Math.max(0, turns));
	}

	@Override
	public String toString() {
		return "余烬恢复";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "余烬正在治疗你的伤痕（剩余 " + Math.max(0, turns) + " 回合，共 " + healLeft + " 点）。";
	}
}