/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 羊角锤：3 阶近战武器。
 * 基础伤害 7~19、力量需求 15；每级 +1 最小 / +3 最大，
 * 首次升级 -1 力量需求，之后每 3 级再 -1（至少 10）。
 *
 * 特性：[破盾] 对护盾额外造成 20% 伤害，每级 +4%（至多 100%）。
 *   只作用于护盾：额外伤害 = min(剩余护盾, round(被护盾吸收量 × 加成%))，
 *   本体伤害与无加成时完全一致——护盾只有 1 点时，额外伤害绝不溢出到本体。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class ClawHammer extends MeleeWeapon {

	{
		image = ItemSpriteSheet.CLAW_HAMMER;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 0.85f;

		tier = 3;
	}

	//对护盾伤害加成：基础 20%，每级 +4%，至多 100%
	public static final float SHIELD_BASE_PCT = 0.20f;
	public static final float SHIELD_PCT_PER_LEVEL = 0.04f;
	public static final float SHIELD_PCT_CAP = 1.00f;

	@Override
	public int min( int lvl ) {
		return 7 + lvl;
	}

	@Override
	public int max( int lvl ) {
		return 19 + 3 * lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//15；首次升级 -1，之后每 3 级再 -1（至少 10）
		int req = 15 - (lvl >= 1 ? 1 : 0) - (lvl >= 1 ? lvl / 3 : 0);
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

	/** 当前对护盾伤害加成（20% + 4%/级，至多 100%）。 */
	public float shieldPct(){
		return Math.min( SHIELD_PCT_CAP, SHIELD_BASE_PCT + SHIELD_PCT_PER_LEVEL * Math.max(0, level()) );
	}

	//===== 对护盾额外伤害（见 Char.damage 护盾吸收入口调用） =====

	/** 本次伤害来源是否为"英雄手持羊角锤"；是则返回其护盾伤害加成，否则 0。 */
	public static float shieldDamagePct( Object src ){
		if (Dungeon.hero == null || src != Dungeon.hero) return 0f;
		if (Dungeon.hero.belongings.attackingWeapon() instanceof ClawHammer){
			return ((ClawHammer) Dungeon.hero.belongings.attackingWeapon()).shieldPct();
		}
		return 0f;
	}

	/**
	 * 追加"只作用于护盾"的额外伤害。
	 * 在正常护盾吸收之后调用：absorbed = 本次被护盾吸收的量，
	 * 额外量 = round(absorbed × pct)，上限为吸收后剩余护盾（护盾不足时作废，绝不溢出到本体）。
	 */
	public static void applyExtraShieldDamage( Char target, int absorbed, float pct ){
		if (absorbed <= 0 || pct <= 0f) return;

		int extra = Math.round( absorbed * pct );
		if (extra <= 0) return;

		int remaining = ShieldBuff.totalShielding( target );
		if (remaining <= 0) return;

		ShieldBuff.burnShield( target, Math.min( extra, remaining ) );
	}

	@Override
	public String statsInfo() {
		//未鉴定只显示初始默认加成（20%）；鉴定后显示实际数值（随等级成长）
		if (isIdentified()){
			return Messages.get(this, "stats_desc", Math.round( shieldPct() * 100f ));
		} else {
			return Messages.get(this, "stats_desc", Math.round( SHIELD_BASE_PCT * 100f ));
		}
	}
}