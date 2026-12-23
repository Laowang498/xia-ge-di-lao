/*
 * 巨大化（骑士装甲主动技，充能 70）：
 * 体型变大、临时最大生命提升、攻击距离增加；移动压扁周围敌人；普攻发射光波。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightGiantBuff;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;

public class GiantAbility extends ArmorAbility {

	{
		baseChargeUse = 70f;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {
		float duration = 10f + hero.pointsInTalent(Talent.K_GIANT_DURATION);

		KnightGiantBuff buff = Buff.affect(hero, KnightGiantBuff.class);
		buff.turnsLeft = (int) duration;
		buff.totalTurns = (int) duration;
		buff.applyTalent(hero);
		hero.updateHT(false);

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();
		Invisibility.dispel();
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(3f);
	}

	@Override
	public int icon() {
		return HeroIcon.KNIGHT_GIANT;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.K_GIANT_BODY, Talent.K_GIANT_CRUSH, Talent.K_GIANT_DURATION, Talent.HEROIC_ENERGY};
	}
}
