/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨石落石（BoulderFall）：巨石法杖施放后 1 回合，沿标记路径逐格落石。
 * - 物理伤害 10+3×等级 ~ 15+6×等级，命中后眩晕 2 回合
 * - 击落三层护盾：Barrier / ShieldBuff / ShieldPool
 * - 地形改造：水→地面；IceBlock/GiantIce 直接击碎；普通木板地面(EMPTY_SP)→悬崖（功能房除外）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.IceBlock;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.ShieldPool;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.RegularLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.secret.SecretRoom;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.SpecialRoom;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class BoulderFall extends FlavourBuff {

	private int[] cells = new int[0];
	private int lvl = 0;
	private int index = 0;

	/** 设置落石路径与法杖等级（路径格由 BoulderWand 传入）。 */
	public void set( int[] cells, int lvl ) {
		this.cells = cells == null ? new int[0] : cells;
		this.lvl = lvl;
		this.index = 0;
	}

	public int min() {
		return 10 + 3 * lvl;
	}

	public int max() {
		return 15 + 6 * lvl;
	}

	@Override
	public boolean act() {

		if ( cells == null || index >= cells.length ) {
			detach();
			return true;
		}

		//逐格落石：每次只结算一格，间隔 0.05 回合
		int cell = cells[index++];
		if ( Dungeon.level.insideMap( cell ) ) {
			CellEmitter.get( cell ).start( Speck.factory( Speck.ROCK ), 0.07f, 10 );
			Char ch = Actor.findChar( cell );
			if ( ch != null && ch.alignment == Char.Alignment.ENEMY ) {
				ch.damage( Random.NormalIntRange( min(), max() ), this );
				Buff.prolong( ch, Paralysis.class, 2f );
				stripShield( ch );
			}
			affectCell( cell );
			GameScene.updateMap( cell );
		}

		PixelScene.shake( 3, 0.7f );
		Sample.INSTANCE.play( Assets.Sounds.ROCKS );

		if ( index >= cells.length ) {
			detach();
			return true;
		}

		spend( 0.05f );
		return true;
	}

	/** 击落三层护盾：Barrier / 其它 ShieldBuff 子类 / ShieldPool。 */
	private void stripShield( Char ch ) {
		//Barrier 本身是 ShieldBuff 子类；一次性摘掉全部 ShieldBuff 实例（含 Baron 盾等）
		for ( Buff b : new ArrayList<>( ch.buffs() ) ) {
			if ( b instanceof ShieldBuff ) b.detach();
		}

		if ( ch instanceof Mob ) {
			ShieldPool pool = ((Mob) ch).shieldPool();
			if ( pool != null && !pool.broken() ) pool.shatter();
		}
	}

	/** 地形改造。 */
	private void affectCell( int cell ) {
		int terrain = Dungeon.level.map[cell];

		//水 → 地面
		if ( terrain == Terrain.WATER ) {
			Level.set( cell, Terrain.EMPTY );
			terrain = Dungeon.level.map[cell];
		}

		//冰：直接击碎（GiantIce 继承 IceBlock）
		Char ch = Actor.findChar( cell );
		if ( ch instanceof IceBlock ) {
			ch.die( null );
		}

		//普通木板地面 → 悬崖（功能房/非标准层不塌）
		if ( terrain == Terrain.EMPTY_SP && !isProtectedRoom( cell ) ) {
			Level.set( cell, Terrain.CHASM );
		}

		Dungeon.level.updateCellFlags( cell );
	}

	/**
	 * 功能房保护：特殊房/密室不塌。
	 * 非 RegularLevel（无房间列表）保守返回 true，不进行坍塌。
	 */
	private boolean isProtectedRoom( int cell ) {
		if ( !(Dungeon.level instanceof RegularLevel) ) return true;

		int w = Dungeon.level.width();
		Point p = new Point( cell % w, cell / w );
		for ( Room r : ((RegularLevel) Dungeon.level).rooms() ) {
			if ( r.inside( p ) && (r instanceof SpecialRoom || r instanceof SecretRoom) ) {
				return true;
			}
		}
		return false;
	}

	//==================== 序列化 ====================

	private static final String CELLS = "cells";
	private static final String LEVEL = "lvl";
	private static final String INDEX = "index";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( CELLS, cells );
		bundle.put( LEVEL, lvl );
		bundle.put( INDEX, index );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		cells = bundle.getIntArray( CELLS );
		lvl = bundle.getInt( LEVEL );
		index = bundle.getInt( INDEX );
	}
}
