/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 雪原哥布林（SnowGoblin）：雪原层（下水道主题变体）替换蛇的基础怪。
 * 美术来自 Tiny Fantasy 的 BasicGoblin 素材，本体保留（绿皮/红眼/木棍/手脚），
 * 仅把衣服重上「白色厚衣服」并在头顶加「白色小帽」。
 *
 * 数值（用户口径）：血量 12 / 攻击 1~5 / 防御 0~3 / 闪避 3 / 命中 9 / 经验 2 / 上限 5；
 * 掉落：20% 随机种子。无主动技能，不飞行（照常受冰面 +50% 移速与雪原严寒影响）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SnowGoblinSprite;
import com.watabou.utils.Random;

public class SnowGoblin extends Mob {

	{
		spriteClass = SnowGoblinSprite.class;

		HP = HT = 12;
		defenseSkill = 3;      //闪避

		EXP = 2;
		maxLvl = 5;

		loot = Generator.Category.SEED;   //随机种子
		lootChance = 0.20f;               //20%
	}

	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 1, 5 );   //攻击力
	}

	@Override
	public int attackSkill( Char target ) {
		return 9;              //命中
	}

	@Override
	public int drRoll() {
		return super.drRoll() + Random.NormalIntRange( 0, 3 );   //防御
	}
}
