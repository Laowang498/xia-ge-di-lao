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

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.AscensionChallenge;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.effects.SpellSprite;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.Chasm;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BruteSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Brute extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessFuryCd = Math.max(0, chessFuryCd - turns);
	}
	
	{
		spriteClass = BruteSprite.class;
		
		HP = HT = 40;
		defenseSkill = 15;
		
		EXP = 8;
		maxLvl = 16;
		
		loot = Gold.class;
		lootChance = 0.5f;
	}
	
	public static final int CHESS_FURY_INITIAL_CD = 3;
	public static final int CHESS_FURY_CD = 10;
	protected boolean hasRaged = false;
	private int chessFuryCd = CHESS_FURY_INITIAL_CD;

	public int chessFuryCooldownRemaining() {
		return Math.max(0, chessFuryCd);
	}

	@Override
	protected boolean act() {
		if (chessUnit != null && dueling) {
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
			if (chessFuryCd > 0 && !silenced) {
				chessFuryCd--;
			}
			if (chessFuryCd <= 0 && !silenced && enemy != null && enemy.isAlive()) {
				int star = Math.max(1, Math.min(3, chessUnit.star));
				float dur = star >= 3 ? 5f : star == 2 ? 4f : 3f;
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BruteFury fury =
						Buff.prolong(this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BruteFury.class, dur);
				fury.setStar(star);
				chessFuryCd = chessCastCooldown(CHESS_FURY_CD);
				if (sprite != null) {
					sprite.showStatus(CharSprite.WARNING, "愤怒!");
					if (Dungeon.level.heroFOV[pos]) {
						SpellSprite.show(this, SpellSprite.BERSERK);
					}
				}
			}
		}
		return super.act();
	}

	@Override
	public float attackDelay() {
		float delay = super.attackDelay();
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BruteFury fury =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BruteFury.class);
		if (fury != null) {
			delay /= fury.attackSpeedMultiplier();
		}
		return delay;
	}

	@Override
	public void damage(int dmg, Object src) {
		if (chessUnit != null && dmg > 0) {
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BruteFury fury =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BruteFury.class);
			boolean magic = src != null
					&& com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains(src.getClass());
			if (fury != null && !magic
					&& !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.isNonCombatDot(src)) {
				dmg = Math.max(1, Math.round(dmg * fury.physicalDamageTakenMultiplier()));
			}
		}
		super.damage(dmg, src);
	}
	
	@Override
	public float chessAttackMultiplier() {
		return buff(BruteRage.class) != null || buff(ArmoredBrute.ArmoredRage.class) != null
				? 27.5f / 15f : 1f;
	}

	@Override
	public int damageRoll() {
		return buff(BruteRage.class) != null ?
				Random.NormalIntRange( 15, 40 ) :
				Random.NormalIntRange( 5, 25 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 20;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 8);
	}

	@Override
	public void die(Object cause) {
		super.die(cause);

		if (cause == Chasm.class){
			hasRaged = true; //don't let enrage trigger for chasm deaths
		}
	}

	//cache this buff to prevent having to call buff(...) a bunch in isAlive
	private BruteRage rage;

	@Override
	public boolean isAlive() {
		if (super.isAlive()){
			return true;
		} else {
			if (!hasRaged){
				triggerEnrage();
			}
			if (rage == null){
				for (BruteRage b : buffs(BruteRage.class)){
					rage = b;
				}
			}
			return rage != null && rage.shielding() > 0;
		}
	}
	
	protected void triggerEnrage(){
		//2026-11-27：先置位再挂 buff。isAlive() 有副作用，若在 buff 挂接过程中被
		//（如宝可梦模式 WildMonsterTraits.blocksBuff）重入，未置位的 hasRaged 会导致
		//triggerEnrage 无限递归 StackOverflowError（见 BUG记忆）
		hasRaged = true;
		rage = Buff.affect(this, BruteRage.class);
		rage.setShield(HT/2 + 4);
		sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString(HT/2), FloatingText.SHIELDING );
		if (Dungeon.level.heroFOV[pos]) {
			SpellSprite.show( this, SpellSprite.BERSERK);
		}
		spend( TICK );
	}
	
	private static final String HAS_RAGED = "has_raged";
	private static final String CHESS_FURY_CD_KEY = "chess_fury_cd";
	
	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HAS_RAGED, hasRaged);
		if (chessUnit != null) bundle.put(CHESS_FURY_CD_KEY, chessFuryCd);
	}
	
	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		hasRaged = bundle.getBoolean(HAS_RAGED);
		if (bundle.contains(CHESS_FURY_CD_KEY)) chessFuryCd = bundle.getInt(CHESS_FURY_CD_KEY);
	}
	
	public static class BruteRage extends ShieldBuff {
		
		{
			type = buffType.POSITIVE;
		}
		
		@Override
		public boolean act() {
			
			if (target.HP > 0){
				detach();
				return true;
			}
			
			absorbDamage( Math.round(4*AscensionChallenge.statModifier(target)));
			
			if (shielding() <= 0){
				target.die(null);
			}
			
			spend( TICK );
			
			return true;
		}
		
		@Override
		public void detach() {
			super.detach();
			decShield(shielding()); //clear shielding to track that this was detached
		}

		@Override
		public int icon () {
			return BuffIndicator.FURY;
		}
		
		@Override
		public String desc () {
			return Messages.get(this, "desc", shielding());
		}

	}
}
