/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 水晶螃蟹：螃蟹的变异品种，在矿洞常年累月积攒的结果。
 * - 晶体护壳：自身每次行动回合内累计所受伤害不超过最大生命值的34%，
 *   超出部分无效（飘"无效"字样）；真实伤害(trueDamageFloat通道)豁免且不占额度；
 *   仅免疫伤害数值，攻击附带的状态效果（灼烧/流血/诅咒等）照常生效。
 * - 水栖恢复：站在水中时每回合恢复1点生命。
 * - 诅咒克制：诅咒(Curse)直接处决，天然无视封顶（见 Curse.act）。
 * - 掉落：10% 概率掉落小水晶盾牌。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.CrystalShield;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrystalCrabSprite;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class CrystalCrab extends Crab {

	@Override
	public void advanceChessOpening(int turns) {
		chessReflectCd = Math.max(0, chessReflectCd - turns);
	}

	{
		spriteClass = CrystalCrabSprite.class;

		HP = HT = 24;
		defenseSkill = 7;

		EXP = 5;
		maxLvl = 10;

		loot = CrystalShield.class;
		lootChance = 0.1f;
	}

	public static final int CHESS_REFLECT_INITIAL_CD = 2;
	public static final int CHESS_REFLECT_CD = 10;
	public static final float CHESS_REFLECT_DURATION = 2f;

	//本回合已累计所受伤害（自身行动时重置）
	private int roundDamageCap() {
		return Math.round(HT * 0.34f);
	}

	@Override
	protected int limitGrimBonus(int base, int bonus, int room, Object src) {
		if (trueDamageFloat) return Math.min(bonus, room);
		// The normal portion has already been booked by damage() for the current turn.
		int allowed = Math.max(0, roundDamageCap() - damageTakenThisRound);
		int extra = Math.min(Math.min(room, allowed), bonus);
		damageTakenThisRound += extra;
		return extra;
	}

	private int damageTakenThisRound = 0;
	private int chessReflectCd = CHESS_REFLECT_INITIAL_CD;

	public int chessReflectCooldownRemaining() {
		return Math.max( 0, chessReflectCd );
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 2, 10 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 14;
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 2, 8 );
	}

	//晶体护壳：1回合内至多受到34%最大生命值的伤害（真实伤害豁免；附带效果不受影响）
	//地牢之奕·水晶反射：开启期间反弹 50% 魔法伤害，自身免疫其余全部伤害
	@Override
	public void damage( int dmg, Object src ) {
		if ( chessUnit != null && dmg > 0
				&& buff( com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.CrystalReflect.class ) != null ) {
			if ( sprite != null ) {
				sprite.showStatus( CharSprite.POSITIVE, "反射!" );
			}
			if ( !(src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.CrystalReflectMagic) ) {
				Char attacker = (src instanceof Char) ? (Char) src : lastHitAttacker;
				if ( attacker != null && attacker != this && attacker.isAlive() && isChessOpponent( attacker ) ) {
					int reflectDmg = Math.max( 1, Math.round( dmg * 0.5f ) );
					dealChessSkillDamage( attacker, reflectDmg,
							new com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.CrystalReflectMagic() );
				}
			}
			return;
		}
		if ( dmg > 0 && !trueDamageFloat ) {
			int cap = roundDamageCap();
			int allowed = Math.max( 0, cap - damageTakenThisRound );
			if ( dmg > allowed ) {
				if ( sprite != null ) {
					sprite.showStatus( CharSprite.NEUTRAL, Messages.get( this, "def_verb" ) );
				}
				if ( allowed <= 0 ) {
					return; //本回合额度已耗尽，伤害完全无效
				}
				dmg = allowed;
			}
			damageTakenThisRound += dmg;
		}
		super.damage( dmg, src );
	}

	@Override
	protected boolean act() {
		damageTakenThisRound = 0; //回合重置封顶额度
		if ( chessUnit != null && dueling ) {
			boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced( this );
			if ( chessReflectCd > 0 && !silenced ) {
				chessReflectCd--;
			}
			if ( chessReflectCd <= 0 && !silenced && enemy != null && enemy.isAlive() ) {
				com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.prolong(
						this, com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.CrystalReflect.class,
						CHESS_REFLECT_DURATION );
				chessReflectCd = chessCastCooldown(CHESS_REFLECT_CD);
				if ( sprite != null ) {
					sprite.showStatus( CharSprite.POSITIVE, "水晶反射!" );
				}
			}
		}
		//水栖恢复：站在水中每回合恢复1点生命
		if ( isAlive() && HP < HT && Dungeon.level.water[pos] ) {
			HP = Math.min( HT, HP + 1 );
			com.shatteredpixel.shatteredpixeldungeon.ChessStats.healed(this, this, 1);
			if ( sprite != null && Dungeon.level.heroFOV[pos] ) {
				sprite.showStatus( CharSprite.POSITIVE, "+1" );
			}
		}
		return super.act();
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( "damageTakenThisRound", damageTakenThisRound );
		if ( chessUnit != null ) bundle.put( "chess_reflect_cd", chessReflectCd );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		damageTakenThisRound = bundle.getInt( "damageTakenThisRound" );
		if ( bundle.contains( "chess_reflect_cd" ) ) chessReflectCd = bundle.getInt( "chess_reflect_cd" );
	}
}
