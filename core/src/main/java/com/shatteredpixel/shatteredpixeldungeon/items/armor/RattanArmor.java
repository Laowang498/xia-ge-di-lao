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
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 藤甲：4阶盔甲。
 * +0抵挡1~6, 每级max+2、每5级min+1, 力量需求12(首次升级后-1)。
 * 特性:[近战]受到<=1点的近战攻击伤害变为0; [免伤值]额外抵挡等级/2点(至多3)伤害;
	 * [火焰]受到火焰伤害翻倍; [轻盈]无速度惩罚。
 */
public class RattanArmor extends Armor {

	{
		image = ItemSpriteSheet.RATTAN_ARMOR;
	}

	public RattanArmor() {
		super( 4 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 6 + 2 * lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		//每5级增加1点最小防御
		return 1 + lvl / 5;
	}

	@Override
	public int STRReq( int lvl ) {
		//基础12，首次升级后-1；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl >= 1 ? 11 : 12 );
	}

	/** 免伤值：每2级+1，至多3点（作为额外抵挡，作用于非近战伤害） */
	public static int immuneValue( int lvl ) {
		return Math.min( 3, lvl / 2 );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.5f );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", immuneValue( buffedLvl() ) );
		return info;
	}

	/**
	 * 受击时处理藤甲效果：近战<=1伤害归零、火焰翻倍、免伤值额外抵挡。
	 * @return 0 表示完全格挡近战攻击（调用方应停止本次结算）
	 */
	public static int onDamage( Hero hero, int dmg, Object src ) {
		RattanArmor rattan = hero.belongings.armor instanceof RattanArmor
				? (RattanArmor) hero.belongings.armor : null;
		if (rattan == null){
			return dmg;
		}
		if (dmg <= 0){
			return dmg;
		}
		//近战攻击（攻击者相邻）：<=1伤害变为0
		if (src instanceof Char && Dungeon.level.adjacent( ((Char) src).pos, hero.pos ) && dmg <= 1){
			return 0;
		}
		//火焰伤害翻倍
		boolean fire = src instanceof Fire;
		if (fire){
			dmg *= 2;
		}
		//免伤值：额外抵挡（非近战伤害）
		int immune = immuneValue( rattan.buffedLvl() );
		if (immune > 0){
			dmg = Math.max( 0, dmg - immune );
		}
		return dmg;
	}
}