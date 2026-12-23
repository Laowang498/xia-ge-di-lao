/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PaladinBlessing;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.PaladinWard;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 圣骑士铠甲：4阶盔甲。
 * 抵挡1~8（每级下限+1、上限+3）；力量需求14（首次升级-1，每3级-1，最低11）。
 * 魔法抵挡：额外1~3点（每级上限+1），与反魔法符文/秘法护甲/魔女斗篷/全能护甲叠加。
 * 特性[圣光庇护]：每次使用法杖/圣法典施放时——
 *   · 血量≥50%：获得守护（3回合内下2次受到的伤害-2，每3级再-1）
 *   · 血量<50%：获得赐福（3回合内共恢复5+等级点生命，均摊每回合）
 * 获取：牧师使用升级套件将中世纪骑士铠甲转化（不进任何随机掉落池）。
 */
public class PaladinArmor extends Armor {

	{
		image = ItemSpriteSheet.PALADIN_ARMOR;
	}

	public PaladinArmor() {
		super( 4 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 8 + 3 * lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return 1 + lvl;
	}

	/** 魔法抵挡下限：1（每级+0） */
	public static int magicDRMin( int lvl ) {
		return 1;
	}

	/** 魔法抵挡上限：3 + 每级1 */
	public static int magicDRMax( int lvl ) {
		return 3 + Math.max( 0, lvl );
	}

	/** 守护减伤值：2 + 每3级1 */
	public static int wardReduction( int lvl ) {
		return 2 + Math.max( 0, lvl ) / 3;
	}

	/** 赐福总恢复量：5 + 每级1 */
	public static int blessingHeal( int lvl ) {
		return 5 + Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//14；首次升级-1，此后每3级-1，最低11；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 14 : Math.max( 11, 13 - lvl / 3 ) );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	/** 魔法抵挡（Char.damage 魔法块调用，与反魔法符文/秘法护甲/魔女斗篷/全能护甲叠加） */
	public static int magicDrRoll( Char ch ) {
		if (ch instanceof Hero){
			Hero hero = (Hero) ch;
			if (hero.belongings != null && hero.belongings.armor instanceof PaladinArmor){
				int lvl = ((PaladinArmor) hero.belongings.armor).buffedLvl();
				return Random.NormalIntRange( magicDRMin( lvl ), magicDRMax( lvl ) );
			}
		}
		return 0;
	}

	/** 使用法杖施放触发（Wand 施放入口调用） */
	public static void onWandCast( Hero hero ) {
		trigger( hero );
	}

	/** 使用圣法典施法触发（ClericSpell.onSpellCast 调用） */
	public static void onTomeCast( Hero hero ) {
		trigger( hero );
	}

	/**
	 * 触发/刷新：血量<50%→赐福（3回合共回5+等级）；否则→守护（3回合内下2次受伤-2，每3级再-1）。
	 * 重复触发刷新为满值（3回合、2层/满恢复量）。
	 */
	private static void trigger( Hero hero ) {
		if (hero == null || hero.belongings == null
				|| !(hero.belongings.armor instanceof PaladinArmor)){
			return;
		}
		int lvl = ((PaladinArmor) hero.belongings.armor).buffedLvl();
		if (hero.HP * 2 < hero.HT){
			Buff.affect( hero, PaladinBlessing.class ).setTotal( blessingHeal( lvl ) );
			hero.sprite.showStatus( CharSprite.POSITIVE, Messages.get( PaladinArmor.class, "bless_cast" ) );
		} else {
			Buff.affect( hero, PaladinWard.class ).set( wardReduction( lvl ) );
			hero.sprite.showStatus( CharSprite.POSITIVE, Messages.get( PaladinArmor.class, "ward_cast" ) );
		}
	}

	/** 守护减伤钩子（Char.damage 护盾吸收后、致死判定前调用）：有层数则消耗1层使该次伤害-减免值 */
	public static int wardReduce( Hero hero, int dmg ) {
		if (dmg <= 0){
			return dmg;
		}
		PaladinWard ward = hero != null ? hero.buff( PaladinWard.class ) : null;
		if (ward == null){
			return dmg;
		}
		return ward.reduce( dmg );
	}

	@Override
	public String info() {
		String info = super.info();
		int lvl = buffedLvl();
		info += "\n" + Messages.get( this, "effect",
				magicDRMin( lvl ), magicDRMax( lvl ),
				wardReduction( lvl ), blessingHeal( lvl ) );
		return info;
	}
}