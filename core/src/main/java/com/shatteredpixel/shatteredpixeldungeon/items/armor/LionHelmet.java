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
import com.shatteredpixel.shatteredpixeldungeon.items.Ankh;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 白银狮子头：4阶盔甲。
 * +0抵挡1~8, 每级max+3、每4级min+1(即2~10为"神器"), 力量需求15每2级-1。
 * 受到致死伤害且无复活/免死手段时, 头盔消失抵挡该伤害并恢复10点血量。
 */
public class LionHelmet extends Armor {

	{
		image = ItemSpriteSheet.LION_HELMET;
	}

	public LionHelmet() {
		super( 4 );
	}

	public static final int BASE_STR = 15; //基础力量需求

	@Override
	public int DRMax( int lvl ) {
		return 8 + 3 * lvl;
	}

	@Override
	public int DRMin( int lvl ) {
		//每4级增加1点最小防御
		return 1 + lvl / 4;
	}

	@Override
	public int STRReq( int lvl ) {
		return applyMasteryPotion( Math.max( 1, BASE_STR - lvl / 2 ) );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.8f );
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect" );
		return info;
	}

	/**
	 * 致死伤害且无复活/免死手段时触发：
	 * 头盔消失，抵挡该次致死伤害并恢复10点血量。
	 * @return 处理后的伤害值（抵挡时置0）
	 */
	public static int triggerFatal( Hero hero, int dmg ) {
		LionHelmet helm = hero.belongings.armor instanceof LionHelmet
				? (LionHelmet) hero.belongings.armor : null;
		if (helm == null){
			return dmg; //未穿戴
		}
		if (dmg < hero.HP){
			return dmg; //非致死
		}
		//有复活手段（护身符/免死）则交给它们，不消耗头盔
		if (hero.belongings.getItem( Ankh.class ) != null){
			return dmg;
		}
		//头盔履行最后的职责：消失，抵挡伤害，恢复10点血量
		hero.belongings.armor = null;
		if (hero.sprite instanceof HeroSprite){
			//不能直接 updateArmor()：致死免死常发生在 operate 动画播放中（如蓄血圣杯自伤），
			//updateArmor 末尾会 idle() 打断动画 → onComplete→onOperateComplete→ready() 永不触发
			//→ 英雄永久 busy，游戏冻结（同 BUG 066 死区族）。
			//requestArmorRefresh 会挂起换装，待当前收尾动画播完、英雄 ready 后自动补换。
			((HeroSprite) hero.sprite).requestArmorRefresh();
		}
		hero.HP = Math.min( hero.HT, 10 );
		GLog.w( Messages.get( LionHelmet.class, "trigger" ) );
		return 0;
	}
}