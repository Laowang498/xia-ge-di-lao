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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 破损剑柄：1 阶近战武器。
 * 只有一个剑柄和剑根的剑。基础伤害 1~9、力量需求 10；每级 +1 最低 / +1 最高伤害。
 * 售价随深度决定：75 + (深度-1)×7，封顶 180（升级按每级 +15 计入，同样封顶）。
 * 可与破损刃在炼金锅合成英雄圣剑（等级继承）。
 */
public class BrokenSwordHilt extends MeleeWeapon {

	{
		image = ItemSpriteSheet.BROKEN_HILT_WEP;
		tier = 1;
	}

	//本武器不提供决斗家武技：隐藏武技按钮，避免出现 NO TEXT 的无效按钮
	@Override
	public boolean hasDuelistAbility(){
		return false;
	}

	@Override
	public int min(int lvl) {
		return 1 + lvl;
	}

	@Override
	public int max(int lvl) {
		return 9 + lvl;
	}

	@Override
	public int STRReq(int lvl) {
		return 10;
	}

	//售价：75 + (深度-1)×7 + 15×等级，封顶 180
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.0f );
	}
}
