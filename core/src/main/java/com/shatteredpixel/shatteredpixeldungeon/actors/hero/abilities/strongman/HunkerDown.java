/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 大力士装甲主动技【挺住】：
 * 获得挺住buff 3回合，期间血量最低为 1，充能消耗 50。
 * 专属天赋：苦痛忍耐 / 苦痛反击 / 忍耐增幅
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.strongman;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HunkerDownBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PainEndurance;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.SmMaxLifeTracker;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.ArmorAbility;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.ui.HeroIcon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
public class HunkerDown extends ArmorAbility {

	{
		baseChargeUse = 50f;
	}

	@Override
	protected void activate(Armor armor, Hero hero, Integer target) {

		armor.charge -= chargeUse(hero);
		Item.updateQuickslot();

		//基础时长 3 回合 + 忍耐增幅延迟
		float duration = 3f;
		if (hero.hasTalent(Talent.SM_ENDURANCE_UP)){
			duration += hero.pointsInTalent(Talent.SM_ENDURANCE_UP);
		}

		//忍耐增幅：永久提升最大生命（仅在没有正在持续的挺住时累加，避免重复）
		//同一层最多提升 CAP_PER_FLOOR 点，add() 返回实际提升值（上下楼不重置额度）
		if (hero.hasTalent(Talent.SM_ENDURANCE_UP) && hero.buff(HunkerDownBuff.class) == null){
			SmMaxLifeTracker mlt = Buff.affect(hero, SmMaxLifeTracker.class);
			if (mlt.add( 1 + hero.pointsInTalent(Talent.SM_ENDURANCE_UP) ) > 0){
				hero.updateHT(true);
			}
		}

		Buff.affect(hero, HunkerDownBuff.class, duration);

		//苦痛忍耐：若旧挺住刚结束，新的挺住重新开始存储（重置窗口）
		PainEndurance pe = hero.buff(PainEndurance.class);
		if (pe != null){
			pe.windowTurns = -1;
		}

		// For Sunrise, the existing buff is the clock for the held pose; no extra action callback.
		if (!(hero.sprite instanceof HeroSprite) || !((HeroSprite) hero.sprite).startSunriseHunker())
			hero.sprite.operate(hero.pos);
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
		return new Talent[]{Talent.SM_PAIN_ENDURANCE, Talent.SM_COUNTER, Talent.SM_ENDURANCE_UP, Talent.HEROIC_ENERGY};
	}
}