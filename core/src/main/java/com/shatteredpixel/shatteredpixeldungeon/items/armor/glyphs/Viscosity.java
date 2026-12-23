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

package com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs;

import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor.Glyph;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite.Glowing;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

public class Viscosity extends Glyph {
	
	private static ItemSprite.Glowing PURPLE = new ItemSprite.Glowing( 0x8844CC );
	
	@Override
	public int proc( Armor armor, Char attacker, Char defender, int damage ) {

		//we use a tracker so that this glyph can apply after armor
		Buff.affect(defender, ViscosityTracker.class).level = armor.buffedLvl();

		return damage;
		
	}

	@Override
	public Glowing glowing() {
		return PURPLE;
	}

	public static class ViscosityTracker extends Buff {

		{
			actPriority = Actor.VFX_PRIO;
		}

		private int level = 0;

		public int deferDamage(int dmg){
			//account for icon stomach (just skip the glyph)
			if (target.buff(Talent.WarriorFoodImmunity.class) != null){
				return dmg;
			}

			int level = Math.max( 0, this.level );

			float percent = (level+1)/(float)(level+6);
			percent *= genericProcChanceMultiplier(target);

			int amount;
			if (percent > 1f){
				dmg = Math.round(dmg / percent);
				amount = dmg;
			} else {
				amount = (int)Math.ceil(dmg * percent);
			}

			if (amount > 0){
				DeferedDamage deferred = Buff.affect( target, DeferedDamage.class );
				deferred.extend( amount );

				target.sprite.showStatus( CharSprite.WARNING, Messages.get(Viscosity.class, "deferred", amount) );
			}

			return dmg - amount;
		}

		@Override
		public boolean act() {
			detach();
			return true;
		}
	};
	
	/** Opt-in for a pool filled after mitigation rather than before normal damage processing. */
	public interface SettledDamageTarget {
		void settleDamage(DeferedDamage source, int amount, int physical, int magic);
	}

	public static class DeferedDamage extends Buff implements Buff.DOTbuff {
		
		{
			type = buffType.NEGATIVE;
		}
		
		protected int damage = 0;
		// Subtotals of damage, never extra damage. Legacy/unknown, true and DOT damage
		// stay in the untyped remainder and cannot grant physical recovery.
		private int physical;
		private int magic;
		
		private static final String DAMAGE	= "damage";
		
		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( DAMAGE, damage );
			if (physical > 0) bundle.put("settled_physical", physical);
			if (magic > 0) bundle.put("settled_magic", magic);
			
		}
		
		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			damage = bundle.getInt( DAMAGE );
			physical = Math.max(0, Math.min(damage, bundle.getInt("settled_physical")));
			magic = Math.max(0, Math.min(damage - physical, bundle.getInt("settled_magic")));
		}
		
		public void extendSettled(int amount, int physicalAmount, boolean magicHit) {
			if (amount <= 0) return;
			if (damage == 0) postpone(TICK);
			amount = Math.min(amount, Integer.MAX_VALUE - damage);
			damage += amount;
			if (physicalAmount > 0) physical += Math.min(amount, physicalAmount);
			else if (magicHit) magic += amount;
			if (target != null) target.needsIncomingDOTUpdate = true;
		}

		// Split one existing 10% tick, not one rounded-up tick per source.
		private static int share(int amount, int part, int total) {
			return total <= 0 ? 0 : (int)(((long)amount * part + total / 2) / total);
		}

		public void extend( float damage ) {
			if (this.damage == 0){
				//wait 1 turn before damaging if this is freshly applied
				postpone(TICK);
			}
			this.damage += damage;
			if (target != null) target.needsIncomingDOTUpdate = true;
		}
		
		@Override
		public int icon() {
			return BuffIndicator.DEFERRED;
		}

		@Override
		public String iconTextDisplay() {
			return Integer.toString(damage);
		}
		
		@Override
		public boolean act() {
			if (target.isAlive()) {

				int damageThisTick = Math.max(1, (int)(damage*0.1f));
				if (target instanceof SettledDamageTarget) {
					if (target.isInvulnerable(getClass())) {
						spend(TICK);
						return true;
					}
					int physicalTick = share(damageThisTick, physical, damage);
					int magicTick = share(damageThisTick - physicalTick, magic, damage - physical);
					((SettledDamageTarget)target).settleDamage(this, damageThisTick, physicalTick, magicTick);
					physical -= physicalTick;
					magic -= magicTick;
				} else {
					target.damage( damageThisTick, this );
				}
				if (target == Dungeon.hero && !target.isAlive()) {

					Badges.validateDeathFromFriendlyMagic();

					Dungeon.fail( this );
					GLog.n( Messages.get(this, "ondeath") );
				}
				spend( TICK );

				damage -= damageThisTick;
				if (damage <= 0) {
					detach();
				}
				
			} else {
				
				detach();
				
			}

			target.needsIncomingDOTUpdate = true;
			return true;
		}

		@Override
		public void detach() {
			target.needsIncomingDOTUpdate = true;
			super.detach();
		}

		@Override
		public String desc() {
			return Messages.get(this, "desc", damage);
		}

		@Override
		public int totalIncomingDMG() {
			return damage;
		}
	}
}
