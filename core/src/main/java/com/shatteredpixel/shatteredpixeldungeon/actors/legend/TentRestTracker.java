/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom legend talent buff (batch 11: 微型帐篷).
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 微型帐篷：原地连续跳过回合的计数追踪（仅第 2 层天赋）。
 * - 每次等待/休息回合计数 +1（Hero.rest 与 Hero.act 的 resting 分支调用 onRestTurn）
 * - 移动（位置变化，含瞬移）或受到单位伤害时计数清零
 * - 饥饿状态下无法休整（计数暂停）；极度饥饿的饥饿伤害会清零计数
 * - 连续计满 {@link #REQUIRED_TURNS} 回合后恢复所有生命值
 */
public class TentRestTracker extends Buff {

	/** 需要的连续原地跳过回合数。 */
	public static final int REQUIRED_TURNS = 200;

	{
		revivePersists = true;
	}

	/** 当前连续原地跳过回合数。 */
	private int restTurns = 0;
	/** 上次记录的位置（用于检测移动，-1 = 尚未初始化）。 */
	private int lastPos = -1;

	@Override
	public boolean act() {
		//每回合兜底检查位置变化（覆盖瞬移等不走 Char.move 的位移）
		if (target != null) {
			if (lastPos < 0) {
				lastPos = target.pos;
			} else if (target.pos != lastPos) {
				reset();
			}
		}
		spend(TICK);
		return true;
	}

	/** 休息/等待 1 回合：计数 +1；计满触发回满血（濒死反击护盾拦截时推迟）。
	 *  饥饿状态下无法休整：计数暂停累积（不清零，极度饥饿的饥饿伤害另行清零）。 */
	public void onRestTurn() {
		if (target == null) return;
		//位置变化：从当前位置重新计数（双重保险，act() 为主检）
		if (lastPos >= 0 && target.pos != lastPos) {
			restTurns = 0;
		}
		lastPos = target.pos;

		//饥饿状态（含极度饥饿）下帐篷休整无法进行，本回合不计入
		Hunger hunger = target.buff( Hunger.class );
		if (hunger != null && hunger.isHungry()){
			BuffIndicator.refreshHero();
			return;
		}

		restTurns++;

		if (restTurns >= REQUIRED_TURNS) {
			Hero hero = (target instanceof Hero) ? (Hero) target : null;
			if (hero != null && !LegendTalentFuncs.tryTentFullHeal(hero)) {
				//护盾拦截治疗：保持计满状态，等护盾消失后的休息回合再试
				restTurns = REQUIRED_TURNS;
				return;
			}
			restTurns = 0;
		}
		BuffIndicator.refreshHero();
	}

	/** 受到伤害（实际掉血）：计数清零。 */
	public void onDamaged() {
		if (restTurns > 0) {
			reset();
		}
	}

	private void reset() {
		restTurns = 0;
		if (target != null) lastPos = target.pos;
		BuffIndicator.refreshHero();
	}

	public int restTurns() {
		return restTurns;
	}

	@Override
	public int icon() {
		return BuffIndicator.MINI_TENT;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.9f, 0.7f, 0.35f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(restTurns);
	}

	@Override
	public String toString() {
		return "帐篷休整";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "原地连续跳过回合 " + restTurns + "/" + REQUIRED_TURNS + "。\n" +
				"移动或受到伤害会重置计数；饥饿时无法休整，饥饿伤害会打断休整；计满后恢复所有生命值。";
	}

	private static final String REST_TURNS = "rest_turns";
	private static final String LAST_POS   = "last_pos";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(REST_TURNS, restTurns);
		bundle.put(LAST_POS, lastPos);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		restTurns = bundle.contains(REST_TURNS) ? bundle.getInt(REST_TURNS) : 0;
		lastPos = bundle.contains(LAST_POS) ? bundle.getInt(LAST_POS) : -1;
	}
}