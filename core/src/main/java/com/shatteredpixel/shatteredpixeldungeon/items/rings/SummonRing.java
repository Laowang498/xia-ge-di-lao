/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 召唤物戒指：激发召唤物的潜能，并解锁部分宠物的特殊技能。
 * - 佩戴效果（3 个可调用属性，供全项目复用）：
 *   ① 召唤物攻击增幅   attackAmplification()   ：倍率 = 1 + 10% × 佩戴枚数 + 5% × 等级合计
 *                                                （单枚 +0 即 +10%，每级再 +5%；两枚叠加；诅咒为负，下限 0）
 *   ② 召唤物生命增幅   healthAmplification()   ：倍率 = 1 + 20% × 佩戴加成（+0 即 +20%，每级再 +20%；两枚叠加；下限 0.2）
 *   ③ 召唤物脱战恢复   outOfCombatRecovery()   ：每 5 级 +1（+5→1、+10→2、+15→3），脱战每 5 回合回复该点数
 * - 宠物史莱姆：佩戴时解锁「重组」（受致死伤害时凝滞免疫并逐渐恢复；见 PetSlime）
 * - 第 14 种宝石外观"星辉石"（starstone；标签池须≥戒指类数，见 Ring.gems 注释）
 */
package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindofMisc;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public class SummonRing extends Ring {

	{
		icon = ItemSpriteSheet.Icons.RING_SUMMON;
		buffClass = Summon.class;
	}

	/**
	 * 佩戴加成（ring 槽 + misc 槽合计；未佩戴 = 0；诅咒为负；含强化戒指临时 +1）。
	 * 口径说明：不走 getBuffedBonus（魔法免疫会归零），避免召唤物生命光环反复开合。
	 * 融合感知：融合戒指里的召唤物戒指同样计入（融合后效果失效的修复）。
	 */
	public static int wornBonus(){
		int bonus = 0;
		for (Ring r : wornRings()) bonus += r.soloBuffedBonus();
		return bonus;
	}

	/** 是否佩戴召唤物戒指（ring 或 misc 槽；诅咒也算佩戴；融合戒指内部也算）。 */
	public static boolean isWorn(){
		return !wornRings().isEmpty();
	}

	/** 佩戴的召唤物戒指数量（ring + misc 槽，含融合戒指内部，0~4）。 */
	private static int wornCount(){
		return wornRings().size();
	}

	/** 当前佩戴的召唤物戒指列表（展开融合戒指内部的两枚）。 */
	private static java.util.ArrayList<Ring> wornRings(){
		java.util.ArrayList<Ring> out = new java.util.ArrayList<>();
		Hero hero = Dungeon.hero;
		if (hero == null || hero.belongings == null) return out;
		addIfSummon(out, hero.belongings.ring());
		KindofMisc m = hero.belongings.misc();
		if (m instanceof Ring) addIfSummon(out, (Ring) m);
		return out;
	}

	private static void addIfSummon(java.util.ArrayList<Ring> out, Ring r){
		if (r instanceof FusionRing){
			addIfSummon(out, ((FusionRing) r).firstRing());
			addIfSummon(out, ((FusionRing) r).secondRing());
		} else if (r instanceof SummonRing){
			out.add(r);
		}
	}

	/** ① 召唤物攻击增幅（倍率；每枚 +0 = 1.10、每级再 +0.05；两枚叠加；诅咒为负，下限 0；含词条"召唤物增幅"）。 */
	public static float attackAmplification(){
		//初始 10% 按"每枚戒指"各计一次，等级成长 5% 按佩戴加成合计叠加
		float ringMult = Math.max( 0f, 1f + 0.10f * wornCount() + 0.05f * (wornBonus() - wornCount()) );
		return ringMult * (1f + com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.summonBoost());
	}

	/** ② 召唤物生命增幅（倍率；+0 = 1.20，每级再 +0.20；两枚叠加；下限 0.2；含词条"召唤物增幅"，统一调取）。 */
	public static float healthAmplification(){
		float ringMult = Math.max( 0.2f, 1f + 0.20f * wornBonus() );
		return ringMult * (1f + com.shatteredpixel.shatteredpixeldungeon.items.affix.AffixStats.summonBoost());
	}

	/** ③ 召唤物脱战恢复（每 5 回合恢复点数；+5→1、+10→2、+15→3；未佩戴/未达标 = 0）。 */
	public static int outOfCombatRecovery(){
		int lvl = wornBonus() - 1;   //显示等级（非诅咒时 = 戒指等级）
		return lvl >= 5 ? lvl / 5 : 0;
	}

	/** 攻击加成显示值：枚数 × 10% + 等级合计 × 5%（与 attackAmplification 同口径）。 */
	private static int attackPercent(int bonus, int count){
		return 10 * count + 5 * (bonus - count);
	}

	@Override
	public String statsInfo() {
		if (isIdentified()){
			int bonus = soloBuffedBonus();
			String info = Messages.get(this, "stats", attackPercent(bonus, 1), 20 * bonus);
			if (isEquipped(Dungeon.hero) && soloBuffedBonus() != combinedBuffedBonus(Dungeon.hero)){
				int both = combinedBuffedBonus(Dungeon.hero);
				info += "\n\n" + Messages.get(this, "combined_stats", attackPercent(both, 2), 20 * both);
			}
			int heal = (bonus - 1) >= 5 ? (bonus - 1) / 5 : 0;
			if (heal > 0){
				info += "\n\n" + Messages.get(this, "stats_heal", heal);
			}
			info += "\n\n" + Messages.get(this, "stats_slime");
			return info;
		} else {
			return Messages.get(this, "typical_stats", 10, 20);
		}
	}

	/** 升级页第 1 行：召唤物攻击（+X%）：初始 10%，每级 +5%。 */
	public String upgradeStat1(int level){
		if (cursed) level = Math.min(-1, level-3);
		return (10 + 5 * level) + "%";
	}

	/** 升级页第 2 行：召唤物生命（+X%）：初始 20%，每级 +20%。 */
	public String upgradeStat2(int level){
		if (cursed) level = Math.min(-1, level-3);
		return (20 * (level+1)) + "%";
	}

	/** 升级页第 3 行：召唤物脱战恢复（+0 / +1 / +2…，每 5 级 +1）。 */
	public String upgradeStat3(int level){
		if (cursed) level = Math.min(-1, level-3);
		int heal = level >= 5 ? level / 5 : 0;
		return "+" + heal;
	}

	@Override
	protected RingBuff buff( ) {
		return new Summon();
	}

	/** 佩戴/卸下时扫描现有召唤物，接管/解除生命光环与脱战恢复（光环自身每回合也会兜底同步）。 */
	public class Summon extends RingBuff {

		@Override
		public boolean attachTo( Char target ) {
			if (super.attachTo( target )) {
				SummonRingFuncs.onRingToggled();
				return true;
			}
			return false;
		}

		@Override
		public void detach() {
			super.detach();
			SummonRingFuncs.onRingToggled();
		}
	}
}