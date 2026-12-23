/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵术士装甲主动技【黑暗笼罩】：
 * 获得 DarkVeilBuff 持续 10 回合。期间：
 * - 全场单位每回合 +1 层诅咒；
 * - 被施加(除诅咒外)负面效果的单位额外 +3 层诅咒；
 * - 带诅咒的单位最大生命值 -10%。
 * 专属天赋：黑暗追踪粒子 / 真实黑暗 / 暗影传送（效果见 DarkVeilBuff / ShadowStep）。
 * 充能消耗 80。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.necromancer;

import com.shatteredpixel.shatteredpixeldungeon.effects.LittleSkullFx;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DarkVeilBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class DarkVeil extends ArmorAbility {

	{
		baseChargeUse = 80f;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		DarkVeilBuff veil = Buff.affect(hero, DarkVeilBuff.class);
		veil.setLeft(DarkVeilBuff.DURATION);

		hero.sprite.operate(hero.pos);
		if (LittleSkullFx.enabled(hero)) veil.markLittleSkullActivation();
		else hero.sprite.centerEmitter().burst(com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle.CURSE, 12);
		GLog.p( Messages.get(this, "active") );

		Invisibility.dispel();
		hero.spendAndNext(Actor.TICK);
	}

	@Override
	public int icon() {
		return HeroIcon.ENDURE;
	}

	@Override
	public Talent[] talents() {
		return new Talent[]{Talent.NC_VEIL_ORB, Talent.NC_VEIL_DARKNESS, Talent.NC_VEIL_BLINK, Talent.HEROIC_ENERGY};
	}
}