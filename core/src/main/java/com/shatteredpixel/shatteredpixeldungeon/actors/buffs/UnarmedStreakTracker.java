/*
 * 虾哥地牢 · 连续空手回合追踪（2026-11-20）
 *
 * 用途：空手专属词条（79~81）的刷新概率随空手持续时间提升。
 * - 主手/副手均无武器时每回合 +1；
 * - 任一武器装备后立即清零；
 * - 跨楼层保留，进入存档。
 *
 * 刷新加成：每连续空手 10 回合 +1 个百分点，最多 +8（80 回合达到 0.08）。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.KarateSpiritTracker;
import com.watabou.utils.Bundle;

public class UnarmedStreakTracker extends Buff {

	public int unarmedTurns = 0;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		if (!(target instanceof Hero)) {
			detach();
			return true;
		}
		Hero hero = (Hero) target;
		if (KarateSpiritTracker.hasWeapon(hero)) {
			unarmedTurns = 0;
		} else {
			unarmedTurns++;
		}
		spend(TICK);
		return true;
	}

	/** 确保状态存在（Hero.act 每回合调用）。 */
	public static void ensure(Hero hero) {
		if (hero != null) {
			Buff.affect(hero, UnarmedStreakTracker.class);
		}
	}

	/** 当前连续空手回合数（没有状态返回 0）。 */
	public static int turns() {
		Hero hero = Dungeon.hero;
		UnarmedStreakTracker t = hero == null ? null : hero.buff(UnarmedStreakTracker.class);
		return t == null ? 0 : t.unarmedTurns;
	}

	/** 词条刷新保留概率加成：0~0.08（每 10 回合 +1 个百分点）。 */
	public static float refreshBonus() {
		return Math.min(8, turns() / 10) * 0.01f;
	}

	/** 装备武器时立即清零。 */
	public static void reset(Hero hero) {
		UnarmedStreakTracker t = hero == null ? null : hero.buff(UnarmedStreakTracker.class);
		if (t != null) {
			t.unarmedTurns = 0;
		}
	}

	private static final String TURNS = "unarmed_streak_turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, unarmedTurns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		unarmedTurns = bundle.contains(TURNS) ? bundle.getInt(TURNS) : 0;
	}
}
