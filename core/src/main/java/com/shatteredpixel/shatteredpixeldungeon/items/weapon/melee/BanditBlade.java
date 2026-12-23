/*
 * 强盗系弯刀基类（2026-11-03）：
 * - 武技沿用弯刀 Scimitar 的「剑舞」
 * - 力量需求曲线：首次升级 -1，之后每 2 次升级再 -1
 * - [劫掠] 由 SickleWeaponFuncs.onAttackSettled 在击杀后结算
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

public abstract class BanditBlade extends MeleeWeapon {

	/** 劫掠：击杀可掉落单位时额外掉落的绝对概率。 */
	public abstract float plunderChance();

	protected int banditSTR( int base, int lvl ){
		int req = base - (lvl >= 1 ? 1 : 0) - Math.max( 0, (lvl - 1) / 2 );
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max( 5, req );
	}

	@Override
	protected void duelistAbility( Hero hero, Integer target ){
		beforeAbilityUsed( hero, null );
		//1 turn less as using the ability is instant
		Buff.prolong( hero, Scimitar.SwordDance.class, 3 + buffedLvl() );
		hero.sprite.operate( hero.pos );
		hero.next();
		afterAbilityUsed( hero );
	}

	@Override
	public String abilityInfo(){
		if (levelKnown){
			return Messages.get( this, "ability_desc", 4 + buffedLvl() );
		} else {
			return Messages.get( this, "typical_ability_desc", 4 );
		}
	}

	@Override
	public String upgradeAbilityStat( int level ){
		return Integer.toString( 4 + level );
	}
}
