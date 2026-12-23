/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 爪裂流血：利爪撕裂者（恶魔撕裂者变种）命中「无防御」目标时施加。
 * - 4 回合内总计造成该次攻击伤害 50% 的伤害（每回合均摊，无视护甲）
 * - 重复施加：每回合伤害与剩余回合数**分别相加**（"伤害和时间可相加"）
 * - 图标复用原版 Bleeding 图标
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class RipperBleed extends Buff implements Buff.DOTbuff {

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/** 单次施加的持续回合数。 */
	public static final float DURATION = 4f;
	/** 总流血伤害占该次攻击伤害的比例。 */
	public static final float TOTAL_PCT = 0.5f;

	private static final String PER_TURN = "per_turn";
	private static final String LEFT = "left";

	//每回合伤害（未取整，逐回合四舍五入）
	private float perTurn = 0f;
	//剩余回合
	private float left = 0f;

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(PER_TURN, perTurn);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		perTurn = bundle.getFloat(PER_TURN);
		left = bundle.getFloat(LEFT);
	}

	/**
	 * 施加一次爪裂。
	 * @param attackDamage 该次攻击造成的伤害；总流血 = attackDamage × 50%，4 回合内逐回合扣除。
	 */
	public void add(float attackDamage) {
		if (attackDamage <= 0f) return;
		perTurn += attackDamage * TOTAL_PCT / DURATION;
		left += chessDuration(target, DURATION);
		if (target != null) target.needsIncomingDOTUpdate = true;
	}

	public float perTurn() {
		return perTurn;
	}

	public float left() {
		return left;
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
			int dmg = Math.round(perTurn);
			if (dmg > 0) {
				target.damage(dmg, this);
			}
			left--;
			if (left <= 0 || !target.isAlive()) {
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
	public void detach() {
		if (target != null) target.needsIncomingDOTUpdate = true;
		super.detach();
	}

	@Override
	public int totalIncomingDMG() {
		return Math.round(perTurn * left);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", Math.round(perTurn), Math.round(left));
	}
}
