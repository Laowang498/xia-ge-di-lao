/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 神秘胶囊永久属性读取器（2026-10-29）。
 * 胶囊不是装备词条，但和词条一样需要被战斗/面板统一读取。
 * 所有读取仅对当前英雄生效；hero 为空时返回 0，避免怪物/召唤物吃到玩家永久属性。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.hero;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;

public final class CapsuleStats {

	private CapsuleStats(){
		//工具类：禁止实例化
	}

	private static Hero hero(){
		return Dungeon.hero;
	}

	/** 蓝色胶囊：永久攻速百分比（±5/颗）。 */
	public static int attackSpeedPercent(){
		Hero h = hero();
		return h == null ? 0 : h.capsuleAttackSpeed;
	}

	/** 灰色胶囊：永久防御上限（±1/颗）。只影响上限，不直接加到实际掷点。 */
	public static int defenseMaxBonus(){
		Hero h = hero();
		return h == null ? 0 : h.capsuleDefenseMax;
	}

	/** 亮绿色胶囊：永久幸运百分比（±10/颗）。 */
	public static int luckPercent(){
		Hero h = hero();
		return h == null ? 0 : h.capsuleLuck;
	}

	/** 红色胶囊：武器最大伤害永久加成（±1/颗）。 */
	public static int maxDamageBonus(){
		Hero h = hero();
		return h == null ? 0 : h.capsuleMaxDamage;
	}
}
