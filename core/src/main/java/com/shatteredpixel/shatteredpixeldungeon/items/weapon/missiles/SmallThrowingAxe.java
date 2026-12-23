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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 小投斧（3阶投掷武器）
 * - 数值：5~14，力量需求14（标准13+1）；每级+1最小/+3最大
 * - 耐久：每件使用7次（baseUses=7）；每级耐久上限+6
 * - 升级：完全修复整组（耐久与数量全满，预填到新上限）
 * - 特性：盾牌对该武器的削减降低25%（隐藏；相对口径：削减80%→60%，
 *   见 ShieldPool.rangedRatioFor）
 * - 价格：购买/出售均为同阶投掷武器的85%
 */
public class SmallThrowingAxe extends MissileWeapon {

	{
		image = ItemSpriteSheet.SMALL_THROWING_AXE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 0.9f;

		tier = 3;
		baseUses = 7;
	}

	/** 每级耐久上限成长值 */
	public static final int DURABILITY_CAP_PER_LEVEL = 6;

	@Override
	public int min(int lvl) {
		return 5 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 14 + 3 * lvl;
	}

	@Override
	public int STRReq(int lvl) {
		//标准3阶投掷（13）+1 → 14
		return super.STRReq(lvl) + 1;
	}

	@Override
	public float maxDurability() {
		return maxDurability( Math.max( 0, trueLevel() ) );
	}

	@Override
	public float maxDurability( int trueLvl ) {
		return MAX_DURABILITY + durabilityAffixBonus() + DURABILITY_CAP_PER_LEVEL * Math.max( 0, trueLvl );
	}

	@Override
	public Item upgrade( boolean enchant ) {
		if (!bundleRestoring) {
			//升级完全修复整组：预填到升级后的新上限（等级在 super.upgrade 中+1）
			durability = maxDurability() + DURABILITY_CAP_PER_LEVEL;
			extraThrownLeft = false;
			quantity = defaultQuantity();
			if (Dungeon.hero != null){
				Buff.affect(Dungeon.hero, UpgradedSetTracker.class).levelThresholds.put(setID, trueLevel()+1);
			}
		}
		//thrown weapons don't get curse weakened
		boolean wasCursed = cursed;
		super.upgrade( enchant );
		if (wasCursed && hasCurseEnchant()){
			cursed = wasCursed;
		}
		return this;
	}

	@Override
	public Item upgrade() {
		if (!bundleRestoring) {
			durability = maxDurability() + DURABILITY_CAP_PER_LEVEL;
			extraThrownLeft = false;
			quantity = defaultQuantity();
			if (Dungeon.hero != null){
				Buff.affect(Dungeon.hero, UpgradedSetTracker.class).levelThresholds.put(setID, trueLevel()+1);
			}
		}
		return super.upgrade();
	}

	@Override
	public int value() {
		//同阶投掷武器便宜15%
		return Math.round( super.value() * 0.85f );
	}
}
