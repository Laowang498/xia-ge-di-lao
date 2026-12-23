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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;

/**
 * 全能护甲：5阶盔甲（七彩宝石铸成，极稀有）。
 * 物理 +0抵挡0~7（每级min+1、max+1）；额外抵抗魔法/火焰/电流伤害。
 * 力量需求18（首次-1，每2级-1，最低12）；无售价（永不进入商店）。
 * 魔法：1~6（每级max+1、每2级min+1）；火焰/电流：1~2（每2级max+1、每3级min+1）。
 * 来源：21层小恶魔(Imp)商店奖励池 / 金箱类5阶产出0.2%改写 / 次级BOSS库房金箱2%改写。
 */
public class PrismaticArmor extends Armor {

	{
		image = ItemSpriteSheet.PRISMATIC_ARMOR;
	}

	public PrismaticArmor() {
		super( 5 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 7 + lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return lvl;
	}

	/** 魔法抵挡上限：6 + 每级1 */
	public static int magicDRMax( int lvl ) {
		return 6 + lvl;
	}

	/** 魔法抵挡下限：1 + 每2级1 */
	public static int magicDRMin( int lvl ) {
		return 1 + lvl / 2;
	}

	/** 火焰/电流抵挡上限：2 + 每2级1 */
	public static int elementDRMax( int lvl ) {
		return 2 + lvl / 2;
	}

	/** 火焰/电流抵挡下限：1 + 每3级1 */
	public static int elementDRMin( int lvl ) {
		return 1 + lvl / 3;
	}

	@Override
	public int STRReq( int lvl ) {
		//18；首次-1，每2级-1，最低12；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 18 : Math.max( 12, 17 - lvl / 2 ) );
	}

	//无售价：全能护甲只能通过特殊渠道获得，绝不进入商店
	@Override
	public int value() {
		return 0;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				magicDRMin( buffedLvl() ), magicDRMax( buffedLvl() ),
				elementDRMin( buffedLvl() ), elementDRMax( buffedLvl() ),
				elementDRMin( buffedLvl() ), elementDRMax( buffedLvl() ) );
		return info;
	}

	/** 穿戴全能护甲时的魔法抵挡随机值 */
	public static int magicDrRoll( Char ch ) {
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
					(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) ch;
			if (hero.belongings != null && hero.belongings.armor instanceof PrismaticArmor){
				int lvl = ((PrismaticArmor) hero.belongings.armor).buffedLvl();
				return Random.NormalIntRange( magicDRMin( lvl ), magicDRMax( lvl ) );
			}
		}
		return 0;
	}

	/** 穿戴全能护甲时的火焰抵挡随机值 */
	public static int fireDrRoll( Char ch ) {
		if (ch instanceof com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero){
			com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero =
					(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero) ch;
			if (hero.belongings != null && hero.belongings.armor instanceof PrismaticArmor){
				int lvl = ((PrismaticArmor) hero.belongings.armor).buffedLvl();
				return Random.NormalIntRange( elementDRMin( lvl ), elementDRMax( lvl ) );
			}
		}
		return 0;
	}

	/** 穿戴全能护甲时的电流抵挡随机值 */
	public static int shockDrRoll( Char ch ) {
		//与火焰同公式
		return fireDrRoll( ch );
	}

	/**
	 * 是否为火焰伤害源（灼烧/火焰陷阱等）。
	 * 电流统一由 WandOfLightning.src 判定，见 Char.damage()。
	 */
	public static boolean isFireSource( Object src ) {
		//灼烧 DOT / 火焰陷阱等；以及元素之石火元素直接造成的火焰伤害
		return src instanceof Burning
				|| src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.elf.ElementalStoneFuncs.FireDamage;
	}

	/**
	 * 是否为电流伤害源（闪电法杖弹道）。
	 */
	public static boolean isShockSource( Object src ) {
		return src instanceof WandOfLightning;
	}
}