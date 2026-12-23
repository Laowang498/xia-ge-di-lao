/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 忍者刮刀：2 阶近战武器（忍者门道的堵门密器，入门款）。
 * 基础伤害 3~17、力量需求 12；每级 +1 最小 / +2 最大，首次升级 -1 力量需求，之后每 3 级 -1（至少 10）。
 *
 * 特性[孤刃]：当英雄背包内没有任何其它武器（身上只带这一把）时，
 *   该武器额外 +4 最小伤害 / +8 最大伤害。
 *
 * 来源：鼠王宝库（鼠王财产事件房）的黄金宝箱 5% 概率掉落；商店 7% 概率出售；
 *   另外所有产出 2 阶近战武器的地方，均有 12% 概率改写为忍者刮刀（2026-10-21）。
 * 售价：400~700（随等级上涨，封顶即最高价；见 Shopkeeper.sellPrice 自定义物品分支）。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Random;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

public class NinjaScraper extends NoAbilityWeapon {

	//孤刃加成：背包内无其它武器时
	public static final int LONE_MIN_BONUS = 4;
	public static final int LONE_MAX_BONUS = 8;

	//所有产出 2 阶近战武器处的改写概率
	public static final float DROP_CHANCE = 0.12f;

	{
		image = ItemSpriteSheet.NINJA_SCRAPER;
		hitSound = Assets.Sounds.HIT_SLASH;
		hitSoundPitch = 1.1f;

		tier = 2;
	}

	//基础伤害 3~17（2026-10-28 最大伤害 -3），每级 +1 最小 / +2 最大；背包内无其它武器时额外 +4 最小 / +8 最大
	@Override
	public int min( int lvl ) {
		return 3 + lvl + (loneWeaponBonusActive() ? LONE_MIN_BONUS : 0);
	}

	@Override
	public int max( int lvl ) {
		return 17 + 2 * lvl + (loneWeaponBonusActive() ? LONE_MAX_BONUS : 0);
	}

	//力量需求 12；首次升级 -1，之后每 3 级 -1（至少 10）
	@Override
	public int STRReq( int lvl ) {
		if (lvl <= 0) {
			return 12;
		}
		return Math.max( 10, 12 - 1 - lvl / 3 );
	}

	/**
	 * [孤刃] 判定：本武器正装备在英雄身上（主手或副手），且背包内没有任何其它武器。
	 * 仅对英雄生效；非英雄持有（例如怪物使用）恒为 false。
	 */
	public boolean loneWeaponBonusActive() {
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) {
			return false;
		}
		//必须是英雄手中的武器（主手/副手）
		if (hero.belongings.weapon() != this && hero.belongings.secondWep() != this) {
			return false;
		}
		//背包内不得有任何其它武器
		if (hero.belongings.backpack != null) {
			for (Item it : hero.belongings.backpack.items) {
				if (it instanceof KindOfWeapon && it != this) {
					return false;
				}
			}
		}
		return true;
	}

	//描述面板：孤刃特性说明
	@Override
	public String statsInfo() {
		return Messages.get( this, "stats_desc" );
	}

	/**
	 * 所有产出 2 阶近战武器处：12% 概率把原武器改写为忍者刮刀。
	 * 与神圣之剑/福星剑同口径：改写体不诅咒；命中/附魔/词条沿用原生成出口的后续处理。
	 */
	public static Item maybeDrop( Item rolled ) {
		if (!(rolled instanceof MeleeWeapon)) {
			return rolled;
		}
		if (((MeleeWeapon) rolled).tier != 2) {
			return rolled;
		}
		if (Random.Float() >= DROP_CHANCE) {
			return rolled;
		}
		NinjaScraper scraper = new NinjaScraper();
		scraper.cursed = false;
		scraper.cursedKnown = true;
		return scraper;
	}

	//售价 400~700：随等级上涨，封顶即最高价
	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.6f );
	}
}
