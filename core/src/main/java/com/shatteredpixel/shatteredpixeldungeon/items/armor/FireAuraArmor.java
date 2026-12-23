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
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 赤炎小甲：2阶盔甲。
 * +0抵挡0~4, 每级min+1、max+1, 力量需求12（首次升级-1后恒定11）。
 * 特性:[灼烧光环]穿戴期间每5回合，对1格范围（8邻格）内所有敌人施加灼烧。
 * 灼烧回合 = 1 + 每4级+1（至多+3） + 每50点最大生命值+1。
 */
public class FireAuraArmor extends Armor {

	{
		image = ItemSpriteSheet.FIRE_AURA_ARMOR;
	}

	public FireAuraArmor() {
		super( 2 );
	}

	@Override
	public int DRMax( int lvl ) {
		return 4 + lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		return lvl;
	}

	@Override
	public int STRReq( int lvl ) {
		//12；首次升级-1后恒定11；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 12 : 11 );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.3f );
	}

	/** 灼烧回合数（按给定等级）：1 + 每4级+1(至多3) + 每50点最大生命值+1 */
	public static int burnTurnsAt( Hero hero, int lvl ) {
		return 1 + Math.min( 3, lvl / 4 ) + hero.HT / 50;
	}

	/** 灼烧回合数（当前穿戴等级） */
	public static int burnTurns( Hero hero ) {
		if (hero != null && hero.belongings != null && hero.belongings.armor instanceof FireAuraArmor){
			int lvl = ((FireAuraArmor) hero.belongings.armor).buffedLvl();
			return burnTurnsAt( hero, lvl );
		}
		return 0;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				burnTurns( Dungeon.hero ) );
		return info;
	}

	@Override
	public boolean doEquip( Hero hero ) {
		boolean ok = super.doEquip( hero );
		if (ok) Buff.affect( hero, FireAuraTracker.class );
		return ok;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		Buff.detach( hero, FireAuraTracker.class );
		return super.doUnequip( hero, collect, single );
	}

	/**
	 * 灼烧光环追踪器：挂英雄身上，每5回合触发一次光环灼烧。
	 * 计数随存档持久化（读档续接）；卸甲即移除。
	 */
	public static class FireAuraTracker extends Buff {

		private int turnCount = 0;

		private static final String TURNS = "fa_turns";

		{
			type = buffType.POSITIVE;
		}

		@Override
		public void storeInBundle( Bundle bundle ) {
			super.storeInBundle( bundle );
			bundle.put( TURNS, turnCount );
		}

		@Override
		public void restoreFromBundle( Bundle bundle ) {
			super.restoreFromBundle( bundle );
			turnCount = bundle.getInt( TURNS );
		}

		@Override
		public boolean act() {
			turnCount++;
			if (turnCount >= 5) {
				turnCount = 0;
				if (target instanceof Hero) {
					Hero hero = (Hero) target;
					int turns = FireAuraArmor.burnTurns( hero );
					if (turns > 0 && Dungeon.level != null) {
						for (Mob m : Dungeon.level.mobs.toArray( new Mob[0] )) {
							if (m.alignment == Mob.Alignment.ENEMY && m.isAlive()
									&& Dungeon.level.distance( hero.pos, m.pos ) <= 1) {
								Buff.affect( m, Burning.class ).reignite( m, turns );
							}
						}
					}
				}
			}
			spend( TICK );
			return true;
		}
	}
}