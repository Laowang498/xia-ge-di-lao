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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BloodTyrantRegen;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 霸王血铠：4阶盔甲。
 * 不提供防御（0~0），力量需求15。
 * 特性:[生命]最大生命+10（每级+3）；[恢复]每5回合恢复1点生命（每5级+1）；
 * [血怒]近战攻击附加随机1~2点额外伤害，且每15点生命上限+1、每25点生命上限+1。
 */
public class BloodTyrantArmor extends Armor {

	{
		image = ItemSpriteSheet.BLOOD_TYRANT;
	}

	public BloodTyrantArmor() {
		super( 4 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 0;
	}

	@Override
	public int DRMin( int lvl ) {
		return 0;
	}

	@Override
	public int STRReq( int lvl ) {
		return applyMasteryPotion( 15 );
	}

	/** 最大生命加成：10 + 每级3 */
	public static int HTBoost( int lvl ) {
		return 10 + 3 * lvl;
	}

	/** 每5回合恢复的生命：1 + 每5级1 */
	public static int regenAmount( int lvl ) {
		return 1 + lvl / 5;
	}

	/**
	 * 额外近战伤害：随机1~2 + 生命上限/15取整 + 生命上限/25取整
	 * （生命上限包含本甲加成）
	 */
	public static int meleeBonus( Hero hero, int lvl ) {
		int bonus = Random.NormalIntRange( 1, 2 );
		bonus += hero.HT / 15;
		bonus += hero.HT / 25;
		return bonus;
	}

	@Override
	public Item upgrade() {
		super.upgrade();
		//升级提升最大生命，若已装备立即刷新
		if (isEquipped( Dungeon.hero )){
			Dungeon.hero.updateHT( false );
		}
		return this;
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok){
			Buff.affect( hero, BloodTyrantRegen.class );
			hero.updateHT( false );
		}
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		Buff.detach( hero, BloodTyrantRegen.class );
		boolean ok = super.doUnequip( hero, collect, single );
		if (ok){
			hero.updateHT( false );
		}
		return ok;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	@Override
	public String info() {
		String info = super.info();
		int lvl = buffedLvl();
		Hero hero = Dungeon.hero;
		int melee = 1 + (hero != null ? hero.HT / 15 + hero.HT / 25 : 0);
		info += "\n" + Messages.get( this, "effect",
				HTBoost( lvl ), regenAmount( lvl ), melee );
		return info;
	}
}
