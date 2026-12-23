/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 词条挑战·BOSS 词条「镜像分裂」用的镜像单位（普通 BOSS：Tengu/DM300/矮人王）：
 * - 沿用本体外观（spriteClass），继承本体 50% 的 攻/防/命/伤 与 最大生命；
 * - 只能进行普攻（无任何技能、无阶段）；
 * - 无掉落、无经验；
 * - 挂 BossMirrorBuff 作身份标记（不再分裂、不计 Yog 阶段）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.utils.Bundle;

public class BossMirrorMob extends Mob {

	{
		EXP = 0;
		maxLvl = 0;
	}

	private int atk = 1;
	private int dmg = 1;
	private int def = 0;
	private int dr = 0;

	/** 用本体外观与 50% 属性初始化镜像。 */
	public void init( Class<? extends CharSprite> sprite, String originName, int ht, int hp, int atk, int dmg, int def, int dr ){
		this.spriteClass = sprite;
		this.originName = originName;
		this.HT = Math.max( 1, ht );
		this.HP = Math.max( 1, hp );
		this.atk = atk;
		this.dmg = dmg;
		this.def = def;
		this.dr = dr;
		this.state = HUNTING;
	}

	private String originName = null;

	@Override
	public String name(){
		return originName != null ? originName : super.name();
	}

	@Override
	public int attackSkill( Char target ){
		return atk;
	}

	@Override
	public int defenseSkill( Char enemy ){
		return def;
	}

	@Override
	public int damageRoll(){
		return dmg;
	}

	@Override
	public int drRoll(){
		return dr;
	}

	private static final String SPRITE = "sprite";
	private static final String ORIGIN_NAME = "origin_name";
	private static final String ATK = "atk";
	private static final String DMG = "dmg";
	private static final String DEF = "def";
	private static final String DR = "dr";

	@Override
	public void storeInBundle( Bundle bundle ){
		super.storeInBundle( bundle );
		bundle.put( SPRITE, spriteClass );
		if (originName != null) bundle.put( ORIGIN_NAME, originName );
		bundle.put( ATK, atk );
		bundle.put( DMG, dmg );
		bundle.put( DEF, def );
		bundle.put( DR, dr );
	}

	@SuppressWarnings({"unchecked"})
	@Override
	public void restoreFromBundle( Bundle bundle ){
		super.restoreFromBundle( bundle );
		spriteClass = bundle.getClass( SPRITE );
		originName = bundle.contains( ORIGIN_NAME ) ? bundle.getString( ORIGIN_NAME ) : null;
		atk = bundle.getInt( ATK );
		dmg = bundle.getInt( DMG );
		def = bundle.getInt( DEF );
		dr = bundle.getInt( DR );
	}
}
