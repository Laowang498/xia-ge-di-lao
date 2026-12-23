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
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 中世纪骑士铠甲：3阶盔甲。
 * +0抵挡0~7（每级下限+1、上限+2）；力量需求14（首次升级-1，每3级-1，最低11）。
 * 特性[箭矢克星]：额外抵挡1~3点远程物理伤害（每级上限+1）。
 * 出现：任意可掉落3阶护甲之处；牧师职业未持有时该甲出现概率相对×1.1。
 * 牧师可使用升级套件将其转化为圣骑士铠甲（见 UpgradeKit）。
 */
public class MedievalKnightArmor extends Armor {

	{
		image = ItemSpriteSheet.MEDIEVAL_KNIGHT_ARMOR;
	}

	public MedievalKnightArmor() {
		super( 3 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 7 + 2 * lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return lvl;
	}

	/** 远程物理额外抵挡下限：1（每级+0） */
	public static int rangedDRMin( int lvl ) {
		return 1;
	}

	/** 远程物理额外抵挡上限：3 + 每级1 */
	public static int rangedDRMax( int lvl ) {
		return 3 + Math.max( 0, lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//14；首次升级-1，此后每3级-1，最低11；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 14 : Math.max( 11, 13 - lvl / 3 ) );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.2f );
	}

	@Override
	public String info() {
		String info = super.info();
		int lvl = buffedLvl();
		info += "\n" + Messages.get( this, "effect", rangedDRMin( lvl ), rangedDRMax( lvl ) );
		return info;
	}

	/**
	 * 远程物理额外抵挡钩子（Char.attack() 护甲DR扣除后调用）：
	 * 判定为远程攻击时追加随机1~(3+等级)抵挡，最低减到0（不免疫，仅减伤）。
	 */
	public static int applyRangedDR( Char attacker, Hero hero, int dmg ) {
		if (dmg <= 0){
			return dmg;
		}
		if (hero.belongings == null || !(hero.belongings.armor instanceof MedievalKnightArmor)){
			return dmg;
		}
		if (!isRangedAttack( attacker, hero )){
			return dmg;
		}
		int lvl = ((MedievalKnightArmor) hero.belongings.armor).buffedLvl();
		return Math.max( 0, dmg - Random.NormalIntRange( rangedDRMin( lvl ), rangedDRMax( lvl ) ) );
	}

	/**
	 * 远程判定（与反弹射物护甲同口径）：
	 * 英雄攻击者按投掷/弓射武器判定；非英雄攻击者以“与英雄不相邻”判定为远程弹道。
	 */
	public static boolean isRangedAttack( Char attacker, Hero hero ) {
		if (attacker instanceof Hero){
			Hero h = (Hero) attacker;
			if (h.belongings.thrownWeapon != null){
				return true;
			}
			com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon w = h.belongings.weapon();
			return w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon
					|| w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow;
		}
		return Dungeon.level != null && !Dungeon.level.adjacent( attacker.pos, hero.pos );
	}
}