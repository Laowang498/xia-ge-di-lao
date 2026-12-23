/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 切割出血：血滴子[切割]效果施加的流血buff。
 * - 持续6回合，每回合造成1点真实出血伤害（无视护甲防御）
 * - 图标复用原版 Bleeding 图标（BuffIndicator.BLEEDING）
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class BloodCutBuff extends Buff implements Buff.DOTbuff {

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public static final float DURATION = 6f;
	private static final String LEFT = "left";

	//剩余回合
	private float left = DURATION;

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getFloat(LEFT);
	}

	public float left() {
		return left;
	}

	public void setLeft(float t) {
		left = t;
		//免疫词条下可能拿到未附着的实例（target 为 null），判空兜底避免 NPE
		if (target != null) target.needsIncomingDOTUpdate = true;
	}

	public void extend(float add) {
		left = Math.min(12f, left + add);
	}

	protected int damagePerTurn() {
		return 1;
	}

	public void settleRemainingDamage() {
		com.shatteredpixel.shatteredpixeldungeon.actors.Char victim = target;
		int damage = totalIncomingDMG();
		detach();
		if (damage > 0 && victim.isAlive() && victim.buff(BleedingImmunity.class) == null) {
			victim.damage(damage, this);
			com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onBleedDamageDealt(victim);
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.BLEEDING;
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(Math.round(left));
	}

	@Override
	public boolean act() {
		if (target.isAlive()) {
			if (left > 0){
				//每回合1点收割伤害（走真实伤害路径，不受护甲减免，不可免疫）
				if (target.buff(BleedingImmunity.class) == null) {
					target.damage(damagePerTurn(), this);
					//血色之盾：每次有敌人受到流血伤害，狂热信徒获得护盾
					com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.onBleedDamageDealt( target );
				}
				left--;
			}
			if (left <= 0) {
				detach();
			} else {
				spend(TICK);
				target.needsIncomingDOTUpdate = true;
			}
		} else {
			detach();
		}
		return true;
	}

	@Override
	public int totalIncomingDMG() {
		return Math.round(left) * damagePerTurn();
	}

	//无血者免疫标记：仅狂热信徒通过天赋获得
	public static class BleedingImmunity extends Buff {
	}

	@Override
	public void detach() {
		if (target != null) target.needsIncomingDOTUpdate = true;
		super.detach();
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", Math.round(left));
	}
}
