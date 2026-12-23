/*
 * 圣光之盾（骑士装甲主动技，充能 90）：
 * 3 回合免疫物理伤害；更强的光提供失明/魔法免疫/毒免疫与延长；
 * 如沐春光提供每回合治疗；圣光打击提供近战真实伤害。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightHolyShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;

public class HolyShieldAbility extends ArmorAbility {

	{
		baseChargeUse = 90f;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {
		int p = hero.pointsInTalent(Talent.K_HOLY_LIGHT);
		float duration = 3f + (p >= 3 ? 1f : 0f) + (p >= 4 ? 2f : 0f);

		KnightHolyShieldBuff buff = Buff.affect(hero, KnightHolyShieldBuff.class);
		buff.turnsLeft = (int) duration;
		buff.totalTurns = (int) duration;
		buff.applyTalent(hero);

		// 更强的光 +1：失明索敌英雄的敌人 3 回合
		if (p >= 1) {
			for (Char ch : Actor.chars()) {
				if (ch instanceof Mob) {
					Mob m = (Mob) ch;
					if (m.state == m.HUNTING && m.isTargeting(hero)) {
						Buff.affect(ch, Blindness.class, 3f);
					}
				}
			}
		}

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();
		Invisibility.dispel();
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.KNIGHT_HOLY_SHIELD;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.K_HOLY_LIGHT, Talent.K_SPRING, Talent.K_HOLY_STRIKE, Talent.HEROIC_ENERGY};
	}
}
