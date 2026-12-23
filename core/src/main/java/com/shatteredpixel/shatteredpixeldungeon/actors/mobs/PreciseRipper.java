/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 精准撕裂者：利爪撕裂者的稀有变种（恶魔血巢生成利爪撕裂者时 7% 替换）。
 * 数值：生命 120（+60）/ 攻击 12~20 / 攻速 3 / 移速 2，其余继承利爪撕裂者（含爪裂流血）。
 * 2026-11-06 玩家口径：血量上限 +20（100 → 120）；落地闪避改为 1000%（防御值 ×11），持续 2 回合。
 * 特性（均以「1 回合」为窗口，窗口结束层数清零）：
 * - 本回合内每次攻击未命中，下次攻击 +20% 精准（可叠加）
 * - 本回合内每次攻击命中，后续攻击 +20% 破甲（按比例无视目标防御，可叠加）
 * - 每次攻击命中额外附带目标 5% 当前生命值的物理伤害（计入本次攻击，参与护甲减免与格挡）
 * - 跳跃落地后获得 1000% 闪避（防御值 ×11），持续 2 回合
 * 表现：周身散发白色粒子。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.shatteredpixel.shatteredpixeldungeon.sprites.RipperAuraSprite;

public class PreciseRipper extends ClawRipper {

	/** 每层精准/破甲的加成比例。 */
	public static final float STACK_BONUS = 0.2f;

	{
		spriteClass = RipperAuraSprite.Precise.class;

		HP = HT = 120;
	}

	//本回合窗口内累积的层数（窗口由 StanceWindow 计时，到期清零）
	private int accuracyStacks = 0;
	private int pierceStacks = 0;

	/** 一次攻击判定结束（由 Char.attack 命中/未命中两条分支调用）。 */
	public void onAttackResolved( boolean hit ){
		if (hit) {
			pierceStacks++;
		} else {
			accuracyStacks++;
		}
		if (buff(StanceWindow.class) == null) {
			//只在窗口不存在时开启，不因后续层数延长——"1 回合内"口径
			Buff.prolong(this, StanceWindow.class, 1f);
		}
	}

	/** 本次攻击应无视的目标防御比例（0~1，由 Char.attack 在护甲结算时按比例削减 DR）。 */
	public float armorBreakPct(){
		return Math.min(1f, STACK_BONUS * pierceStacks);
	}

	private void clearStance(){
		accuracyStacks = 0;
		pierceStacks = 0;
	}

	@Override
	public int attackSkill( Char target ) {
		return Math.round( super.attackSkill( target ) * (1f + STACK_BONUS * accuracyStacks) );
	}

	@Override
	public int defenseSkill( Char enemy ) {
		int def = super.defenseSkill( enemy );
		return buff( LeapDodge.class ) != null ? def * 11 : def;
	}

	@Override
	protected void onLeapLanded(){
		Buff.prolong(this, LeapDodge.class, 2f);
	}

	/** 精准/破甲窗口：1 回合后到期即清零层数。 */
	public static class StanceWindow extends FlavourBuff {
		@Override
		public boolean act() {
			if (target instanceof PreciseRipper) {
				((PreciseRipper) target).clearStance();
			}
			return super.act();
		}
	}

	/** 跳跃落地后的 2 回合 1000% 闪避（防御值 ×11）。 */
	public static class LeapDodge extends FlavourBuff {
	}
}
