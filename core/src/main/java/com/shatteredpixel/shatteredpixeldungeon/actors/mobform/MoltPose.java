/*
 * 虾哥地牢 —— 蛇王「蜕皮」禁锢状态（2026-10-25）
 *
 * 口径（用户批复）：
 *  - 施放后立刻 +1 级；
 *  - 原地无法进行任何操作 40/35 回合（不能移动/攻击/施法/用物品，但仍可被攻击）；
 *  - 期间防御值（DR）= 0；
 *  - 不受伤害打断（与 Paralysis 不同：Paralysis 受击会概率解除，这里不解除）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class MoltPose extends Buff {

	private static final String LEFT = "left";

	private int left = 0;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	/** 施加/刷新蜕皮禁锢（turns 回合）。 */
	public static void apply(Hero hero, int turns) {
		if (hero == null || turns <= 0) return;
		MoltPose b = hero.buff(MoltPose.class);
		if (b == null) {
			b = Buff.affect(hero, MoltPose.class);
		}
		if (b == null) return;
		b.left = Math.max(b.left, turns);
	}

	/** 当前是否处于蜕皮禁锢（DR=0 判定）。 */
	public static boolean active(Hero hero) {
		return hero != null && hero.buff(MoltPose.class) != null;
	}

	@Override
	public boolean attachTo(com.shatteredpixel.shatteredpixeldungeon.actors.Char target) {
		if (super.attachTo(target)) {
			target.paralysed++;
			return true;
		}
		return false;
	}

	@Override
	public void detach() {
		super.detach();
		if (target != null && target.paralysed > 0) {
			target.paralysed--;
		}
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
		return BuffIndicator.PARALYSIS;
	}

	@Override
	public String name() {
		return "蜕皮";
	}

	@Override
	public String desc() {
		return "原地无法进行任何操作，期间防御值为 0。";
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LEFT, left);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		left = bundle.getInt(LEFT);
	}
}
