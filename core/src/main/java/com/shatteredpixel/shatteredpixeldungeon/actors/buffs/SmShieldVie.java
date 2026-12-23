/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士装甲主动技的定时衰减护盾：
 *  <b>英雄登场</b>：护盾存在 turnsLeft 回合后一次性清空（falloff<=0 表示到期即清）。
 *  <b>绷带拳</b>  ：turnsLeft 回合后每回合衰减 falloff 点，直至归零消失。
 *  继承 ShieldBuff，可正常吸收伤害。主要用于好感表现/命中叠加，到期自动消失。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class SmShieldVie extends ShieldBuff {

	{
		type = buffType.POSITIVE;
	}

	//到期前剩余回合
	public int turnsLeft = -1;
	//到期后的每回合衰减量；<=0 表示到期即一次性清空
	public int falloff = 0;

	//设置护盾值与持续回合（hero entry）
	public void grantShield(int amt, int turns){
		setShield(amt);
		turnsLeft = turns;
		falloff = 0;
	}

	//叠加护盾，并设置/维持衰减语义（bandage：先是 turns 回合静默，之后每回合衰减 falloff）
	public void stackShield(int amt, int turns, int falloffPerTurn){
		incShield(amt);
		if (turnsLeft <= 0) turnsLeft = turns;
		this.falloff = falloffPerTurn;
	}

	@Override
	public boolean act() {
		if (turnsLeft > 0){
			turnsLeft--;
			if (turnsLeft <= 0){
				if (falloff <= 0){
					//到期即清空护盾
					decShield(shielding());
				} else {
					//进入每回合衰减
				}
			}
		} else {
			if (falloff > 0 && shielding() > 0){
				decShield(falloff);
			}
		}

		if (shielding() <= 0){
			detach();
		} else {
			spend(TICK);
		}
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.ARMOR;
	}

	@Override
	public void tintIcon(com.watabou.noosa.Image icon) {
		icon.hardlight(0.4f, 0.9f, 1f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(shielding());
	}

	@Override
	public String toString() {
		return "护盾";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "可吸收 " + shielding() + " 点伤害" + (turnsLeft > 0 ? "，剩余 " + turnsLeft + " 回合" : "。");
	}

	private static final String TURNS  = "turns";
	private static final String FALLOFF = "falloff";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, turnsLeft);
		bundle.put(FALLOFF, falloff);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turnsLeft = bundle.getInt(TURNS);
		falloff = bundle.getInt(FALLOFF);
	}
}