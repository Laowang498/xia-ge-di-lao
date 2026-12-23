/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.mobform;

import com.watabou.utils.Bundle;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;

/**
 * 变怪物挑战（Challenges.MOB_FORM）——跟随英雄存档的本局状态。
 *
 * 存于 Hero.mobForm（见 Hero.storeInBundle/restoreFromBundle），仅在本挑战激活时创建。
 * 全部字段按"后加字段"口径读写：读档 contains 兜底，缺省 = 未变形 / 未触发 / 无灵魂。
 */
public class MobFormState {

	/** 当前形态：MobKind 枚举名；null = 未变形。 */
	public String kind = null;

	/** 怪物天赋：天赋名 → 档位（1/2）。变形退款 = 清空本表（点数全额退还）。 */
	public LinkedHashMap<String, Integer> chosenTalents = new LinkedHashMap<>();

	/** 节点/初始"已触发"标记（先标记后弹窗，防回撤/跳级重复触发）。 */
	public boolean triggeredInitial = false;	//第1层初始选择
	public boolean triggeredLow = false;		//8级（低级池）
	public boolean triggeredMid = false;		//15级（中级池）
	public boolean triggeredBoss = false;		//30级（高阶池；池有货后才标记）
	public boolean pendingInitial = false;		//与传说天赋窗的次序待弹标记

	/** 本局已夺魂的怪物（类简名，如 "Rat"）。 */
	public LinkedHashSet<String> souls = new LinkedHashSet<>();

	// ———— 黑暗骑士兽人形态专属：武器永久替换为黑暗之剑（2026-10-18 新怪） ————
	/** 变形期间暂存的原主手武器（离开该形态时归还）；null=无。 */
	public com.shatteredpixel.shatteredpixeldungeon.items.Item stashedWeapon = null;
	/** 变形期间暂存的原第二武器；null=无。 */
	public com.shatteredpixel.shatteredpixeldungeon.items.Item stashedSecondWep = null;
	/** 黑暗之剑快照：形态（1~3）；进出形态时还原/保存。 */
	public int darkSwordForm = 1;
	/** 黑暗之剑快照：黑暗之魂累积攻击加成。 */
	public int darkSwordSoulBonus = 0;
	/** 黑暗之剑快照：是否被附加诅咒。 */
	public boolean darkSwordCursed = false;

	// ———— 普奇 / 天堂制造形态专属 ————
	/** 普奇携带天狗面具受怪攻击导致血量低于 10 点的累计次数（达 5 后第 6 次致死触发进化）。 */
	public int pucciLowHpCount = 0;
	/** 是否已进化为天堂制造（进化后保留一阶天赋并解锁二阶）。 */
	public boolean pucciEvolved = false;

	/** 是否已变形。 */
	public boolean transformed(){
		return kind != null;
	}

	/** 指定天赋当前档位（0=未学习；1/2=已投档数）。 */
	public int levelOf( MobTalent talent ){
		if (talent == null){
			return 0;
		}
		Integer v = chosenTalents.get( talent.name() );
		return v == null ? 0 : v;
	}

	/** 已投放的怪物天赋点数。 */
	public int spentPoints(){
		int sum = 0;
		for (int v : chosenTalents.values()){
			sum += v;
		}
		return sum;
	}

	/** 变形退款：清空已投天赋（总点数不变 → 等价于全额退还）。 */
	public void clearTalents(){
		chosenTalents.clear();
	}

	// —— 存档 ——

	private static final String KIND			= "kind";
	private static final String CHOSEN			= "chosen";
	private static final String TRIG_INIT		= "trigInit";
	private static final String TRIG_LOW		= "trigLow";
	private static final String TRIG_MID		= "trigMid";
	private static final String TRIG_BOSS		= "trigBoss";
	private static final String PENDING_INIT	= "pendingInit";
	private static final String SOULS			= "souls";
	private static final String STASH_WEP		= "stashWep";
	private static final String STASH_WEP2		= "stashWep2";
	private static final String DKS_FORM		= "dksForm";
	private static final String DKS_SOUL		= "dksSoul";
	private static final String DKS_CURSED		= "dksCursed";
	private static final String PUCCI_LOW_HP	= "pucciLowHp";
	private static final String PUCCI_EVOLVED	= "pucciEvolved";

	public void storeInBundle( Bundle bundle ){
		bundle.put( KIND, kind == null ? "" : kind );

		Bundle chosenBundle = new Bundle();
		for (String key : chosenTalents.keySet()){
			chosenBundle.put( key, chosenTalents.get( key ) );
		}
		bundle.put( CHOSEN, chosenBundle );

		bundle.put( TRIG_INIT, triggeredInitial );
		bundle.put( TRIG_LOW, triggeredLow );
		bundle.put( TRIG_MID, triggeredMid );
		bundle.put( TRIG_BOSS, triggeredBoss );
		bundle.put( PENDING_INIT, pendingInitial );
		bundle.put( SOULS, souls.toArray( new String[0] ) );

		if (stashedWeapon != null){
			bundle.put( STASH_WEP, stashedWeapon );
		}
		if (stashedSecondWep != null){
			bundle.put( STASH_WEP2, stashedSecondWep );
		}
		bundle.put( DKS_FORM, darkSwordForm );
		bundle.put( DKS_SOUL, darkSwordSoulBonus );
		bundle.put( DKS_CURSED, darkSwordCursed );
		bundle.put( PUCCI_LOW_HP, pucciLowHpCount );
		bundle.put( PUCCI_EVOLVED, pucciEvolved );
	}

	public void restoreFromBundle( Bundle bundle ){
		String k = bundle.getString( KIND );
		kind = (k == null || k.isEmpty()) ? null : k;

		if (bundle.contains( CHOSEN )){
			Bundle chosenBundle = bundle.getBundle( CHOSEN );
			for (String key : chosenBundle.getKeys()){
				chosenTalents.put( key, chosenBundle.getInt( key ) );
			}
		}

		triggeredInitial	= bundle.getBoolean( TRIG_INIT );
		triggeredLow		= bundle.getBoolean( TRIG_LOW );
		triggeredMid		= bundle.getBoolean( TRIG_MID );
		triggeredBoss		= bundle.getBoolean( TRIG_BOSS );
		pendingInitial		= bundle.getBoolean( PENDING_INIT );

		if (bundle.contains( SOULS )){
			String[] arr = bundle.getStringArray( SOULS );
			if (arr != null){
				for (String s : arr){
					souls.add( s );
				}
			}
		}

		if (bundle.contains( STASH_WEP )){
			stashedWeapon = (com.shatteredpixel.shatteredpixeldungeon.items.Item) bundle.get( STASH_WEP );
		}
		if (bundle.contains( STASH_WEP2 )){
			stashedSecondWep = (com.shatteredpixel.shatteredpixeldungeon.items.Item) bundle.get( STASH_WEP2 );
		}
		darkSwordForm = bundle.contains( DKS_FORM ) ? Math.max( 1, bundle.getInt( DKS_FORM ) ) : 1;
		darkSwordSoulBonus = bundle.contains( DKS_SOUL ) ? Math.max( 0, bundle.getInt( DKS_SOUL ) ) : 0;
		darkSwordCursed = bundle.contains( DKS_CURSED ) && bundle.getBoolean( DKS_CURSED );
		pucciLowHpCount = bundle.contains( PUCCI_LOW_HP ) ? Math.max( 0, bundle.getInt( PUCCI_LOW_HP ) ) : 0;
		pucciEvolved = bundle.contains( PUCCI_EVOLVED ) && bundle.getBoolean( PUCCI_EVOLVED );
	}
}