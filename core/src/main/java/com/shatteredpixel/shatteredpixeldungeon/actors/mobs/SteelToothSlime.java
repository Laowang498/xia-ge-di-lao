/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 钢牙史莱姆（稀有怪，仅"词条挑战"模式出现）：
 * - 出现：第 4 层，开启词条挑战(AFFIX_CHALLENGE)时，每条史莱姆槽位 22% 概率替换为本怪（同层最多 2 只）；
 *         混沌地牢第 4 层同样生效。见 MobSpawner。
 * - 数据：与史莱姆一致（防御/命中/经验/移速/伤害软化全继承），仅：
 *     生命值 15（原版 20 - 5）；攻击力 3~8（原版 2~5，最小+1 / 最大+3）。
 * - 特性：造成实际伤害时恢复自身 2 点血量（护盾全吸收/被格挡=未造成实际伤害 → 不回血）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.SteelToothSlimeSprite;
import com.watabou.utils.Random;

public class SteelToothSlime extends Slime {

	/** 每次造成实际伤害回复的生命值。 */
	public static final int LIFESTEAL_HEAL = 2;

	{
		spriteClass = SteelToothSlimeSprite.class;

		//原版史莱姆 20 - 5
		HP = HT = 15;
		//其余（defenseSkill=5 / EXP=4 / maxLvl=9 / lootChance=0.2 / 伤害软化）全部继承 Slime
	}

	//原版 2~5 → 最小 +1、最大 +3
	@Override
	public int damageRoll() {
		return Random.NormalIntRange( 3, 8 );
	}

	@Override
	public int attackSkill( Char target ) {
		return 12;
	}

	/**
	 * 造成实际伤害时回血：单参 attack(Char) 是 final，故覆写 4 参版本（项目通用扩展点）。
	 * 以命中前后敌人 HP 差值判定"实际伤害"，护盾全吸收/被格挡时差值为 0 → 不回血。
	 */
	@Override
	public boolean attack( Char enemy, float dmgMulti, float dmgBonus, float accMulti ) {
		if (enemy == null) {
			return false;
		}
		int hpBefore = enemy.HP;
		boolean result = super.attack( enemy, dmgMulti, dmgBonus, accMulti );

		if (enemy.HP < hpBefore && isAlive()) {
			int heal = HeavyWound.reduceHeal( this, LIFESTEAL_HEAL );
			if (heal > 0 && HP < HT) {
				int healed = Math.min( heal, HT - HP );
				HP += healed;
				if (sprite != null && sprite.visible) {
					sprite.showStatusWithIcon( CharSprite.POSITIVE, Integer.toString( healed ), FloatingText.HEALING );
				}
			}
		}
		return result;
	}
}