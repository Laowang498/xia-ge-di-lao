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

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.Imp;
import com.shatteredpixel.shatteredpixeldungeon.items.food.Food;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MonkSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class Monk extends Mob {
	
	{
		spriteClass = MonkSprite.class;
		
		HP = HT = 70;
		defenseSkill = 30;
		
		EXP = 11;
		maxLvl = 21;
		
		loot = Food.class;
		lootChance = 0.083f;

		properties.add(Property.UNDEAD);
	}
	
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 12, 25 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 30;
	}
	
	@Override
	public float attackDelay() {
		return super.attackDelay()*0.5f;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 2);
	}
	
	@Override
	public void rollToDropLoot() {
		Imp.Quest.oldProcess( this );
		
		super.rollToDropLoot();
	}
	
	protected float focusCooldown = 0;
	private boolean chessFocusInit = false;
	private int chessAttackCount = 0;

	public int chessAttacksPerBlock() {
		int star = chessUnit == null ? 1 : Math.max(1, Math.min(3, chessUnit.star));
		return star >= 3 ? 4 : star == 2 ? 5 : 6;
	}

	public int chessAttacksUntilBlock() {
		if (buff(Focus.class) != null) return 0;
		return Math.max(0, chessAttacksPerBlock() - chessAttackCount);
	}
	
	@Override
	protected boolean act() {
		if (chessUnit != null) {
			if (dueling && !chessFocusInit) {
				chessFocusInit = true;
				Buff.affect( this, Focus.class );
			}
			return super.act();
		}
		boolean result = super.act();
		if (buff(Focus.class) == null && state == HUNTING && focusCooldown <= 0) {
			Buff.affect( this, Focus.class );
		}
		return result;
	}
	
	@Override
	protected void spend( float time ) {
		if (chessUnit == null) focusCooldown -= time;
		super.spend( time );
	}
	
	@Override
	public void move( int step, boolean travelling) {
		// moving reduces cooldown by an additional 0.67, giving a total reduction of 1.67f.
		// basically monks will become focused notably faster if you kite them.
		if (chessUnit == null && travelling) focusCooldown -= 0.67f;
		super.move( step, travelling);
	}

	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		boolean res = super.attack( enemy, dmgMulti, dmgBonus, accMulti );
		if (chessUnit != null && dueling) {
			if (buff(Focus.class) == null) {
				chessAttackCount++;
				if (chessAttackCount >= chessAttacksPerBlock()) {
					chessAttackCount = 0;
					Buff.affect( this, Focus.class );
				}
			} else {
				chessAttackCount = 0;
			}
		}
		return res;
	}

	@Override
	public int defenseProc( Char enemy, int damage ) {
		if (chessUnit != null && damage > 0 && buff(Focus.class) != null) {
			consumeChessBlock();
			return 0;
		}
		return super.defenseProc( enemy, damage );
	}

	@Override
	public void damage( int dmg, Object src ) {
		if (chessUnit != null && dmg > 0 && buff(Focus.class) != null && isChessNonMagicAttack( src )) {
			consumeChessBlock();
			return;
		}
		super.damage( dmg, src );
	}

	private void consumeChessBlock() {
		Focus f = buff(Focus.class);
		if (f != null) f.detach();
		chessAttackCount = 0;
		if (sprite != null) {
			sprite.showStatus( com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEUTRAL,
					Messages.get(this, "parried") );
			if (sprite.visible) {
				Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, Random.Float(0.96f, 1.05f));
			}
		}
	}

	private boolean isChessNonMagicAttack( Object src ) {
		if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.isNonCombatDot(src)) return false;
		if (com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains(src.getClass())) return false;
		if (src instanceof Shaman.EarthenBolt || src instanceof Warlock.DarkBolt
				|| src instanceof DM100.LightningBolt || src instanceof Eye.DeathGaze) return false;
		Char attacker = (src instanceof Char) ? (Char) src : lastHitAttacker;
		if (attacker instanceof Elemental || attacker instanceof Witch
				|| attacker instanceof SpellcallerNecromancer || attacker instanceof DeathCaveMagicBot) {
			return false;
		}
		return src instanceof Char || src instanceof com.shatteredpixel.shatteredpixeldungeon.items.Item || lastHitAttacker != null;
	}
	
	@Override
	public int defenseSkill( Char enemy ) {
		if (chessUnit == null && buff(Focus.class) != null && paralysed == 0 && state != SLEEPING){
			return INFINITE_EVASION;
		}
		return super.defenseSkill( enemy );
	}
	
	@Override
	public String defenseVerb() {
		Focus f = buff(Focus.class);
		if (f == null) {
			return super.defenseVerb();
		} else {
			f.detach();
			if (sprite != null && sprite.visible) {
				Sample.INSTANCE.play(Assets.Sounds.HIT_PARRY, 1, Random.Float(0.96f, 1.05f));
			}
			focusCooldown = Random.NormalFloat( 6, 7 );
			return Messages.get(this, "parried");
		}
	}
	
	private static String FOCUS_COOLDOWN = "focus_cooldown";
	private static String CHESS_FOCUS_INIT = "chess_focus_init";
	private static String CHESS_ATTACK_COUNT = "chess_attack_count";
	
	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FOCUS_COOLDOWN, focusCooldown );
		if (chessUnit != null) {
			bundle.put( CHESS_FOCUS_INIT, chessFocusInit );
			bundle.put( CHESS_ATTACK_COUNT, chessAttackCount );
		}
	}
	
	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		focusCooldown = bundle.getInt( FOCUS_COOLDOWN );
		chessFocusInit = bundle.getBoolean( CHESS_FOCUS_INIT );
		chessAttackCount = bundle.getInt( CHESS_ATTACK_COUNT );
	}
	
	public static class Focus extends Buff {
		
		{
			type = buffType.POSITIVE;
			announced = true;
		}
		
		@Override
		public int icon() {
			return BuffIndicator.MIND_VISION;
		}

		@Override
		public void tintIcon(Image icon) {
			icon.hardlight(0.25f, 1.5f, 1f);
		}
	}
}
