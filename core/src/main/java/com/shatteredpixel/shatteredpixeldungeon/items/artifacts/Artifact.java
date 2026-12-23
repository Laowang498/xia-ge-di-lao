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

package com.shatteredpixel.shatteredpixeldungeon.items.artifacts;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSubClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.spells.GuidingLight;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindofMisc;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemActiveSkill;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemEffects;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemSlots;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class Artifact extends KindofMisc implements GemSlots.HasGemSlots {

	public static final String AC_GEM_SKILL = "GEM_SKILL";

	private static final String GEM_SLOTS = "gem_slots";
	public final GemSlots gemSlots = new GemSlots();

	@Override
	public GemSlots gemSlots() {
		return gemSlots;
	}

	protected Buff passiveBuff;
	protected Buff activeBuff;

	//level is used internally to track upgrades to artifacts, size/logic varies per artifact.
	//already inherited from item superclass
	//exp is used to count progress towards levels for some artifacts
	protected int exp = 0;
	//levelCap is the artifact's maximum level
	protected int levelCap = 0;

	//the current artifact charge
	protected int charge = 0;
	//the build towards next charge, usually rolls over at 1.
	//better to keep charge as an int and use a separate float than casting.
	protected float partialCharge = 0;
	//the maximum charge, varies per artifact, not all artifacts use this.
	protected int chargeCap = 0;

	//used by some artifacts to keep track of duration of effects or cooldowns to use.
	protected int cooldown = 0;

	@Override
	public boolean doEquip( final Hero hero ) {

		if ((hero.belongings.artifact != null && hero.belongings.artifact.getClass() == this.getClass())
				|| (hero.belongings.misc != null && hero.belongings.misc.getClass() == this.getClass())){

			GLog.w( Messages.get(Artifact.class, "cannot_wear_two") );
			return false;

		} else {

			if (super.doEquip( hero )){

				identify();
				return true;

			} else {

				return false;

			}

		}

	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (isEquipped(hero)) {
			Gem activeGem = GemActiveSkill.getActiveGem(hero);
			if (activeGem != null && gemSlots.gems.contains(activeGem)) {
				actions.add(AC_GEM_SKILL);
			}
		}
		return actions;
	}

	@Override
	public String actionName(String action, Hero hero) {
		if (AC_GEM_SKILL.equals(action)) {
			Gem activeGem = GemActiveSkill.getActiveGem(hero);
			if (activeGem != null && gemSlots.gems.contains(activeGem)) {
				int rem = GemActiveSkill.cooldownRemaining(hero, activeGem);
				return rem > 0 ? activeGem.activeActionName() + " (" + rem + ")" : activeGem.activeActionName();
			}
			return Gem.msg("ac_active", "激活宝石");
		}
		return super.actionName(action, hero);
	}

	@Override
	public void execute(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero, String action) {
		super.execute(hero, action);
		if (AC_GEM_SKILL.equals(action)) {
			GemActiveSkill.triggerActiveGem(hero);
			return;
		}
		if (hero != null && action != null && !AC_EQUIP.equals(action) && !AC_DROP.equals(action)
				&& !AC_THROW.equals(action)){
			com.shatteredpixel.shatteredpixeldungeon.items.trinkets.SuperTrinketHooks.onArtifactUsed(hero);
		}
	}

	public void activate( Char ch ) {
		if (passiveBuff != null){
			if (passiveBuff.target != null) passiveBuff.detach();
			passiveBuff = null;
		}
		passiveBuff = passiveBuff();
		passiveBuff.attachTo(ch);
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		if (super.doUnequip( hero, collect, single )) {

			if (passiveBuff != null) {
				if (passiveBuff.target != null) passiveBuff.detach();
				passiveBuff = null;
			}

			return true;

		} else {

			return false;

		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	/** 传奇天赋「延迟等待」：该神器是否还能再提升 1 个可见等级。 */
	public boolean canUpgradeOneVisibleLevelByTalent() {
		return levelCap > 0 && level() < levelCap;
	}

	/** 传奇天赋「延迟等待」：按可见等级 +1 提升（内部等级按 levelCap 换算并封顶）。 */
	public void upgradeOneVisibleLevelByTalent() {
		if (!canUpgradeOneVisibleLevelByTalent()) return;
		int targetVisible = Math.min(10, visiblyUpgraded() + 1);
		int targetInternal = Math.min(levelCap, Math.round(targetVisible * levelCap / 10f));
		int delta = targetInternal - level();
		//levelCap < 10 的神器无法精确表示 +1 可见等级：至少提升 1 个内部等级
		upgrade(Math.max(1, delta));
		if (level() > levelCap) level(levelCap);
	}

	@Override
	public int visiblyUpgraded() {
		return levelKnown ? Math.round((level()*10)/(float)levelCap): 0;
	}

	@Override
	public int buffedVisiblyUpgraded() {
		return visiblyUpgraded();
	}

	@Override
	public int buffedLvl() {
		//level isn't affected by buffs/debuffs
		return level();
	}

	//transfers upgrades from another artifact, transfer level will equal the displayed level
	public void transferUpgrade(int transferLvl) {
		upgrade(Math.round((transferLvl*levelCap)/10f));
	}

	public void resetForTrinity(int visibleLevel){
		level(Math.round((visibleLevel*levelCap)/10f));
		exp = Integer.MIN_VALUE; //ensures no levelling
		charge = chargeCap;
		cooldown = 0;
	}

	public static void artifactProc(Char target, int artifLevel, int chargesUsed){
		if (Dungeon.hero.subClass == HeroSubClass.PRIEST && target.buff(GuidingLight.Illuminated.class) != null) {
			target.buff(GuidingLight.Illuminated.class).detach();
			target.damage(5+Dungeon.hero.lvl, GuidingLight.INSTANCE);
		}

		if (target.alignment != Char.Alignment.ALLY
				&& Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.SEARING_LIGHT)
				&& Dungeon.hero.buff(Talent.SearingLightCooldown.class) == null){
			Buff.affect(target, GuidingLight.Illuminated.class);
			Buff.affect(Dungeon.hero, Talent.SearingLightCooldown.class, 20f);
		}

		if (target.alignment != Char.Alignment.ALLY
				&& Dungeon.hero.heroClass != HeroClass.CLERIC
				&& Dungeon.hero.hasTalent(Talent.SUNRAY)){
			// 15/25% chance
			if (Random.Int(20) < 1 + 2*Dungeon.hero.pointsInTalent(Talent.SUNRAY)){
				Buff.prolong(target, Blindness.class, 4f);
			}
		}
	}

	@Override
	public String info() {
		String info;
		if (cursed && cursedKnown && !isEquipped( Dungeon.hero )) {
			info = super.info() + "\n\n" + Messages.get(Artifact.class, "curse_known");
			
		} else if (!isIdentified() && cursedKnown && !isEquipped( Dungeon.hero)) {
			info = super.info() + "\n\n" + Messages.get(Artifact.class, "not_cursed");
			
		} else {
			info = super.info();
			
		}

		//词条挑战：鉴定后追加词条行（与武器/护甲/投掷物口径一致）
		String affixLines = affixInfo();
		if (!affixLines.equals("")) info += "\n\n" + affixLines;

		return info;
	}

	@Override
	public String status() {
		
		//if the artifact isn't IDed, or is cursed, don't display anything
		if (!isIdentified() || cursed){
			return null;
		}

		//display the current cooldown
		if (cooldown != 0)
			return Messages.format( "%d", cooldown );

		//display as percent
		if (chargeCap == 100)
			return Messages.format( "%d%%", charge );

		//display as #/#
		if (chargeCap > 0)
			return Messages.format( "%d/%d", charge, chargeCapWithAffix() );

		//if there's no cap -
		//- but there is charge anyway, display that charge
		if (charge != 0)
			return Messages.format( "%d", charge );

		//otherwise, if there's no charge, return null.
		return null;
	}

	@Override
	public Item random() {
		//always +0
		
		//30% chance to be cursed
		//观察者模式设定（2026-10-07）：出现的物品都不带诅咒（掷点照常消耗，保持随机数序列不变）
		float curseRoll = Random.Float();
		if (!SpectatorMode.active && curseRoll < 0.3f) {
			cursed = true;
		}
		gemSlots.initRandom();
		return this;
	}

	@Override
	public int value() {
		int price = 100;
		if (level() > 0)
			price += 20*visiblyUpgraded();
		if (cursed && cursedKnown) {
			price /= 2;
		}
		if (price < 1) {
			price = 1;
		}
		return price;
	}


	protected ArtifactBuff passiveBuff() {
		return null;
	}

	protected ArtifactBuff activeBuff() {return null; }
	
	public void charge(Hero target, float amount){
		//do nothing by default;
	}

	/** 词条"充能上限"加成（该神器自身携带的词条值；未携带为 0）。 */
	public int affixChargeCapBonus(){
		return affixValue(Affix.CHARGE_CAP.id());
	}

	/** 是否"具数上限型"神器（可受"充能上限"词条加成；百分比型 chargeCap==100 与无上限型 chargeCap<=0 均为否）。 */
	public boolean hasNumericChargeCap(){
		return chargeCap > 0 && chargeCap != 100;
	}

	/** 实际充能上限（含词条加成）；百分比型/无上限型原样返回。 */
	public int chargeCapWithAffix(){
		return hasNumericChargeCap() ? chargeCap + affixChargeCapBonus() : chargeCap;
	}

	public class ArtifactBuff extends Buff {

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )) {
				//if we're loading in and the hero has partially spent a turn, delay for 1 turn
				if (target instanceof Hero && Dungeon.hero == null && cooldown() == 0 && target.cooldown() > 0) {
					spend(TICK);
				}
				return true;
			}
			return false;
		}

		public int itemLevel() {
			return level();
		}

		public boolean isCursed() {
			return target.buff(MagicImmune.class) == null && cursed;
		}

		public void charge(Hero target, float amount){
			int cdRed = GemEffects.sapphireCdReduction(Artifact.this);
			if (cdRed != 0 && amount > 0f) {
				amount *= Math.max(0.5f, 1f + cdRed * 0.01f);
			}
			Artifact.this.charge(target, amount);
		}

	}
	
	private static final String EXP = "exp";
	private static final String CHARGE = "charge";
	private static final String PARTIALCHARGE = "partialcharge";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle(bundle);
		bundle.put( EXP , exp );
		bundle.put( CHARGE , charge );
		bundle.put( PARTIALCHARGE , partialCharge );
		if (gemSlots.capacity > 0 || !gemSlots.gems.isEmpty()) {
			Bundle gBundle = new Bundle();
			gemSlots.storeInBundle(gBundle);
			bundle.put(GEM_SLOTS, gBundle);
		}
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle(bundle);
		exp = bundle.getInt( EXP );
		if (chargeCap > 0)  charge = Math.min( chargeCapWithAffix(), bundle.getInt( CHARGE ));
		else                charge = bundle.getInt( CHARGE );
		partialCharge = bundle.getFloat( PARTIALCHARGE );
		if (bundle.contains(GEM_SLOTS)) {
			gemSlots.restoreFromBundle(bundle.getBundle(GEM_SLOTS));
		} else {
			gemSlots.capacity = 0;
			gemSlots.gems.clear();
		}
	}
}
