/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 亡灵术士召唤骷髅的盟友标记：
 * 仅用于把骷髅划归 ANOTHER 阵营（AllyBuff 机制），使其攻击敌方、
 * 不与其他友军互相攻击，死亡不给经验/掉落。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

public class NecromancerAlly extends AllyBuff {

	{
		type = buffType.POSITIVE;
	}
}