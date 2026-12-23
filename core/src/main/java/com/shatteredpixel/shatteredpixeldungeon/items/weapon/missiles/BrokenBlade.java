/*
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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 破损刃：2 阶投掷武器（不可叠加）。
 * 只有一个剑刃的剑。基础伤害 6~15、力量需求 12；每级 +1 最低 / +1 最高伤害。
 * 每使用 25 次损坏一件；不可叠加堆放——多把各自占用一格、独立耐久、独立升级。
 * 售价随深度决定：75 + (深度-1)×7，封顶 180（升级按每级 +15 计入，同样封顶）。
 * 可与破损剑柄在炼金锅合成英雄圣剑（等级继承）。
 */
public class BrokenBlade extends MissileWeapon {

	{
		image = ItemSpriteSheet.BROKEN_BLADE;
		tier = 2;

		//不可叠加堆放：数量恒为 1，多把各占一格
		stackable = false;
		quantity = 1;

		//每使用 25 次损坏一件
		baseUses = 25;
	}

	@Override
	public int min(int lvl) {
		return 6 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 15 + lvl;
	}

	@Override
	public int STRReq(int lvl) {
		return 12;
	}

	@Override
	public int defaultQuantity() {
		return 1;
	}

	//不可叠加：不显示数量角标
	@Override
	public String status() {
		return null;
	}

	//售价：75 + (深度-1)×7 + 15×等级，封顶 180
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.0f );
	}
}
