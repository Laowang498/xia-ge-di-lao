/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom armor.
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 板甲：3阶盔甲。
 * +0抵挡2~3, 力量需求14(3阶原生)。
 * 5级前每级max+1、每2级min+1; 5级后每级max+2、每2级min+1。
 * 防护稳定，无特殊机制。
 *
 * 使用【升级套件】可强化为金板甲（仅模型改变）：
 * 每受到 4 点实际伤害，使该次伤害 -1（实际伤害=所有伤害减免/防御减免后的扣血值，
 * 按 4 点一档减免，不足 4 点不计）；不设力量门槛，刻印/等级全部保留。
 */
public class KnightPlateArmor extends Armor {

	{
		image = ItemSpriteSheet.KNIGHT_PLATE;
	}

	public KnightPlateArmor() {
		super( 3 );
	}

	//金板甲形态（使用升级套件强化，仅模型改变 + 每4点实际伤害额外减免1点）
	public boolean golden = false;

	//金板甲名称（升级套件强化后；保留刻印前缀显示）
	@Override
	public String name() {
		if (golden) {
			String base = Messages.get(this, "name_gold");
			return glyph != null && (cursedKnown || !glyph.curse()) ? glyph.name(base) : base;
		}
		return super.name();
	}

	@Override
	public String info() {
		String info = super.info();
		if (golden) {
			info += "\n\n" + Messages.get(this, "gold_desc");
		}
		return info;
	}

	/**
	 * 金板甲：每受到 4 点实际伤害，伤害 -1（所有伤害减免/防御减免后的真实扣血值按 4 点一档额外减免）。
	 * 由 Char.damage() 在护盾吸收后、致死判定前调用。
	 *
	 * @param damage 所有减免/格挡/护盾后的实际伤害
	 * @return 额外减免后的伤害
	 */
	public static int applyGoldReduction(Hero hero, int damage) {
		if (hero == null || hero.belongings == null || damage <= 0) {
			return damage;
		}
		if (!(hero.belongings.armor instanceof KnightPlateArmor)) {
			return damage;
		}
		KnightPlateArmor armor = (KnightPlateArmor) hero.belongings.armor;
		if (!armor.golden) {
			return damage;
		}
		return damage - damage / 4;
	}

	@Override
	public int DRMax( int lvl ) {
		if (lvl < 5){
			return 3 + lvl;
		}
		//5级尤其每级+2最大防御
		return 3 + 5 + 2 * (lvl - 5);
	}

	@Override
	public int DRMin( int lvl ) {
		//每2级+1最小防御
		return 2 + lvl / 2;
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 0.9f );
	}

	private static final String GOLDEN = "golden";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( GOLDEN, golden );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		golden = bundle.getBoolean( GOLDEN );
		//金板甲形态恢复对应图标
		if (golden) {
			image = ItemSpriteSheet.GOLD_KNIGHT_PLATE;
		}
	}

}