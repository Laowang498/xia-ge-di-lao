/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 真盾牌：六边形木盾与巨型盾牌（及新增盾牌系）的公共基类。
 * 2026-11-04 触发逻辑改造：英雄回合结束时若未造成近战攻击伤害（见 Hero.spend →
 * onHeroTurnEnd），可获得 blockValue() 点格挡，格挡持续到自己下回合开始，
 * 触发即刷新为满值；力量不达标时无法格挡。效果（格挡值/持续时间）不变。
 * 2026-11-05 口径收紧：仅「战斗中」（视野内有活敌）时才触发格挡，脱战不发放/不刷新。
 * 反弹附魔为真盾牌专属，其它武器无法获得。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBlockBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Reflect;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Random;

public abstract class TrueShield extends MeleeWeapon implements TurnEndBlockShield {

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

	//格挡值：随等级成长
	public abstract int blockValue( int lvl );

	public int blockValue(){
		return blockValue( buffedLvl() );
	}

	// ==================== 「回合结束未造成近战伤害 → 格挡」 ====================

	/**
	 * 英雄回合结束时调用（唯一入口：Hero.spend）：
	 * 仅「战斗中」（视野内有活敌，复用 JianXianTalentFuncs.enemyInSight 口径）且
	 * 本回合未造成近战攻击伤害（Hero.dealtMeleeDamageThisTurn == false）且正装备盾牌类武器时，
	 * 获得/刷新为满值格挡。力量不达标时不触发；脱战后已有格挡按自身持续时间自然消退。
	 * 覆盖所有 TurnEndBlockShield 实现者（真盾牌系 + 普通小木盾）。
	 */
	public static void onHeroTurnEnd( Hero hero ){
		if (hero == null || hero.belongings == null) return;
		if (hero.dealtMeleeDamageThisTurn) return;
		//只在战斗中触发：视野内无敌对单位（脱战）时不发放/不刷新格挡
		if (!com.shatteredpixel.shatteredpixeldungeon.actors.jianxian.JianXianTalentFuncs.enemyInSight( hero )) return;
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		if (!(wep instanceof TurnEndBlockShield)) return;
		Weapon shield = (Weapon) wep;
		//力量不达标时无法格挡（与既有规则一致）
		if (hero.STR() < shield.STRReq()) return;

		TurnEndBlockShield block = (TurnEndBlockShield) wep;
		ShieldBlockBuff b = Buff.affect( hero, ShieldBlockBuff.class );
		b.setBlock( block.blockValue() );
		if (hero.sprite != null){
			hero.sprite.showStatus( CharSprite.POSITIVE,
					Messages.get( TrueShield.class, "block_gain", block.blockValue() ) );
		}
	}

	@Override
	public Weapon enchant( Enchantment ench ){
		//反弹只能附魔在真盾牌上：随机获得普通附魔时，25%概率替换为反弹
		if (ench != null && !(ench instanceof Reflect) && !ench.curse() && Random.Float() < 0.25f){
			ench = new Reflect();
		}
		return super.enchant( ench );
	}
}
