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
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.PotionOfHealing;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BatSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Random;

public class Bat extends Mob {

	@Override
	public void advanceChessOpening(int turns) {
		chessSkillCd = Math.max(0, chessSkillCd - turns);
	}

	{
		spriteClass = BatSprite.class;
		
		HP = HT = 30;
		defenseSkill = 15;
		baseSpeed = 2f;
		
		EXP = 7;
		maxLvl = 15;
		
		flying = true;
		
		loot = PotionOfHealing.class;
		lootChance = 0.1667f; //by default, see lootChance()
	}
	
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 5, 18 );
	}
	
	@Override
	public int attackSkill( Char target ) {
		return 16;
	}
	
	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange(0, 4);
	}

	@Override
	public void die(Object cause) {
		flying = false;
		super.die(cause);
	}

	public static final int CHESS_SONIC_INITIAL_CD = 5;
	public static final int CHESS_SONIC_CD = 15;
	public static final int CHESS_SIPHON_INITIAL_CD = 6;
	public static final int CHESS_SIPHON_CD = 8;

	/** 棋局常驻吸血：按星级恢复攻击实际伤害的 10%/15%/25%。 */
	public static int chessLifestealPct(int star) {
		return star >= 3 ? 25 : star == 2 ? 15 : 10;
	}

	private int chessSkillCd = -1;

	public int chessSkillCooldownRemaining() {
		return Math.max(0, chessSkillCd);
	}

	@Override
	public void makeChessUnit(com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit) {
		super.makeChessUnit(unit);
		if (unit != null) {
			if (unit.skillChoice < 0) {
				unit.skillChoice = com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.batSkillChoice();
			}
			chessSkillCd = unit.skillChoice == 1 ? CHESS_SIPHON_INITIAL_CD : CHESS_SONIC_INITIAL_CD;
		}
	}

	@Override
	protected boolean act() {
		if (chessUnit != null && dueling) {
			int skill = chessUnit.skillChoice == 1 ? 1 : 0;
			if (chessSkillCd < 0) {
				chessSkillCd = skill == 1 ? CHESS_SIPHON_INITIAL_CD : CHESS_SONIC_INITIAL_CD;
			}
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
			if (chessSkillCd > 0 && !silenced) {
				chessSkillCd--;
			}
			if (chessSkillCd <= 0 && !silenced && enemy != null && enemy.isAlive()) {
				int star = Math.max(1, Math.min(3, chessUnit.star));
				if (skill == 1) {
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSiphon siphon =
							com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.affect(
									this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSiphon.class);
					siphon.setStar(star);
					chessSkillCd = chessCastCooldown(CHESS_SIPHON_CD);
					if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, "虹吸!");
				} else {
					com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSonic sonic =
							com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(
									this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSonic.class, 3f);
					sonic.setStar(star);
					chessSkillCd = chessCastCooldown(CHESS_SONIC_CD);
					if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, "音速!");
				}
			}
		}
		return super.act();
	}

	@Override
	public float attackDelay() {
		float delay = super.attackDelay();
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSonic sonic =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSonic.class);
		if (sonic != null) {
			delay /= sonic.attackSpeedMultiplier();
		}
		return delay;
	}

	@Override
	public float speed() {
		float s = super.speed();
		com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSonic sonic =
				buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSonic.class);
		if (sonic != null) {
			s *= sonic.moveSpeedMultiplier();
		}
		return s;
	}

	@Override
	public int attackProc( Char enemy, int damage ) {
		damage = super.attackProc( enemy, damage );
		if (chessUnit != null) {
			int star = Math.max(1, Math.min(3, chessUnit.star));
			int actual = enemy != null ? Math.min(damage, Math.max(1, enemy.HP + enemy.shielding())) : damage;
			float healRatio = chessLifestealPct(star) / 100f;
			com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSiphon siphon =
					buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.BatSiphon.class);
			if (siphon != null) {
				healRatio += siphon.healRatio();
				siphon.detach();
			}
			if (actual > 0) {
				int reg = Math.min(Math.round(actual * healRatio), HT - HP);
				if (reg > 0) {
					HP += reg;
					com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(this, this, reg);
					if (sprite != null) {
						sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(reg), FloatingText.HEALING);
					}
				}
			}
			return damage;
		}
		int reg = Math.min( damage - 4, HT - HP );
		
		if (reg > 0) {
				HP += reg;
				sprite.showStatusWithIcon(CharSprite.POSITIVE, Integer.toString(reg), FloatingText.HEALING);
			}
		
		return damage;
	}

	private static final String CHESS_SKILL_CD_KEY = "chess_bat_skill_cd";

	@Override
	public void storeInBundle(com.watabou.utils.Bundle bundle) {
		super.storeInBundle(bundle);
		if (chessUnit != null) bundle.put(CHESS_SKILL_CD_KEY, chessSkillCd);
	}

	@Override
	public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(CHESS_SKILL_CD_KEY)) chessSkillCd = bundle.getInt(CHESS_SKILL_CD_KEY);
	}
	
	@Override
	public float lootChance(){
		return super.lootChance() * ((7f - Dungeon.LimitedDrops.BAT_HP.count) / 7f);
	}
	
	@Override
	public Item createLoot(){
		Dungeon.LimitedDrops.BAT_HP.count++;
		return super.createLoot();
	}
	
}
