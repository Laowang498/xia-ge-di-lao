/*
 * 虾哥地牢 —— 蛇王「困惑之眼」状态（2026-10-25）
 *
 * 口径（用户批复）：
 *  - 每次攻击后，目标的攻速在 40%~150% 之间强制随机；
 *  - 该值是强制值：例如原本 1000% 攻速的目标，也会被压到 40%~150%；
 *  - 效果结束后恢复正常。
 *
 * 实现：
 *  - 状态保存一个 factor（0.4~1.5）；攻击延迟 = 1f / factor（以标准 100% 攻速为基准）；
 *  - Char.attack 每次结算后调用 onAttack 重掷 factor，下一次攻击起生效；
 *  - Hero.attackDelay / Mob.doAttack / Mob.onAttackComplete 读取 forcedDelay 覆盖其它攻速加成。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class ConfusionEye extends Buff {

	private static final String FACTOR = "factor";
	private static final String LEFT = "left";

	/** 攻速倍率（0.4~1.5）。 */
	private float factor = 1f;
	/** 剩余回合。 */
	private int left = 0;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/** 施加/刷新困惑之眼（turns 回合；重复施加取较长时长并立即重掷）。 */
	public static ConfusionEye apply(Char target, int turns) {
		if (target == null || turns <= 0) return null;
		ConfusionEye b = target.buff(ConfusionEye.class);
		if (b == null) {
			b = Buff.affect(target, ConfusionEye.class);
		}
		if (b == null) return null;	//免疫/被抵抗时不施加
		b.left = Math.max(b.left, turns);
		b.reroll();
		return b;
	}

	/** 当前是否处于困惑之眼状态（供攻速覆盖判定）。 */
	public static boolean active(Char ch) {
		return ch != null && ch.buff(ConfusionEye.class) != null;
	}

	/** 攻速强制覆盖：返回以 100% 为基准的攻击延迟（1/factor）。 */
	public static float forcedDelay(Char ch, float fallback) {
		ConfusionEye b = ch == null ? null : ch.buff(ConfusionEye.class);
		if (b == null) return fallback;
		return 1f / Math.max(0.4f, Math.min(1.5f, b.factor));
	}

	/** 每次攻击结算后重掷攻速（下一次攻击起生效）。 */
	public static void onAttack(Char ch) {
		ConfusionEye b = ch == null ? null : ch.buff(ConfusionEye.class);
		if (b != null) b.reroll();
	}

	private void reroll() {
		factor = Random.Float(0.4f, 1.5f);
	}

	@Override
	public boolean act() {
		left--;
		if (left <= 0) {
			detach();
			return true;
		}
		spend(Actor.TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.VERTIGO;
	}

	@Override
	public String name() {
		return "困惑之眼";
	}

	@Override
	public String desc() {
		return "每次攻击后攻速强制在 40%~150% 之间随机；效果结束后恢复正常。";
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(FACTOR, factor);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		factor = bundle.getFloat(FACTOR);
		left = bundle.getInt(LEFT);
	}
}
