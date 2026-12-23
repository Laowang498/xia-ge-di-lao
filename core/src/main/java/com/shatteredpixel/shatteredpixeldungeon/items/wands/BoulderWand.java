/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨石法杖（BoulderWand，自定义法杖）：
 * - 释放后整条弹道被绿色标记，下一回合沿路径逐格落石
 * - 物理伤害 10+3×等级 ~ 15+6×等级，命中后眩晕 2 回合并击落全部护盾
 * - 地形改造见 BoulderFall
 * - 充能：基础 2 层，每级 +1，封顶 4
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.wands;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.BoulderFall;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.MagesStaff;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.ArrayList;

public class BoulderWand extends Wand {

	/** 基础充能层数。 */
	private static final int BASE_CHARGES = 2;
	/** 充能上限。 */
	private static final int CHARGE_CAP = 4;

	/** 落石伤害下限 / 上限。 */
	public static int min( int level ) {
		return 10 + 3 * Math.max( 0, level );
	}

	public static int max( int level ) {
		return 15 + 6 * Math.max( 0, level );
	}

	{
		image = ItemSpriteSheet.BOULDER_WAND;
	}

	@Override
	public int initialCharges() {
		return BASE_CHARGES;
	}

	@Override
	public int maxChargeCap() {
		return CHARGE_CAP;
	}

	@Override
	public void updateLevel() {
		maxCharges = Math.min( initialCharges() + level(), CHARGE_CAP ) + affixChargeCapBonus();
		curCharges = Math.min( curCharges, maxCharges );
	}

	@Override
	public void onZap( Ballistica bolt ) {

		ArrayList<Integer> path = new ArrayList<>();
		for ( int cell : bolt.path ) {
			if ( cell != curUser.pos ) path.add( cell );
		}

		if ( path.isEmpty() ) return;

		int[] cells = new int[path.size()];
		for ( int i = 0; i < cells.length; i++ ) {
			cells[i] = path.get( i );
			//整条路径绿色标记（玩家技能口径）
			GameScene.targetedCell( cells[i], TargetedCell.COLOR_PLAYER, 1f );
		}

		//下一回合开始逐格落石
		Buff.append( curUser, BoulderFall.class, 1f ).set( cells, buffedLvl() );
	}

	@Override
	public void onHit( MagesStaff staff, Char attacker, Char defender, int damage ) {
		//内嵌为魔杖时无额外近战效果
	}

	@Override
	public String statsDesc() {
		return Messages.get( this, "stats_desc", min( level() ), max( level() ) );
	}

	@Override
	public String upgradeStat1( int level ) {
		return Messages.get( this, "upgrade_stat_1", min( level ), max( level ) );
	}
}
