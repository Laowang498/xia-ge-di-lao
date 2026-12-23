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

package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 变化之剑：4阶近战武器（标签设定）。
 * 属性由种子随机决定且每局固定（均匀随机）：最低伤害基础 1~5、最高伤害基础 7~50、力量需求 10~16、等级 0~5。
 * 最高伤害采用加权分布：7~19 权重 1.0，20~39 权重 0.2（20及以上概率降低80%），40~50 权重 0.1（40及以上概率降低90%）。
 * 面板伤害随等级成长：最低伤害 = 基础值 + lvl/2，最高伤害 = 基础值 + lvl。
 * 必定携带一个随机附魔（15% 概率为诅咒附魔）。
 * 商店售价 200~300。
 */
public class SwordOfChange extends MeleeWeapon {

	{
		image = ItemSpriteSheet.CHANGING_SWORD;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1f;

		tier = 4;
	}

	//武技：原版剑类「顺劈」
	@Override
	public String targetingPrompt() {
		return Messages.get(this, "prompt");
	}

	@Override
	protected void duelistAbility(Hero hero, Integer target) {
		int dmgBoost = augment.damageFactor(5 + buffedLvl());
		Sword.cleaveAbility(hero, target, 1, dmgBoost, this);
	}

	@Override
	public String abilityInfo() {
		int dmgBoost = levelKnown ? 5 + buffedLvl() : 5;
		if (levelKnown){
			return Messages.get(this, "ability_desc",
					augment.damageFactor(min() + dmgBoost), augment.damageFactor(max() + dmgBoost));
		} else {
			return Messages.get(this, "typical_ability_desc", min(0) + dmgBoost, max(0) + dmgBoost);
		}
	}

	public String upgradeAbilityStat(int level) {
		int dmgBoost = 5 + level;
		return augment.damageFactor(min(level) + dmgBoost) + "-" + augment.damageFactor(max(level) + dmgBoost);
	}

	//随机属性(按种子生成后序列化保存，保证每局固定)
	public int minDmg = 0;
	public int maxDmg = 0;
	public int strReq = 0;
	public int price = 0;

	private static final String MIN_DMG = "min_dmg";
	private static final String MAX_DMG = "max_dmg";
	private static final String STR_REQ = "str_req";
	private static final String PRICE   = "price";

	@SuppressWarnings({"unchecked"})
	//确保属性与附魔已随机生成（幂等）
	protected void ensure(){
		if (minDmg > 0) return;

		//随机基础伤害（均匀随机）
		minDmg = Random.IntRange(1, 5);      //最低伤害基础值 1~5
		maxDmg = rollMaxDmg();               //最高伤害基础值 7~50（高档位概率衰减）
		strReq = Random.IntRange(10, 16);    //力量需求 10~16
		price  = Random.IntRange(200, 300);  //商店售价 200~300

		//随机升级等级 0~5
		level(Random.IntRange(0, 5));

		//必定附魔：15% 概率为随机诅咒附魔，否则为随机正向附魔
		if (Random.Float() < 0.15f){
			enchant(Enchantment.randomCurseFor(this));
			cursed = true;
		} else {
			enchant(Enchantment.randomFor(this));
		}
	}

	//最高伤害基础值的加权随机（含端点分档）：
	//  7~19  权重 1.0
	//  20~39 权重 0.2（20及以上概率降低80%）
	//  40~50 权重 0.1（40及以上概率降低90%）
	private static int rollMaxDmg(){
		float[] weights = new float[44]; //7~50 共 44 个取值
		for (int i = 0; i < weights.length; i++){
			int v = 7 + i;
			if (v >= 40)      weights[i] = 0.1f;
			else if (v >= 20) weights[i] = 0.2f;
			else              weights[i] = 1f;
		}
		return 7 + Random.chances(weights);
	}

	@Override
	public int min(int lvl) {
		ensure();
		//最低伤害基础值(1~5) + 每2级下限+1
		return minDmg + lvl/2;
	}

	@Override
	public int max(int lvl) {
		ensure();
		//最高伤害基础值(7~50) + 每级上限+1
		return maxDmg + lvl;
	}

	@Override
	public int STRReq(int lvl) {
		ensure();
		return strReq;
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
		bundle.put(MIN_DMG, minDmg);
		bundle.put(MAX_DMG, maxDmg);
		bundle.put(STR_REQ, strReq);
		bundle.put(PRICE, price);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		minDmg = bundle.getInt(MIN_DMG);
		maxDmg = bundle.getInt(MAX_DMG);
		strReq = bundle.getInt(STR_REQ);
		price = bundle.getInt(PRICE);
	}
}
