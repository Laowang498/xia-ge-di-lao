/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 忍者飞刀：4 阶投掷武器。
 *   - 基础伤害 7~19（每级 +1 / +4）
 *   - 力量需求固定 15
 *   - 每 10 次使用损坏一件；每级最大耐久 +4
 *   - 升级时数量 <3 则 +1（否则回到默认 3）
 *   - 使用时不破除隐身；隐身状态下投掷命中附加 +2 穿甲（穿甲在 Char.attack 中结算）
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.missiles;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class NinjaThrowingKnife extends MissileWeapon {

	{
		image = ItemSpriteSheet.NINJA_THROWING_KNIFE;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.2f;

		bones = false;

		tier = 4;
		baseUses = 10;
	}

	// ==================== 数值 ====================

	@Override
	public int min(int lvl) {
		return 7 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 19 + 4 * lvl;
	}

	// 力量需求固定 15
	@Override
	public int STRReq(int lvl) {
		return 15;
	}

	// 每级最大耐久 +4
	@Override
	public float maxDurability() {
		return maxDurability(level());
	}

	/** 指定等级下的最大耐久（供升级页面显示 from → to 变化）。 */
	public float maxDurability(int lvl) {
		return MAX_DURABILITY + affixDurability + 4 * lvl;
	}

	// 使用时保留隐身（悄无声息地猎杀）
	@Override
	public boolean breaksInvisibility() {
		return false;
	}

	// 售价：600（+0）~ 900（封顶）
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.2f );
	}

	// ==================== 升级 ====================

	@Override
	public Item upgrade() {
		return upgrade(false);
	}

	@Override
	public Item upgrade(boolean enchant) {
		int before = quantity();
		Item result = super.upgrade(enchant);
		// 升级时数量 <3 则 +1，否则回到满额（3）
		if (before < defaultQuantity()) {
			quantity = before + 1;
		} else {
			quantity = defaultQuantity();
		}
		durability = maxDurability();
		return result;
	}
}