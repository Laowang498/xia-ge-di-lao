/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 黑暗笼罩的诅咒衰弱：
 * 目标单位最大生命值 -10%（黑暗笼罩期间持续，由 DarkVeilBuff 每回合刷新）；
 * 衰弱结束(脱离诅咒/黑暗笼罩结束)时恢复被扣除的生命上限。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

public class DarkVeilMalady extends Buff {

	private int penalty = 0;
	private float left = 1f;

	//刷新剩余回合（由 DarkVeilBuff 每回合调用）
	public void refresh(){
		left = 1f;
	}

	{
		type = buffType.NEGATIVE;
	}

	//重新计算并应用生命上限惩罚
	public void reapply(){
		if (target == null) return;
		if (penalty > 0){
			target.HT += penalty; //先还原
			penalty = 0;
		}
		penalty = (int)Math.ceil(target.HT * 0.1f);
		target.HT -= penalty;
		if (target.HP > target.HT){
			target.HP = target.HT;
		}
	}

	@Override
	public void detach() {
		if (target != null && penalty > 0){
			target.HT += penalty;
			penalty = 0;
		}
		super.detach();
	}

	@Override
	public boolean act() {
		left -= TICK;
		if (left <= 0){
			detach(); //未被 DarkVeilBuff 续期则移除并恢复生命上限
			return true;
		}
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.CORRUPT;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.3f, 0.1f, 0.5f);
	}

	@Override
	public String toString() {
		return "黑暗疫病";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", penalty);
	}

	private static final String PENALTY = "penalty";
	private static final String LEFT = "left";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(PENALTY, penalty);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		penalty = bundle.getInt(PENALTY);
		left = bundle.getFloat(LEFT);
		//读档后重新应用惩罚
		if (target != null && penalty > 0){
			target.HT -= penalty;
			if (target.HP > target.HT) target.HP = target.HT;
		}
	}
}