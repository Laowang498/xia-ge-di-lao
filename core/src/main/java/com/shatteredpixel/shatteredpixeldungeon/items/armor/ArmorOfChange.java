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

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 变化之甲：4阶护甲（标签设定）。
 * 属性由种子随机决定且每局固定：最低抵挡 1~4、最高抵挡 5~14、力量需求 10~16、等级 0~5。
 * 必定携带一个随机符文（15% 概率为诅咒符文）。
 * 商店售价 200~300。
 */
public class ArmorOfChange extends Armor {

	{
		image = ItemSpriteSheet.CHANGING_ARMOR;
	}

	//随机属性(按种子生成后序列化保存，保证每局固定)
	public int minDR = 0;
	public int maxDR = 0;
	public int strReq = 0;
	public int price = 0;

	private static final String MIN_DR = "min_dr";
	private static final String MAX_DR = "max_dr";
	private static final String STR_REQ = "str_req";
	private static final String PRICE   = "price";

	public ArmorOfChange() {
		super( 4 );
	}

	@SuppressWarnings({"unchecked"})
	//确保属性与符文已随机生成（幂等）
	protected void ensure(){
		if (minDR > 0) return;

		//随机基础抵挡(保证 max >= min)
		minDR = Random.NormalIntRange(1, 4);
		int maxBase = Random.NormalIntRange(5, 14);
		maxDR  = Math.max(minDR, maxBase);
		strReq = Random.NormalIntRange(10, 16);
		price  = Random.NormalIntRange(200, 300);

		//随机升级等级 0~5
		level(Random.NormalIntRange(0, 5));

		//必定符文：15% 概率为随机诅咒符文，否则为随机正向符文
		if (Random.Float() < 0.15f){
			inscribe(Glyph.randomCurse());
			cursed = true;
		} else {
			inscribe(Glyph.random());
		}
	}

	@Override
	public int DRMin(int lvl) {
		ensure();
		//严格按需求：无视等级取固定随机最低抵挡 1~4
		return minDR;
	}

	@Override
	public int DRMax(int lvl) {
		ensure();
		//严格按需求：无视等级取固定随机最高抵挡 5~14
		return maxDR;
	}

	@Override
	public int STRReq(int lvl) {
		ensure();
		return applyMasteryPotion( strReq );
	}

	@Override
	public Item random() {
		gemSlots.initRandom();
		ensure();
		return this;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		ensure();
		return Pricing.unified( this, tier, 1.2f );
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(MIN_DR, minDR);
		bundle.put(MAX_DR, maxDR);
		bundle.put(STR_REQ, strReq);
		bundle.put(PRICE, price);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		minDR = bundle.getInt(MIN_DR);
		maxDR = bundle.getInt(MAX_DR);
		strReq = bundle.getInt(STR_REQ);
		price = bundle.getInt(PRICE);
	}
}
