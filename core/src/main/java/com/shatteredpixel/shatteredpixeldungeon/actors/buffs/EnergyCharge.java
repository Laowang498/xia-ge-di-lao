/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Energy charge for custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

/**
 * 能量胸甲的能量核心充能进度（0~100）。
 * 默认：每2回合+5（约40回合充满）；充满后 ready()。
 * （公式：每5回合一个完整恢复段；基础每2回合恢复5%，获得充能强化时每2回合额外+5%——此处暂按基础实现）
 */
public class EnergyCharge extends Buff {

	private int progress = 0;
	private int ticks = 0;

	private static final String PROGRESS = "progress";
	private static final String TICKS    = "ticks";

	@Override
	public boolean act() {
		ticks++;
		if (ticks >= 2){
			ticks = 0;
			progress = Math.min( 100, progress + 5 );
		}
		spend( TICK );
		return true;
	}

	public boolean ready(){
		return progress >= 100;
	}

	/** 当前充能进度（0~100），供能量胸甲在物品格角标显示。 */
	public int progress(){
		return progress;
	}

	public void reset(){
		progress = 0;
		ticks = 0;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( PROGRESS, progress );
		bundle.put( TICKS, ticks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		progress = bundle.getInt( PROGRESS );
		ticks = bundle.getInt( TICKS );
	}
}