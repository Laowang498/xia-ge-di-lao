/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

import java.util.ArrayList;

/**
 * 奇妙的魔弹（饰品）：
 * 吸收诅咒的力量让你变得更强。每装备 1 件诅咒物品：
 * 法术增幅 +5%、攻击力 +1（随饰品等级放大；0 级 +5%/+1，3 级 +20%/+4）。
 * 只统计已穿戴槽位（武器/护甲/神器/副手/戒指/第二武器），背包内物品不计，饰品自身也不计。
 */
public class OddMagicBullet extends Trinket {

	/** 每级、每件诅咒物品提供的法术增幅（百分比）。 */
	public static final int MAGIC_PER_LEVEL = 5;
	/** 每级、每件诅咒物品提供的攻击力。 */
	public static final int ATTACK_PER_LEVEL = 1;

	{
		image = ItemSpriteSheet.ODD_MAGIC_BULLET;
	}

	@Override
	protected int upgradeEnergyCost() {
		//与其他饰品一致：6 -> 6(12) -> 8(20) -> 10(30)
		return 6 + 2 * level();
	}

	@Override
	public String statsDesc() {
		int lvl = buffedLvl();
		int count = cursedEquippedCount();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", count,
					MAGIC_PER_LEVEL * (lvl + 1), ATTACK_PER_LEVEL * (lvl + 1));
		} else {
			return Messages.get(this, "typical_stats_desc", count,
					MAGIC_PER_LEVEL, ATTACK_PER_LEVEL);
		}
	}

	/** 当前已穿戴的诅咒物品数量（背包不计，未鉴定但实际诅咒的计入）。 */
	public static int cursedEquippedCount() {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) {
			return 0;
		}

		ArrayList<Item> equipped = new ArrayList<>(6);
		addDistinct(equipped, hero.belongings.weapon());
		addDistinct(equipped, hero.belongings.armor());
		addDistinct(equipped, hero.belongings.artifact());
		addDistinct(equipped, hero.belongings.misc());
		addDistinct(equipped, hero.belongings.ring());
		addDistinct(equipped, hero.belongings.secondWep());

		int count = 0;
		for (Item item : equipped) {
			if (item.cursed) {
				count++;
			}
		}
		return count;
	}

	private static void addDistinct(ArrayList<Item> list, Item item) {
		if (item == null) {
			return;
		}
		for (Item existing : list) {
			if (existing == item) {
				return;
			}
		}
		list.add(item);
	}

	/** 当前等级下、所有已穿戴诅咒物品提供的法术增幅合计（百分比）。 */
	public static int magicBonusPercent() {
		int level = trinketLevel(OddMagicBullet.class);
		if (level < 0) {
			return 0;
		}
		return cursedEquippedCount() * MAGIC_PER_LEVEL * (level + 1);
	}

	/** 当前等级下、所有已穿戴诅咒物品提供的攻击力合计。 */
	public static int attackBonus() {
		int level = trinketLevel(OddMagicBullet.class);
		if (level < 0) {
			return 0;
		}
		return cursedEquippedCount() * ATTACK_PER_LEVEL * (level + 1);
	}
}
