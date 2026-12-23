/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原史莱姆：雪原层（下水道主题变体）替换老鼠的基础怪。
 * 美术来自 Tiny Fantasy 的 Slime 素材，重上「雪色」（近白/淡蓝/深蓝黑描边）。
 * 数值（用户口径）：血量 8 / 攻击 1~3 / 防御 0~2 / 闪避 2 / 命中 8 / 经验 1 / 上限 5；无技能、无掉落。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowSlimeSprite;
import com.watabou.utils.Random;

public class SnowSlime extends Mob {

	{
		spriteClass = SnowSlimeSprite.class;

		HP = HT = 8;
		defenseSkill = 2;      //闪避

		EXP = 1;
		maxLvl = 5;
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 3 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 8;              //命中
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 2 );   //防御
	}
}
