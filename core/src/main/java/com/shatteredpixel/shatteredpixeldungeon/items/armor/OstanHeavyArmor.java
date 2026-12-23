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
import com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixDurabilityHolder;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.shatteredpixel.shatteredpixeldungeon.items.Pricing;

/**
 * 奥斯坦重甲：5阶盔甲。
 * 基础抵挡40~41，按剩余耐久比例缩放：
 * 当前DRMin=round(40×剩余/上限)，当前DRMax=round(41×剩余/上限)（半耐久约20~21，临近归零1~1）。
 * 耐久上限50（每级+5）；每次被物理攻击命中（近战/投掷，含被完全挡下）耐久-1；
 * 耐久归零时护甲破碎消失。可被维护套装完全修复。
 * 力量需求18（每级-1，最低12）。
 * 来源：营地商店500金币解锁，解锁后进入5阶护甲掉落池（未解锁不参与任何掉落）。
 */
public class OstanHeavyArmor extends Armor implements AffixDurabilityHolder {

	{
		image = ItemSpriteSheet.OSTAN_HEAVY_ARMOR;
	}

	public OstanHeavyArmor() {
		super( 5 );
	}

	/** 已承受的物理攻击命中次数 */
	private int hits = 0;

	/** 词条"护甲额外耐久"加成（随物品入档；已并入 durabilityMax）。 */
	private int affixDurability = 0;

	private static final String HITS = "ostan_hits";
	private static final String AFFIX_DURA = "affix_dura";

	/** 耐久上限：50 + 每级5；词条"护甲额外耐久"额外 +X */
	public int durabilityMax( int lvl ) {
		return 50 + 5 * lvl + affixDurability;
	}

	/** 剩余耐久 */
	public int durabilityLeft() {
		return Math.max( 0, durabilityMax( buffedLvl() ) - hits );
	}

	/** 完全修复：耐久计数清零（维护套装调用） */
	public void repairAll() {
		hits = 0;
	}

	//================ 词条挑战：护甲额外耐久 ================

	/** 词条加成：耐久上限 +amount（剩余耐久随上限自动提高；DR按比例缩放自动同步）。 */
	@Override
	public void extendDurabilityByAffix( int amount ){
		if (amount <= 0) return;
		affixDurability += amount;
	}

	/** 词条重掷：加成直接设为 bonus；变小则钳制已承受计数不超新上限。 */
	@Override
	public void setDurabilityAffixBonus( int bonus ){
		affixDurability = Math.max( 0, bonus );
		hits = Math.min( hits, durabilityMax( buffedLvl() ) );
	}

	/** 当前词条耐久加成值。 */
	@Override
	public int durabilityAffixBonus(){
		return affixDurability;
	}

	//抵挡随剩余耐久比例缩放（满耐久40~41；半耐久20~21；临近归零1~1）
	@Override
	public int DRMax( int lvl ) {
		int max = durabilityMax( lvl );
		if (max <= 0) return 0;
		int left = Math.max( 0, max - hits );
		return Math.round( 41f * left / max );
	}

	@Override
	public int DRMin( int lvl ) {
		int max = durabilityMax( lvl );
		if (max <= 0) return 0;
		int left = Math.max( 0, max - hits );
		return Math.round( 40f * left / max );
	}

	@Override
	public int STRReq( int lvl ) {
		//18；每级-1，最低12；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( Math.max( 12, 18 - lvl ) );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 2.0f );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HITS, hits );
		bundle.put( AFFIX_DURA, affixDurability );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		hits = bundle.getInt( HITS );
		//词条挑战：护甲额外耐久上限（旧档无键 = 0）
		affixDurability = bundle.contains( AFFIX_DURA ) ? bundle.getInt( AFFIX_DURA ) : 0;
	}

	@Override
	public String info() {
		String info = super.info();
		info += "\n" + Messages.get( this, "effect",
				durabilityLeft(), durabilityMax( buffedLvl() ) );
		return info;
	}

	/**
	 * 被物理攻击命中钩子（Char.attack() 命中判定后调用）：
	 * 每次命中（含被完全挡下、伤害为0）耐久-1，耐久归零直接破碎消失。
	 */
	public static void onPhysicalHit( Hero hero ) {
		if (hero.belongings == null || !(hero.belongings.armor instanceof OstanHeavyArmor)){
			return;
		}
		((OstanHeavyArmor) hero.belongings.armor).countHit( hero );
	}

	private void countHit( Hero hero ) {
		hits++;
		if (hits >= durabilityMax( buffedLvl() )){
			//耐久归零：先自动卸下贴附的纹章（交还英雄），再护甲破碎消失
			detachSealOnBreak( hero );
			hero.belongings.armor = null;
			if (hero.sprite instanceof HeroSprite){
				((HeroSprite) hero.sprite).updateArmor();
			}
			GLog.w( Messages.get( this, "broken" ) );
			updateQuickslot();
			detach( hero.belongings.backpack );
		}
	}
}