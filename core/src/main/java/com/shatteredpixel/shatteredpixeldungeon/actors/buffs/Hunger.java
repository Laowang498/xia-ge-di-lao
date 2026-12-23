/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalent;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.LegendTalentFuncs;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.exotic.ScrollOfChallenge;
import com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SaltCube;
import com.shatteredpixel.shatteredpixeldungeon.journal.Document;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class Hunger extends Buff implements Hero.Doom {

	public static final float HUNGRY	= 300f;
	public static final float STARVING	= 450f;

	private float level;
	private float partialDamage;

	private static final String LEVEL			= "level";
	private static final String PARTIALDAMAGE 	= "partialDamage";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put( LEVEL, level );
		bundle.put( PARTIALDAMAGE, partialDamage );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		level = bundle.getFloat( LEVEL );
		partialDamage = bundle.getFloat(PARTIALDAMAGE);
	}

	@Override
	public boolean act() {

		if (Dungeon.level.locked
				|| target.buff(WellFed.class) != null
				|| SPDSettings.intro()
				|| target.buff(ScrollOfChallenge.ChallengeArena.class) != null){
			spend(TICK);
			return true;
		}

		if (target.isAlive() && target instanceof Hero) {

			Hero hero = (Hero)target;

			if (isStarving()) {

				//娱乐挑战「董卓地牢」（2026-11-21 玩家口径）：饥饿基础伤害改为 5% 最大生命值
				if (com.shatteredpixel.shatteredpixeldungeon.Challenges.funEnabled(
						com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_DONGZHUO)){
					target.damage( Math.max( 1, Math.round( target.HT * 0.05f ) ) + com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.hungerBonus(target), this );
					partialDamage = 0;
					LegendTalentFuncs.onStarvationDamage( hero );
				} else {
					partialDamage += target.HT/1000f;

					if (partialDamage > 1){
						target.damage( (int)partialDamage, this);
						partialDamage -= (int)partialDamage;
						//饥饿伤害打断微型帐篷计数
						LegendTalentFuncs.onStarvationDamage( hero );
					}
				}

			} else {

				float hungerDelay = 1f;
				//娱乐挑战「董卓地牢」：饥饿速度 +15%（饥饿积累速率 ×1.15）
				if (com.shatteredpixel.shatteredpixeldungeon.Challenges.funEnabled(
						com.shatteredpixel.shatteredpixeldungeon.Challenges.FUN_DONGZHUO)){
					hungerDelay /= 1.15f;
				}
				if (target.buff(Shadows.class) != null){
					hungerDelay *= 1.5f;
				}
				hungerDelay /= SaltCube.hungerGainMultiplier();

				//词条挑战：饥饿速率降低（仅神器可刷）
				hungerDelay /= com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.hungerSlowMultiplier();

				//水流护甲（2026-11-03）：常驻饥饿速度减缓 5%+5%/级（至多 25%），不要求在水上；
				//口径同强壮天赋：/(1+减缓) —— 减缓 25% 即饥饿积累速度降为 1/1.25
				if (hero.belongings != null && hero.belongings.armor() instanceof com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor){
					int slowPct = com.shatteredpixel.shatteredpixeldungeon.items.armor.WaterFlowArmor
							.hungerSlowPct( hero.belongings.armor().buffedLvl() );
					if (slowPct > 0){
						hungerDelay /= 1f + slowPct / 100f;
					}
				}

				// 强壮：大力士饥饿速率+30%/+50%（蜕变秘卷：其他职业获得该天赋后同样放行）
				if (hero.isClassOrMeta( HeroClass.STRONGMAN )
						&& hero.hasTalent(Talent.SM_STRONG)){
					float strongMult = hero.pointsInTalent(Talent.SM_STRONG) == 1 ? 0.30f : 0.50f;
					hungerDelay /= 1f + strongMult;
				}

				float newLevel = level + (1f/hungerDelay);
				if (newLevel >= STARVING) {

					GLog.n( Messages.get(this, "onstarving") );
					hero.damage( 1 + com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.hungerBonus(target), this );
					//饥饿伤害打断微型帐篷计数
					LegendTalentFuncs.onStarvationDamage( hero );

					hero.interrupt();
					newLevel = STARVING;

				} else if (newLevel >= HUNGRY && level < HUNGRY) {

					GLog.w( Messages.get(this, "onhungry") );

					if (!Document.ADVENTURERS_GUIDE.isPageRead(Document.GUIDE_FOOD)){
						GameScene.flashForDocument(Document.ADVENTURERS_GUIDE, Document.GUIDE_FOOD);
					}

				}
				level = newLevel;

			}
			
			spend( TICK );

		} else {

			diactivate();

		}

		return true;
	}

	/** Encounter effect: empty the visible hunger meter at once, without retroactive tick damage. */
	public void forceStarvation() {
		level = STARVING;
		partialDamage = 0;
	}

	public void satisfy( float energy ) {
		affectHunger( energy, false );
	}

	/** 返回本次恢复中超过「完全饱食」的过量值（用于超级饰品·贪婪刀叉净化效果）。 */
	public float satisfyWithExcess( float energy ) {
		float excess = Math.max( 0f, energy - Math.max( 0f, level ) );
		affectHunger( energy, false );
		return excess;
	}

	public void affectHunger(float energy ){
		affectHunger( energy, false );
	}

	public void affectHunger(float energy, boolean overrideLimits ) {

		if (energy < 0 && target.buff(WellFed.class) != null){
			target.buff(WellFed.class).left += energy;
			BuffIndicator.refreshHero();
			return;
		}

		float oldLevel = level;

		level -= energy;
		if (level < 0 && !overrideLimits) {
			level = 0;
		} else if (level > STARVING) {
			float excess = level - STARVING;
			level = STARVING;
			partialDamage += excess * (target.HT/1000f);
			if (partialDamage > 1f){
				target.damage( (int)partialDamage + com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DoorWeaver.hungerBonus(target), this );
				partialDamage -= (int)partialDamage;
			}
		}

		if (oldLevel < HUNGRY && level >= HUNGRY){
			GLog.w( Messages.get(this, "onhungry") );
		} else if (oldLevel < STARVING && level >= STARVING){
			GLog.n( Messages.get(this, "onstarving") );
			target.damage( 1, this );
		}

		//传奇天赋：美食家（恢复饥饿度时累积，满 800 后下次攻击命中触发加成）
		if (energy > 0 && Dungeon.hasLegendTalent(LegendTalent.GOURMET)){
			Buff.affect(target, GourmetHungerCharge.class).gain(energy);
		}

		BuffIndicator.refreshHero();
	}

	public boolean isStarving() {
		return level >= STARVING;
	}

	/** 是否处于饥饿状态（饥饿或极度饥饿，即饥饿度达到 HUNGRY 阈值）。 */
	public boolean isHungry() {
		return level >= HUNGRY;
	}

	public int hunger() {
		return (int)Math.ceil(level);
	}

	@Override
	public int icon() {
		if (level < HUNGRY) {
			return BuffIndicator.NONE;
		} else if (level < STARVING) {
			return BuffIndicator.HUNGER;
		} else {
			return BuffIndicator.STARVATION;
		}
	}

	@Override
	public String name() {
		if (level < STARVING) {
			return Messages.get(this, "hungry");
		} else {
			return Messages.get(this, "starving");
		}
	}

	@Override
	public String desc() {
		String result;
		if (level < STARVING) {
			result = Messages.get(this, "desc_intro_hungry");
		} else {
			result = Messages.get(this, "desc_intro_starving");
		}

		result += Messages.get(this, "desc");

		return result;
	}

	@Override
	public void onDeath() {

		Badges.validateDeathFromHunger();

		Dungeon.fail( this );
		GLog.n( Messages.get(this, "ondeath") );
	}
}
