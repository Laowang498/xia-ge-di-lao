/*
 * 圣骑士之英灵（骑士装甲主动技，充能 70）：
 * 6 回合攻击距离 +3；普攻发射剑刃光波，对路径所有敌人造成百分比伤害并回血。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.knight;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightSpiritBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightOrielFx;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;

public class PaladinSpiritAbility extends ArmorAbility {

	{
		baseChargeUse = 70f;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {
		KnightSpiritBuff buff = Buff.affect(hero, KnightSpiritBuff.class);
		buff.turnsLeft = 15;
		buff.totalTurns = 15;
		buff.applyTalent(hero);
		// 自身光效：释放瞬间金色闪光 + 持续期间的粒子光晕（KnightSpiritBuff.act 每回合追加）
		if (hero.sprite != null && !KnightOrielFx.spiritFlare(hero.sprite)) {
			new com.shatteredpixel.shatteredpixeldungeon.effects.Flare(8, 24)
					.color(0xFFE24A, true).show(hero.sprite, 0.5f);
		}

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();
		Invisibility.dispel();
		hero.sprite.operate(hero.pos);
		hero.spendAndNext(3f);
	}

	@Override
	public int icon() {
		return HeroIcon.KNIGHT_SPIRIT;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.K_SPIRIT_LIGHT, Talent.K_SPIRIT_HEAL, Talent.K_SPIRIT_LEGEND, Talent.HEROIC_ENERGY};
	}
}
