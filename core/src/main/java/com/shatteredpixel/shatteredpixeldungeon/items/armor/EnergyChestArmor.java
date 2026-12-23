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

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EnergyChestBarrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EnergyCharge;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 能量胸甲：5阶盔甲。
 * +0抵挡0~9, 每级max+1、每2级min+1, 力量需求16。
 * 依内部能量核心充能; 充能完毕, 下次受击致血量损失时获得相当于该次伤害值的护盾, 持续6回合。
 */
public class EnergyChestArmor extends Armor {

	{
		image = ItemSpriteSheet.ENERGY_CHEST;
	}

	public EnergyChestArmor() {
		super( 5 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 9 + lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return lvl / 2;
	}

	@Override
	public int STRReq( int lvl ) {
		return applyMasteryPotion( 16 );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.4f );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n\n" + Messages.get( this, "effect" );
		return info;
	}

	//物品格角标：显示能量核心充能进度（装备时），如 "60%"（英雄甲时与主动技充能并存显示，见 Armor.status()）
	@Override
	protected String ownStatus() {
		if (!isIdentified()) return super.ownStatus();
		if (Dungeon.hero == null || !isEquipped( Dungeon.hero )) return super.ownStatus();
		EnergyCharge charge = Dungeon.hero.buff( EnergyCharge.class );
		if (charge == null) return super.ownStatus();
		return charge.progress() + "%";
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok) Buff.affect( hero, EnergyCharge.class );
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		Buff.detach( hero, EnergyCharge.class );
		Buff.detach( hero, EnergyChestBarrier.class );
		return super.doUnequip( hero, collect, single );
	}

	/** 穿戴且有EnergyCharge时受击掉血逻辑：充能完毕则获得等于该次伤害值的6回合护盾。 */
	public static void onHit( Hero hero, int dmg ) {
		if (dmg <= 0) return;
		EnergyChestArmor chest = hero.belongings.armor instanceof EnergyChestArmor
				? (EnergyChestArmor) hero.belongings.armor : null;
		if (chest == null) return;
		EnergyCharge charge = hero.buff( EnergyCharge.class );
		if (charge != null && charge.ready()){
			charge.reset();
			EnergyChestBarrier.grant( hero, dmg );
			GLog.p( Messages.get( EnergyChestArmor.class, "shield", dmg ) );
		}
	}
}