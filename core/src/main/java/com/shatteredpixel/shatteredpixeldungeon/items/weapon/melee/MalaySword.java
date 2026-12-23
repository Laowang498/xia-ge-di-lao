/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 马来剑：2 阶近战武器（营地解锁后进二阶武器全部来源）。
 * 基础伤害 2~11、力量需求 12；每级 +1 最小 / +2 最大，首次升级 -1 力量需求。
 *
 * 特性[弯刃折磨]：
 *   - 攻击命中"无防御"的敌人（本次护甲减免为 0，与成长之矛/铁三叉戟同判定）时施加原版流血。
 *     流血强度 = min(10, 3 + 等级)。
 *   - 对已流血的敌人造成伤害时，立刻结算 2 回合的流血伤害（并扣减 2 回合的强度衰减）。
 *
 * 升级套件金化 → 金马来剑：伤害 +1~+3（直接加到面板、不额外显示），
 *   升级曲线改为每级 +1 最小 / +3 最大（同样不显示）；流血强度 +1（min(10, 4 + 等级)）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class MalaySword extends MeleeWeapon {

	{
		image = ItemSpriteSheet.MALAY_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 2;
	}

	//金马来剑形态（升级套件强化）
	public boolean golden = false;

	//流血强度：基础 3，每级 +1，上限 10；金化 +1
	public static final int BLEED_BASE = 3;
	public static final int BLEED_MAX = 10;
	//命中已流血敌人时立刻结算的回合数
	public static final int SETTLE_TURNS = 2;

	//本次攻击是否判定为"无防御"（由 Char.attack 置位，proc 结算后复位；只影响当次攻击）
	public boolean pendingNoDefense = false;

	@Override
	public int min( int lvl ) {
		//金化直接 +1（不额外显示）
		return (golden ? 3 : 2) + lvl;
	}

	@Override
	public int max( int lvl ) {
		//金化直接 +3，且升级曲线改为每级 +3（不额外显示）
		return (golden ? 14 : 11) + (golden ? 3 : 2) * lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//12，首次升级 -1
		int req = 12 - (lvl >= 1 ? 1 : 0);
		if (masteryPotionBonus){
			req -= 2;
		}
		return Math.max(10, req);
	}

	//武技：原版剑类「顺劈」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level) {
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}

	/** 施加的流血强度（min(10, 3 + 等级)；金马来剑 +1）。 */
	public int bleedStrength(){
		return Math.min( BLEED_MAX, BLEED_BASE + Math.max(0, level()) + (golden ? 1 : 0) );
	}

	/** 当前攻击者是否在使用马来剑；供 Char.attack 的无防御判定使用。 */
	public static MalaySword attackingMalaySword( Hero hero ){
		if (hero == null) return null;
		KindOfWeapon wep = hero.belongings.attackingWeapon();
		return wep instanceof MalaySword ? (MalaySword) wep : null;
	}

	//金马来剑名称（保留附魔前缀显示）
	@Override
	public String name() {
		if (golden) {
			String base = Messages.get(this, "name_gold");
			return enchantment != null && (cursedKnown || !enchantment.curse())
					? enchantment.name(base)
					: base;
		}
		return super.name();
	}

	//金马来剑使用专属风味描述
	@Override
	public String desc() {
		return golden ? Messages.get( this, "desc_gold" ) : super.desc();
	}

	/**
	 * 弯刃折磨：
	 *   ① 命中已流血的敌人 → 立刻结算 2 回合的流血伤害，并扣减同等强度衰减；
	 *   ② 本次命中判定为"无防御" → 施加/刷新原版流血（强度随等级）。
	 */
	@Override
	public int proc( Char attacker, Char defender, int damage ) {
		damage = super.proc( attacker, defender, damage );
		if (attacker == null || defender == null) {
			return damage;
		}

		boolean noDefense = pendingNoDefense;
		pendingNoDefense = false;

		if (!defender.isAlive() || defender.alignment == attacker.alignment) {
			return damage;
		}

		//① 对已流血的敌人：立刻结算 2 回合的流血伤害
		Bleeding existing = defender.buff( Bleeding.class );
		if (existing != null) {
			int tick = Math.round( existing.level() );
			if (tick > 0) {
				defender.damage( tick * SETTLE_TURNS, attacker );
				existing.consumeTurns( SETTLE_TURNS );
			}
		}

		//② 命中无防御的敌人：施加流血（原版流血为"取较大值"语义，不会削弱已有流血）
		if (noDefense) {
			Bleeding bleed = Buff.affect( defender, Bleeding.class );
			//免疫/阶段转换中的BOSS会拒绝附加buff（返回实例 target 为 null），跳过防NPE
			if (bleed != null && bleed.target != null) {
				bleed.set( bleedStrength() );
			}
		}
		return damage;
	}

	//信息栏：速度/精准行（本武器无）+ 流血机制行（数值随等级）+ 金化新增效果
	@Override
	public String statsInfo() {
		String info = super.statsInfo();
		String bleed;
		if (isIdentified()){
			bleed = Messages.get(this, "bleed_desc", bleedStrength(), SETTLE_TURNS);
		} else {
			bleed = Messages.get(this, "typical_bleed_desc", BLEED_BASE, SETTLE_TURNS);
		}
		//马来剑没有速度/精准行（stats_desc 为空）时，避免出现多余空行
		info = (info == null || info.trim().isEmpty()) ? bleed : info + "\n" + bleed;
		if (golden) {
			info += "\n\n" + Messages.get(this, "gold_desc");
		}
		return info;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.4f );
	}

	private static final String GOLDEN = "golden";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GOLDEN, golden );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		golden = bundle.getBoolean( GOLDEN );
		//金马来剑形态恢复对应图标
		if (golden) {
			image = ItemSpriteSheet.GOLD_MALAY_SWORD;
		}
	}
}