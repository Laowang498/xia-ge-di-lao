/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 小锤：2 阶近战武器。
 * 基础伤害 5~12、力量需求 14；每级 +1 最小 / +3 最大，
 * 首次升级 -1 力量需求，之后每 3 级再 -1（至少 10）。
 *
 * 特性：命中时有 3% 概率眩晕（Paralysis）敌人 1 回合（固定概率，不随等级成长）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

public class SmallHammer extends MeleeWeapon {

	{
		image = ItemSpriteSheet.SMALL_HAMMER;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 0.9f;

		tier = 2;
	}

	//眩晕概率（固定 3%）
	public static final float STUN_CHANCE = 0.03f;
	public static final float STUN_TURNS = 1f;

	@Override
	public int min( int lvl ) {
		return 5 + lvl;
	}

	@Override
	public int max( int lvl ) {
		return 12 + 3 * lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//14；首次升级 -1，之后每 3 级再 -1（至少 10）
		int req = 14 - (lvl >= 1 ? 1 : 0) - (lvl >= 1 ? lvl / 3 : 0);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	//武技：原版Mace类「重击」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//+(5+1.5*lvl) damage, roughly +55% base dmg, +60% scaling
		int dmgBoost = augment.damageFactor(5 + Math.round(1.5f*buffedLvl()));
		Mace.heavyBlowAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + Math.round(1.5f*buffedLvl()) : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(min()+dmgBoost), augment.damageFactor(max()+dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0)+dmgBoost, max(0)+dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 5 + Math.round(1.5f*level);
		return augment.damageFactor(min(level)+dmgBoost) + "-" + augment.damageFactor(max(level)+dmgBoost);
	}

	/** 命中时有 3% 概率眩晕敌人 1 回合（proc 只在命中时触发；免疫者由 Buff 系统自动过滤）。 */
	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );

		if (attacker == Dungeon.hero && defender != null && defender.isAlive()
				&& attacker.alignment != defender.alignment
				&& Random.Float() < STUN_CHANCE) {
			Buff.affect( defender, Paralysis.class, STUN_TURNS );
		}
		return damage;
	}
}