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
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/**
 * 锁链甲基类：有耐久限制的护甲。
 * 每受到 1 次「物理」伤害耐久-1：只要承受物理来源的伤害即计数——含被护甲/护盾完全挡下的
 * 0 伤害；近战 / 远程 / 投掷 / 物理陷阱 / 坠落都算，魔法 / 元素 / 持续伤害(DOT) / 饥饿不计。
 * 耐久归零时护甲直接破碎消失。
 * 升级同时提升耐久上限与剩余耐久。
 * 词条挑战：可刷"护甲额外耐久"（39），加成并入 durabilityMax（子类返回值已含 affixDurability）。
 */
public abstract class BreakableMail extends Armor implements AffixDurabilityHolder {

	/** 已承受的伤害次数 */
	protected int hits = 0;

	/** 词条"护甲额外耐久"加成（随物品入档；已并入 durabilityMax）。 */
	protected int affixDurability = 0;

	private static final String HITS = "mail_hits";
	private static final String AFFIX_DURA = "affix_dura";

	public BreakableMail( int tier ) {
		super( tier );
	}

	/** 当前等级下的耐久上限（可承受的伤害次数） */
	public abstract int durabilityMax( int lvl );

	/** 剩余耐久 */
	public int durabilityLeft() {
		return Math.max( 0, durabilityMax( buffedLvl() ) - hits );
	}

	/** 完全修复：已承受伤害计数清零（维修套件调用） */
	public void repairAll() {
		hits = 0;
	}

	//================ 词条挑战：护甲额外耐久 ================

	/** 词条加成：耐久上限 +amount（剩余耐久随上限自动提高）。 */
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
		info += durabilityInfoLine();
		return info;
	}

	/** 耐久信息行（子类可覆盖改键/改参；默认键 effect，参数 剩余/上限）。 */
	protected String durabilityInfoLine() {
		return "\n" + Messages.get( this, "effect",
				durabilityLeft(), durabilityMax( buffedLvl() ) );
	}

	/**
	 * 外部耐久损耗入口（环境损耗等）：计入 n 次已承受伤害并做破碎判定。
	 * 与受击计数（onDamaged→countHit）共用破碎序列。
	 */
	public void applyDurabilityHits( Hero hero, int n ) {
		if (n <= 0) return;
		hits += n;
		onDurabilityLost( hero, n );
		checkBreak( hero );
	}

	private void countHit( Hero hero ) {
		hits++;
		onDurabilityLost( hero, 1 );
		checkBreak( hero );
	}

	/** 升级套件进阶时继承耐久（同一耐久上限公式的护甲之间使用）。 */
	public void copyDurabilityFrom( BreakableMail other ) {
		if (other == null) return;
		this.hits = other.hits;
		this.affixDurability = other.affixDurability;
	}

	/** 耐久损失钩子（默认无操作；生命结晶甲/完美生命结晶甲覆写）。 */
	protected void onDurabilityLost( Hero hero, int amount ) {
	}

	/** 破碎判定与破碎序列（受击计数与环境损耗共用）。 */
	private void checkBreak( Hero hero ) {
		if (hits >= durabilityMax( buffedLvl() )){
			//破碎钩子：子类覆写实现破碎特效（寒冰护甲：创造冰场并冻结敌人），在移除装备前调用
			onBreak( hero );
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

	/** 破碎特效钩子（默认无操作；寒冰护甲覆写以创造冰场并冻结敌人）。 */
	protected void onBreak( Hero hero ) {
	}

	/**
	 * 本次伤害来源是否属于「物理」：排除魔法集合(AntiMagic)、元素集合(RingOfElements)、
	 * 持续伤害(DOT，含流血/中毒/燃烧/腐蚀/黏化延迟伤害等)与饥饿。
	 * 近战 / 远程 / 投掷 / 物理陷阱 / 坠落等均计为物理。
	 */
	public static boolean isPhysicalDamageSource( Object src ) {
		if (src == null) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff.DOTbuff) return false;
		if (src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Hunger) return false;
		Class<?> c = src.getClass();
		return !com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic.RESISTS.contains( c )
				&& !com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfElements.RESISTS.contains( c );
	}

	/**
	 * 受击时耐久计数入口：穿戴任意锁链甲时，只要承受物理伤害即 +1（含被完全挡下的 0 伤害），归零破碎。
	 * 是否物理由 {@link #isPhysicalDamageSource(Object)} 判定（调用方已先判过物理）。
	 */
	public static void onDamaged( Hero hero ) {
		if (hero.belongings != null && hero.belongings.armor instanceof BreakableMail){
			((BreakableMail) hero.belongings.armor).countHit( hero );
		}
	}
}
