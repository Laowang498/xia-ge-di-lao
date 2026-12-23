/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 小水晶盾牌：4阶近战武器，用坚硬水晶构成的盾牌。
 * 【坚硬】装备且力量达标时，1回合内至多受到自身最大生命值
 * 35%（每级-2%，至多减至20%）的伤害，多余伤害无效（飘"无效"）。
 * 十分笨重，无法用来偷袭（见 Hero.canSurpriseAttack）。
 * 仅免疫伤害数值，攻击附带的状态效果照常生效；真实伤害豁免。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CrystalShellBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class CrystalShield extends MeleeWeapon {

	{
		image = ItemSpriteSheet.CRYSTAL_SHIELD;
		hitSound = Assets.Sounds.HIT;
		hitSoundPitch = 1f;

		tier = 4;
	}

	//武技：原版盾类「护卫」
	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		RoundShield.guardAbility(hero, 5+buffedLvl(), this);
	}

	@Override
	public String abilityInfo() {
		if (levelKnown){
			return Messages.get(this, "ability_desc", 5+buffedLvl());
		} else {
			return Messages.get(this, "typical_ability_desc", 5);
		}
	}

	@Override
	public String upgradeAbilityStat(int level) {
		return Integer.toString(5 + level);
	}

	@Override
	public int min( int lvl ) {
		return 2 + lvl;              //每级 +1
	}

	@Override
	public int max( int lvl ) {
		return 18 + lvl;            //每级 +1
	}

	@Override
	public int STRReq( int lvl ) {
		int req = 14;
		if (masteryPotionBonus) req -= 2;
		return req;
	}

	//【坚硬】封顶百分比：35% - 每级2%，至多减至20%
	public float hardenPercent( int lvl ) {
		return Math.max( 0.20f, 0.35f - 0.02f * lvl );
	}

	/**
	 * 【坚硬】伤害封顶入口：由 Char.damage 调用（英雄侧）。
	 * 装备且力量达标时，本回合内累计受伤不超过 hardenPercent×HT；
	 * 超额截断并飘"无效"；额度耗尽返回0（伤害完全无效）。
	 * 真实伤害(trueDamageFloat)豁免且不占额度。
	 * @return 调整后的伤害（0 表示完全无效）
	 */
	public static int onHardenedCap( Hero hero, int dmg ) {
		if ( dmg <= 0 || hero.trueDamageFloat ) return dmg;
		KindOfWeapon wep = hero.belongings.weapon();
		if ( !(wep instanceof CrystalShield) ) return dmg;
		CrystalShield shield = (CrystalShield) wep;
		//力量不达标时【坚硬】失效（与真盾牌格挡机制对齐）
		if ( hero.STR() < shield.STRReq() ) return dmg;

		CrystalShellBuff buff = Buff.affect( hero, CrystalShellBuff.class );
		int cap = Math.max( 1, Math.round( hero.HT * shield.hardenPercent( shield.buffedLvl() ) ) );
		int allowed = Math.max( 0, cap - buff.damageTakenThisRound );
		if ( dmg > allowed ) {
			if ( hero.sprite != null ) {
				hero.sprite.showStatus( CharSprite.NEUTRAL, Messages.get( CrystalShield.class, "harden_verb" ) );
			}
			if ( allowed <= 0 ) {
				return 0; //本回合额度已耗尽
			}
			dmg = allowed;
		}
		buff.damageTakenThisRound += dmg;
		return dmg;
	}

	//商店售价：300 + 每级+60，最高700
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.8f );
	}

	@Override
	public String statsInfo() {
		if ( isIdentified() ) {
			int pct = Math.round( hardenPercent( buffedLvl() ) * 100 );
			return Messages.get( this, "stats_desc", pct );
		} else {
			return Messages.get( this, "typical_stats_desc" );
		}
	}
}
