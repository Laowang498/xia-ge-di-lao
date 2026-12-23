/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「露珠飞弹」：命中后的 3 回合魔法持续伤害。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

/**
 * 露珠飞弹：每回合 8 点魔法伤害，持续 3 回合。
 * 8 点先吃治疗增幅（艾黎/回归基本功），再乘法术增幅；珠光护手暴击由
 * {@link LegendTalentFuncs#onLegendDamageHook} 的魔法通道结算。
 */
public class DewMissileDOT extends Buff {

	/** 基础每回合伤害。 */
	public static final int BASE_DAMAGE = 8;
	/** 持续回合数。 */
	public static final int DURATION = 3;

	private int turns = DURATION;

	{
		type = buffType.NEGATIVE;
	}

	/** 重复命中：刷新持续时间。 */
	public void refresh() {
		turns = DURATION;
	}

	@Override
	public boolean act() {
		if (!target.isAlive()) {
			detach();
			return true;
		}

		Hero hero = Dungeon.hero;
		int dmg = (hero != null) ? LegendTalentFuncs.ampHeal(hero, BASE_DAMAGE) : BASE_DAMAGE;
		dmg = Math.round(dmg * AffixStats.magicMultiplier());
		if (dmg > 0) {
			target.damage(dmg, new LegendTalentFuncs.LegendMagic());
		}

		turns--;
		if (turns <= 0 || !target.isAlive()) {
			detach();
			return true;
		}

		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.OOZE;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.45f, 0.85f, 1f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString(turns);
	}

	@Override
	public String toString() {
		return "露珠飞弹";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "露珠飞弹的魔法侵蚀：每回合受到魔法伤害，剩余 " + turns + " 回合。";
	}

	private static final String TURNS = "turns";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TURNS, turns);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		turns = bundle.contains(TURNS) ? bundle.getInt(TURNS) : DURATION;
	}
}
