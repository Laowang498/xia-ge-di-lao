/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 寒霜附魔·冰雪结晶形态：就是原版「寒霜附魔」（Chilling）之上再加一层。
 * 1) 原版效果：命中按概率给目标附加 Chill（冻伤）；
 * 2) 额外层：目标已处于 Chill（或 Frost 冰冻）时，追加 1~2 点真实伤害；被冰冻则翻倍（2~4）。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.watabou.utils.Random;

public class SnowCrystalChilling extends Chilling {

	@Override
	public int proc( Weapon weapon, Char attacker, Char defender, int damage ) {

		//原版寒霜：按概率冻伤（Chill），返回值不变
		damage = super.proc( weapon, attacker, defender, damage );

		//额外层：目标处于冻伤/冰冻时追加真实伤害（冰冻翻倍）
		if (defender.isAlive()) {
			boolean frozen = defender.buff( Frost.class ) != null;
			boolean chilled = frozen || defender.buff( Chill.class ) != null;
			if (chilled) {
				int extra = Random.IntRange( 1, 2 );
				if (frozen) extra *= 2;

				//真伤口径：直接 damage() 绕过护甲——DR 是攻击侧在 Char.attack 里结算的
				//（同一口径见 Weapon.java:225-241 的鞭打 / Raider.dealTrueDamage）
				defender.trueDamageFloat = true;
				try {
					defender.damage( extra, attacker );
				} finally {
					defender.trueDamageFloat = false;
				}
			}
		}

		return damage;
	}

}
