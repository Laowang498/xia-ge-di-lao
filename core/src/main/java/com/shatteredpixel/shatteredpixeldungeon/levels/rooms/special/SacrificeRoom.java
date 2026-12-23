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

package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special;

import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.SacrificialFire;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

public class SacrificeRoom extends SpecialRoom {

	@Override
	public int minWidth() { return 7; }
	public int minHeight() { return 7; }

	@Override
	public void paint(Level level) {
		Painter.fill( level, this, Terrain.WALL );
		Painter.fill( level, this, 1, Terrain.CHASM );

		Point c = center();
		Door door = entrance();
		if (door.x == left || door.x == right) {
			if (door.y == c.y) c.y += Random.Int(2) == 0 ? -1 : +1;
			Point p = Painter.drawInside( level, this, door, Math.abs( door.x - c.x ) - 2, Terrain.EMPTY_SP );
			for (; p.y != c.y; p.y += p.y < c.y ? +1 : -1) {
				Painter.set( level, p, Terrain.EMPTY_SP );
			}
		} else {
			if (door.x == c.x) c.x += Random.Int(2) == 0 ? -1 : +1;
			Point p = Painter.drawInside( level, this, door, Math.abs( door.y - c.y ) - 2, Terrain.EMPTY_SP );
			for (; p.x != c.x; p.x += p.x < c.x ? +1 : -1) {
				Painter.set( level, p, Terrain.EMPTY_SP );
			}
		}

		//we add four statues to give some cover from ranged enemies
		Point statue = new Point(c);
		statue.x -= 2;
		if (statue.x > left) Painter.set( level, statue, Terrain.STATUE );
		statue.x += 2; statue.y -= 2;
		if (statue.y > top) Painter.set( level, statue, Terrain.STATUE );
		statue.y += 2; statue.x += 2;
		if (statue.x < right) Painter.set( level, statue, Terrain.STATUE );
		statue.x -= 2; statue.y += 2;
		if (statue.y < bottom) Painter.set( level, statue, Terrain.STATUE );

		Painter.fill( level, c.x - 1, c.y - 1, 3, 3, Terrain.EMBERS );
		Painter.set( level, c, Terrain.PEDESTAL );

		Blob.seed( level.pointToCell(c), 6 + Dungeon.depth * 4, SacrificialFire.class, level ).setPrize(prize(level));

		//达克摩斯之剑（2026-10-29）：祭坛台座额外 15% 生成。
		//保留献祭之火与原献祭奖励；全局唯一（按种子每局最多一把），生成成功即置位并随档持久化。
		if (!Dungeon.damoclesSpawned && Random.Float() < DAMOCLES_CHANCE) {
			int cell = level.pointToCell( c );
			level.drop( new com.shatteredpixel.shatteredpixeldungeon.items.DamoclesSword(), cell );
			Dungeon.damoclesSpawned = true;
		}

		door.set( Door.Type.EMPTY );
	}

	/** 达克摩斯之剑：祭坛房额外生成概率（独立于献祭之火奖励） */
	public static final float DAMOCLES_CHANCE = 0.15f;

	/** 锯刃血剑：祭坛献祭事件的额外获取概率 */
	public static final float BLOOD_SWORD_CHANCE = 0.20f;

	/** 黑暗骑士之甲：祭坛献祭事件的额外获取概率 */
	public static final float DARK_KNIGHT_ARMOR_CHANCE = 0.01f;

	/** 亚托克斯之剑：祭坛献祭事件的额外获取概率（需已通过克苏鲁武器解锁池解锁，2026-11-11） */
	public static final float AATROX_SWORD_CHANCE = 0.01f;

	@SuppressWarnings({"unchecked"})
	public static Item prize( Level level ) {

		//亚托克斯之剑：1% 独立获取途径（先于黑暗骑士之甲判定，未解锁则跳过）
		if (com.shatteredpixel.shatteredpixeldungeon.MetaProgress.isWeaponUnlocked(
				com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.class.getSimpleName())
				&& Random.Float() < AATROX_SWORD_CHANCE){
			return com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.AatroxSword.createForDrop();
		}

		//黑暗骑士之甲：1% 独立获取途径（先于锯刃血剑判定）
		if (Random.Float() < DARK_KNIGHT_ARMOR_CHANCE){
			com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkKnightArmor armor =
					new com.shatteredpixel.shatteredpixeldungeon.items.armor.DarkKnightArmor();
			armor.random();
			return armor;
		}

		//锯刃血剑：额外概率直接作为祭坛奖励（无视花园解锁门控，属独立获取途径）
		Weapon prize;
		if (Random.Float() < BLOOD_SWORD_CHANCE){
			prize = new com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SawtoothBloodSword();
		} else {
			//1 floor set higher than normal
			prize = Generator.randomWeapon( (Dungeon.depth / 5) + 1);
		}

		if (Challenges.isItemBlocked(prize)){
			return new Gold().random();
		}

		//always generate the curse to prevent parchment scrap from altering levelgen
		Weapon.Enchantment curse = Weapon.Enchantment.randomCurseFor(prize);

		//if it isn't already cursed, give it a free upgrade
		if (!prize.cursed){
			prize.upgrade();
			//curse the weapon, unless it has a glyph
			if (!prize.hasGoodEnchant()){
				prize.enchant(curse);
			}
		}
		prize.cursed = prize.cursedKnown = true;

		return prize;
	}

}
