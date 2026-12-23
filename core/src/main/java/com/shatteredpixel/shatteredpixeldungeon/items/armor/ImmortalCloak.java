/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 不朽斗篷：4 阶自定义护甲（德古拉伯爵的斗篷）。
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.armor;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 不朽斗篷：4 阶护甲。
 * 抵挡 0~2（每级 +1 最小 / +2 最大）；力量需求 14（首次升级 -1，每 3 级再 -1，最低 11）。
 * 提供最大生命 10（每级 +5）；每 30 点最大生命提供 2% 吸血（至多 50%）。
 * 装备此斗篷时，吸血鬼伯爵会循血而来寻仇；装备着它时伯爵死亡即可进化为始祖不朽斗篷。
 */
public class ImmortalCloak extends Armor {

	{
		image = ItemSpriteSheet.IMMORTAL_CLOAK;
	}

	public ImmortalCloak() {
		super( 4 );
	}

	@Override
	public int DRMin( int lvl ) {
		return ImmortalCloakFuncs.drMin( lvl );
	}

	@Override
	public int DRMax( int lvl ) {
		return ImmortalCloakFuncs.drMax( lvl );
	}

	@Override
	public int STRReq( int lvl ) {
		//肌肉记忆合剂：在原有下限（11）之上再 -2，最低 1
		return applyMasteryPotion( ImmortalCloakFuncs.strReq( ImmortalCloakFuncs.BASE_STR_IMMORTAL, lvl ) );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.6f );
	}

	@Override
	public Item upgrade() {
		super.upgrade();
		//升级提高最大生命加成，已装备时立即刷新
		if (isEquipped( Dungeon.hero )) {
			Dungeon.hero.updateHT( false );
		}
		return this;
	}

	@Override
	public String info() {
		String info = super.info();
		int lvl = buffedLvl();
		Hero hero = Dungeon.hero;
		info += "\n" + Messages.get( this, "effect",
				DRMin( lvl ) + "~" + DRMax( lvl ),       //%1$s 当前防御区间
				STRReq( lvl ),                          //%2$d 力量需求
				ImmortalCloakFuncs.htBoostImmortal( lvl ), //%3$d 最大生命加成
				ImmortalCloakFuncs.lifestealPct( hero ) ); //%4$d 当前吸血%
		return info;
	}

	/**
	 * 吸血鬼伯爵死亡后的进化：生成始祖不朽斗篷并继承等级与词条。
	 * 注意：无可变状态时保持幂等——已装备的旧斗篷会被新斗篷替换（由调用方完成换装）。
	 */
	public AncestorImmortalCloak evolve() {
		return AncestorImmortalCloak.evolveFrom( this );
	}
}
