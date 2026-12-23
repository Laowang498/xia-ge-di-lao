/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 木棒（WoodenClub）——3 阶近战武器（2026-10-18 新增）。
 * 用户口径（CONSENSUS §1.6）：
 *   · 一般情况下 3 阶近战武器：基础伤害 1~11、力量需求 14；
 *   · 持有者是「哥布林」（变怪物挑战·雪原哥布林三形态）时：力量需求降为 10、最低伤害 +3；
 *   · 入常规 3 阶武器掉落池（WEP_T3），任何职业可拾取；决斗家武技：原版Cudgel类「重击」。
 *
 * 描述：哥布林最喜欢的武器，便宜耐用 / 但对人类来说还是太难用了。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobform.MobFormHooks;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class WoodenClub extends MeleeWeapon {

	{
		image = ItemSpriteSheet.WOODEN_CLUB;
		hitSound = Assets.Sounds.HIT_CRUSH;
		hitSoundPitch = 0.9f;

		tier = 3;
	}

	/** 最低伤害 = 1 + 等级；哥布林持有额外 +3（描述与实际一致）。 */
	@Override
	public int min( int lvl ){
		int base = 1 + Math.max( 0, lvl );
		if (MobFormHooks.isGoblinForm( Dungeon.hero )){
			base += 3;
		}
		return base;
	}

	/** 最高伤害 = 11 + 等级×2。 */
	@Override
	public int max( int lvl ){
		return 11 + Math.max( 0, lvl ) * 2;
	}

	//武技：原版Cudgel类「重击」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		//+(3+1.5*lvl) damage, roughly +67% base dmg, +100% scaling
		int dmgBoost = augment.damageFactor(3 + Math.round(1.5f*buffedLvl()));
		Mace.heavyBlowAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 3 + Math.round(1.5f*buffedLvl()) : 3;
		if (levelKnown){
			return Messages.get(this, "ability_desc", augment.damageFactor(min()+dmgBoost), augment.damageFactor(max()+dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0)+dmgBoost, max(0)+dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level){
		int dmgBoost = 3 + Math.round(1.5f*level);
		return augment.damageFactor(min(level)+dmgBoost) + "-" + augment.damageFactor(max(level)+dmgBoost);
	}

	/** 力量需求：常规 14；哥布林持有降为 10（最低不低于 10）。 */
	@Override
	public int STRReq( int lvl ){
		if (MobFormHooks.isGoblinForm( Dungeon.hero )){
			return 10;
		}
		int req = 14;
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max( 10, req );
	}
}
