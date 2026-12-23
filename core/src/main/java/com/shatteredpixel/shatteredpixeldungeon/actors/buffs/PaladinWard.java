/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Buff for custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

/**
 * 圣骑士铠甲·守护：3回合内下2次受到的伤害-减免值（护盾吸收后结算，最低减到0）。
 * 由护甲在使用法杖/圣法典时施加（血量≥50%分支）；重复触发刷新为满值。
 * 状态独立保留至到期（卸甲不取消），层数耗尽或回合走完即消失。
 */
public class PaladinWard extends Buff {

	/** 剩余层数（还剩几次受伤减免） */
	private int charges = 0;
	/** 每次受伤的减免值 */
	private int reduction = 0;
	/** 剩余回合 */
	private int turns = 0;

	private static final String CHARGES   = "charges";
	private static final String REDUCTION = "reduction";
	private static final String TURNS     = "turns";

	/** 触发/刷新：2层、3回合 */
	public void set( int reduction ) {
		this.reduction = Math.max( 1, reduction );
		this.charges = 2;
		this.turns = 3;
	}

	/** 受伤结算：有层数则消耗1层并减免（最低减到0） */
	public int reduce( int dmg ) {
		if (charges > 0){
			charges--;
			return Math.max( 0, dmg - reduction );
		}
		return dmg;
	}

	@Override
	public boolean act() {
		turns--;
		if (turns <= 0 || charges <= 0){
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CHARGES, charges );
		bundle.put( REDUCTION, reduction );
		bundle.put( TURNS, turns );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		charges = bundle.getInt( CHARGES );
		reduction = bundle.getInt( REDUCTION );
		turns = bundle.getInt( TURNS );
	}
}