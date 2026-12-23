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
import com.watabou.utils.Random;

/**
 * 竹矛（2阶投掷武器）
 * - 数值：2~11，力量需求11（与2阶投掷标准一致）；每级+1最小/+2最大
 * - 耐久：每件使用10次（baseUses=10）；每级耐久上限+3
 * - 升级：不整组修复——当前耐久+3（随上限成长），数量<3时恢复1个数量
 * - 特性：投掷时25%概率穿透1个敌人，对后续敌人造成80%伤害（隐藏数值，见 MissileWeapon.intrinsicPierceCount）
 * - 价格：购买/出售均为同阶投掷武器的85%
 */
public class BambooSpear extends MissileWeapon {

	{
		image = ItemSpriteSheet.BAMBOO_SPEAR;
		hitSound = Assets.Sounds.HIT_STAB;
		hitSoundPitch = 1.1f;

		tier = 2;
		baseUses = 10;
	}

	/** 每级耐久上限成长值 */
	public static final int DURABILITY_CAP_PER_LEVEL = 3;

	@Override
	public int min(int lvl) {
		return 2 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 11 + 2 * lvl;
	}

	@Override
	protected int intrinsicPierceCount() {
		//投掷时25%概率穿透1个敌人（后续目标伤害×0.8，见 MissileWeapon.damageRoll）
		return Random.Int(4) == 0 ? 1 : 0;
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
			//竹矛升级不整组修复：上限成长+3，当前耐久同步+3；数量<3则恢复1个数量
			durability = Math.min( maxDurability() + DURABILITY_CAP_PER_LEVEL, durability + DURABILITY_CAP_PER_LEVEL );
			extraThrownLeft = false;
			if (quantity() < defaultQuantity()){
				quantity( quantity() + 1 );
			}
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
			durability = Math.min( maxDurability() + DURABILITY_CAP_PER_LEVEL, durability + DURABILITY_CAP_PER_LEVEL );
			extraThrownLeft = false;
			if (quantity() < defaultQuantity()){
				quantity( quantity() + 1 );
			}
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
