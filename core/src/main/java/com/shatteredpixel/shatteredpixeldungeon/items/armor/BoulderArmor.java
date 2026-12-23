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
 * 巨石之甲：5阶盔甲。
 * 内嵌缓冲装置：力量达标时完全格挡物理近战/投掷伤害，
 * 每格挡3点实际伤害消耗1点耐久（不足3点按1点计），耐久耗尽直接消失。
 * 名义DR沿用板甲公式（tier5: DRMax=5*(2+lvl)），力量不足时走名义DR+原版STR惩罚；
 * 武装雕像/幽灵伙伴/余震天赋等第三方均按名义DR自然平衡。
 * 魔法/火焰/毒/陷阱/爆炸等非物理路径不格挡也不消耗（与原版护甲DR路径完全一致）。
 */
public class BoulderArmor extends Armor implements AffixDurabilityHolder {

	{
		image = ItemSpriteSheet.BOULDER_ARMOR;
	}

	public BoulderArmor() {
		super( 5 );
	}

	/** 已消耗的耐久量（按格挡伤害/3向上取整累计） */
	private int damagePool = 0;

	/** 词条"护甲额外耐久"加成（随物品入档；已并入 durabilityMax）。 */
	private int affixDurability = 0;

	private static final String POOL = "boulder_pool";
	private static final String AFFIX_DURA = "affix_dura";

	/** 当前等级耐久上限（80 + 每级5；词条"护甲额外耐久"额外 +X。2026-11-03 基础耐久 +40） */
	public int durabilityMax( int lvl ) {
		return 80 + 5 * lvl + affixDurability;
	}

	/** 剩余耐久 */
	public int durabilityLeft() {
		return Math.max( 0, durabilityMax( buffedLvl() ) - damagePool );
	}

	/** 完全修复：已消耗耐久清零（维修套件调用） */
	public void repairAll() {
		damagePool = 0;
	}

	//================ 词条挑战：护甲额外耐久 ================

	/** 词条加成：耐久上限 +amount（剩余耐久随上限自动提高）。 */
	@Override
	public void extendDurabilityByAffix( int amount ){
		if (amount <= 0) return;
		affixDurability += amount;
	}

	/** 词条重掷：加成直接设为 bonus；变小则钳制已消耗计数不超新上限。 */
	@Override
	public void setDurabilityAffixBonus( int bonus ){
		affixDurability = Math.max( 0, bonus );
		damagePool = Math.min( damagePool, durabilityMax( buffedLvl() ) );
	}

	/** 当前词条耐久加成值。 */
	@Override
	public int durabilityAffixBonus(){
		return affixDurability;
	}

	@Override
	public int STRReq( int lvl ) {
		//17；首次升级-1，此后每2级-1，最低10；肌肉记忆合剂在原有下限之上再 -2
		return applyMasteryPotion( lvl <= 0 ? 17 : Math.max( 10, 16 - lvl / 2 ) );
	}

	@Override
	public int value() {
		//统一装备定价：20 × 阶数 × 能力倍率 × (等级+1)，倍率见《装备价格统一审核表》
		return Pricing.unified( this, tier, 1.8f );
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( POOL, damagePool );
		bundle.put( AFFIX_DURA, affixDurability );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		damagePool = bundle.getInt( POOL );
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
	 * Char.attack() DR扣除点钩子：力量达标时完全格挡该次物理伤害并按量消耗耐久。
	 * @param preDr defenseProc后、DR扣除前的伤害值
	 * @return true=已格挡（伤害置0）；false=未格挡（走名义DR路径）
	 */
	public static boolean tryBlock( Hero hero, int preDr ) {
		if (hero.belongings == null || !(hero.belongings.armor instanceof BoulderArmor)) return false;
		BoulderArmor armor = (BoulderArmor) hero.belongings.armor;
		if (hero.STR() < armor.STRReq()) return false;
		if (preDr > 0) armor.consume( hero, (preDr + 2) / 3 );
		return true;
	}

	/** 消耗耐久：每3点实际格挡伤害扣1（不足3点按1）；耗尽直接消失 */
	private void consume( Hero hero, int amount ) {
		damagePool = Math.min( damagePool + amount, durabilityMax( buffedLvl() ) );
		if (damagePool >= durabilityMax( buffedLvl() )) {
			//耐久耗尽：先自动卸下贴附的纹章（交还英雄），再卸甲+破碎日志，直接消失（不退化）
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
