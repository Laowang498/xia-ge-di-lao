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

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 反弹射物护甲：3阶盔甲。
 * +0抵挡0~6, 每级min+1、max+1, 力量需求14（首次-1，每3级-1，最低10）。
 * 特性:[充能守护]初始2层充能（每3级+1上限，至多+4）；受到弹射物或魔法飞弹攻击伤害时
 * 消耗1层使该伤害无效；每次升级恢复满层，每次进入新楼层恢复满层。
 */
public class ProjectileGuardArmor extends Armor {

	{
		image = ItemSpriteSheet.PROJECTILE_GUARD_ARMOR;
	}

	public ProjectileGuardArmor() {
		super( 3 );
	}

	/** 剩余充能层数 */
	private int charges = 0;

	private static final String CHARGES = "pg_charges";

	/** 当前等级充能上限：2 + 每3级+1（至多+4） */
	public int chargeMax( int lvl ) {
		return 2 + Math.min( 4, lvl / 3 );
	}

	/** 当前等级充能上限（buffed） */
	public int chargeMax() {
		return chargeMax( buffedLvl() );
	}

	/** 剩余充能 */
	public int charges() {
		return charges;
	}

	@Override
	public int DRMax( int lvl ) {
		return 6 + lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//14；首次-1，每3级-1，最低10；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 14 : Math.max( 10, 13 - lvl / 3 ) );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.4f );
	}

	@Override
	public Item upgrade( boolean inscribe ) {
		Item it = super.upgrade( inscribe );
		//升级恢复满层
		charges = chargeMax();
		return it;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHARGES, charges );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		charges = bundle.getInt( CHARGES );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect", charges, chargeMax() );
		return info;
	}

	/**
	 * 远程弹道拦截钩子（Char.attack() DR扣除点调用）：
	 * 判定攻击方本次为远程攻击（英雄投掷/弓射，或攻击方与英雄不相邻），
	 * 命中时若穿戴且有充能则消耗1层返回true（伤害置0）。
	 */
	public static boolean tryRangedBlock( Hero hero, com.shatteredpixel.shatteredpixeldungeon.actors.Char attacker ) {
		boolean ranged = false;
		if (attacker instanceof Hero){
			Hero h = (Hero) attacker;
			if (h.belongings.thrownWeapon != null){
				ranged = true;
			} else {
				com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon w = h.belongings.weapon();
				if (w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles.MissileWeapon
						|| w instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.SpiritBow){
					ranged = true;
				}
			}
		}
		//非英雄攻击者（怪物远程）：以非相邻位置判定为远程弹道
		if (!ranged && com.shatteredpixel.shatteredpixeldungeon.Dungeon.level != null
				&& !com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.adjacent( attacker.pos, hero.pos )){
			ranged = true;
		}
		if (!ranged) return false;
		return tryBlock( hero );
	}

	/**
	 * 弹射物/魔弹拦截钩子：穿戴且有充能时消耗1层返回true（伤害置0）。
	 */
	public static boolean tryBlock( Hero hero ) {
		if (hero.belongings == null || !(hero.belongings.armor instanceof ProjectileGuardArmor)) return false;
		ProjectileGuardArmor armor = (ProjectileGuardArmor) hero.belongings.armor;
		if (armor.charges > 0) {
			armor.charges--;
			return true;
		}
		return false;
	}

	/** 进入新楼层：充能回满（仅真正的新楼层，宝库往返不算） */
	public static void refillOnNewFloor( Hero hero ) {
		if (hero != null && hero.belongings != null && hero.belongings.armor instanceof ProjectileGuardArmor){
			((ProjectileGuardArmor) hero.belongings.armor).charges =
					((ProjectileGuardArmor) hero.belongings.armor).chargeMax();
		}
	}
}