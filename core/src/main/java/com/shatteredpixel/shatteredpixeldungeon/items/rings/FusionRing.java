/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 融合戒指（巨魔锻造师·戒指融合产物）：
 * - 由两枚戒指融合而成，名字 = "A戒指名字*B戒指名字"；
 * - 效果同时生效：内部两枚戒指各自 activate（各自挂一条 RingBuff），
 *   所有既有 Ring.getBuffedBonus 查询天然求和 → 同名戒指融合即数值相加；
 * - 可被升级卷轴升级：每 +1 级 → 内部两枚各 +1 级（显示等级 = 两枚等级之和）；
 * - 词条挑战词条合并：同 id 数值相加，不同 id 全部保留（最多 5 条）；
 * - 不可再次参与融合；产物无诅咒、已鉴定；外观沿用先选那枚戒指的宝石贴图。
 */

package com.shatteredpixel.shatteredpixeldungeon.items.rings;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class FusionRing extends Ring {

	/** 词条合并上限（与词条挑战一致）。 */
	private static final int MAX_AFFIXES = 5;

	private Ring first;
	private Ring second;

	//无参构造仅供反射/读档占位；正常经由 FusionRing(Ring, Ring) 创建
	public FusionRing() {
		super();
	}

	public FusionRing( Ring a, Ring b ) {
		super();

		this.first = a;
		this.second = b;

		//融合戒指不参与"未鉴定戒指"系统：固定已鉴定、无诅咒
		//注意：必须先 anonymize（否则 <未鉴定时> 它会把 image 覆盖为 HOLDER 占位），再设置外观
		anonymize();
		if (first != null) image = first.image;
		cursed = false;
		cursedKnown = true;
		identify( false );

		mergeAffixes();

		//图鉴登记（匿名戒指不会自动登记，这里显式标记一次）
		Catalog.setSeen( getClass() );
	}

	/** 该戒指是否为融合戒指（不可再次参与融合）。 */
	public static boolean isFused( Ring r ) {
		return r instanceof FusionRing;
	}

	/** 内部两枚戒指（供同类戒指系统做融合感知查询，如 SummonRing）。 */
	Ring firstRing() {
		return first;
	}

	Ring secondRing() {
		return second;
	}

	//====================================================================
	// 效果：内部两枚戒指各自挂 buff
	//====================================================================

	@Override
	public void activate( Char ch ) {
		if (first != null) first.activate( ch );
		if (second != null) second.activate( ch );
	}

	@Override
	public boolean doEquip( Hero hero ) {
		//super 内的 activate 会让内部两枚戒指各自挂上 buff（融合戒指本身没有独立 buff）。
		//根骨之戒等依赖 updateHT 的戒指必须在此重算：融合前若原戒指是装备状态，
		//WndTrollCraftsman 会先 doUnequip（HT 已去掉加成），若这里不重算，融合后加成会一直缺失。
		if (super.doEquip( hero )) {
			hero.updateHT( false );
			return true;
		}
		return false;
	}

	@Override
	public boolean doUnequip( Hero hero, boolean collect, boolean single ) {
		if (super.doUnequip( hero, collect, single )) {
			//super 只处理了 FusionRing 自身的 buff（恒为 null），这里脱下两枚内部戒指的 buff
			if (first != null && first.buff != null) { first.buff.detach(); first.buff = null; }
			if (second != null && second.buff != null) { second.buff.detach(); second.buff = null; }
			//内部 buff 已移除，需重算最大生命值，否则根骨之戒的加成会残留
			hero.updateHT( false );
			return true;
		}
		return false;
	}

	//====================================================================
	// 等级 / 升级
	//====================================================================

	@Override
	public int level() {
		int lvl = 0;
		if (first != null) lvl += first.level();
		if (second != null) lvl += second.level();
		return lvl;
	}

	@Override
	public int buffedLvl() {
		int lvl = 0;
		if (first != null) lvl += first.buffedLvl();
		if (second != null) lvl += second.buffedLvl();
		return lvl;
	}

	@Override
	public Item upgrade() {
		//不调用 super：融合戒指本身没有独立等级，升 1 级即两枚内部戒指各 +1
		if (first != null) first.upgrade();
		if (second != null) second.upgrade();
		updateQuickslot();
		return this;
	}

	@Override
	public boolean isUpgradable() {
		return true;
	}

	@Override
	public int value() {
		int v = 0;
		if (first != null) v += first.value();
		if (second != null) v += second.value();
		return Math.max( 1, v );
	}

	//====================================================================
	// 显示
	//====================================================================

	@Override
	public String name() {
		String n1 = first != null ? first.name() : "";
		String n2 = second != null ? second.name() : "";
		return n1 + "*" + n2;
	}

	@Override
	public String statsInfo() {
		//两枚召唤物戒指融合时按合计显示，避免显示成两条 10%/20%（实际是叠加的 20%/40%）
		if (first instanceof SummonRing && second instanceof SummonRing) {
			int bonus = first.soloBuffedBonus() + second.soloBuffedBonus();
			int atk = 10 * 2 + 5 * (bonus - 2);
			String info = Messages.get( first, "combined_stats", atk, 20 * bonus );
			int heal = (bonus - 1) >= 5 ? (bonus - 1) / 5 : 0;
			if (heal > 0) info += "\n\n" + Messages.get( first, "stats_heal", heal );
			info += "\n\n" + Messages.get( first, "stats_slime" );
			return info;
		}
		String a = first != null ? first.statsInfo() : "";
		String b = second != null ? second.statsInfo() : "";
		return a + "\n\n" + b;
	}

	@Override
	public String desc() {
		return Messages.get( this, "desc" );
	}

	@Override
	public String info() {
		String info = desc();
		info += "\n\n" + statsInfo();
		return info;
	}

	@Override
	public String title() {
		return name();
	}

	//====================================================================
	// 词条合并
	//====================================================================

	private void mergeAffixes() {
		ArrayList<int[]> merged = new ArrayList<>();
		collectAffixes( first, merged );
		collectAffixes( second, merged );

		for (int[] a : merged) {
			addAffix( a[0], a[1] );
		}
	}

	private static void collectAffixes( Ring r, ArrayList<int[]> merged ) {
		if (r == null || !r.hasAffixes()) return;
		for (int[] a : r.affixes()) {
			boolean found = false;
			for (int[] m : merged) {
				if (m[0] == a[0]) {
					m[1] += a[1]; //同 id 词条数值相加
					found = true;
					break;
				}
			}
			if (!found && merged.size() < MAX_AFFIXES) {
				merged.add( new int[]{ a[0], a[1] } );
			}
		}
	}

	//====================================================================
	// 存档
	//====================================================================

	private static final String FIRST  = "first_ring";
	private static final String SECOND = "second_ring";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FIRST, first );
		bundle.put( SECOND, second );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		first  = (Ring) bundle.get( FIRST );
		second = (Ring) bundle.get( SECOND );
		if (first != null) {
			image = first.image;
		}
	}
}
