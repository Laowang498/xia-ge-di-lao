/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 传说天赋「悟心之拳」状态：
 *  - 已领悟的 4 项效果（无心 / 无躁 / 无我 / 无为）
 *  - 已发放追加领悟的等级节点（10/20/30/40）
 *  - 装备任意武器后永久失效
 *  - 隐藏「空无之拳」解锁状态
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.legend;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.watabou.utils.Bundle;

import java.util.HashSet;

public class MindFistTracker extends Buff {

	public enum Insight {
		WUXIN,   // 无心：免疫恐惧 + 10% 化解近战并反弹
		WUZAO,   // 无躁：灵视 + 空手 25% 暴击
		WUWO,    // 无我：怪物每 5 次行动失去索敌
		WUWEI    // 无为：每 3 次行动获得一次零耗时行动
	}

	public final HashSet<Insight> insights = new HashSet<>();
	public final HashSet<Integer> grantedLevels = new HashSet<>();
	public boolean disabled = false;
	public boolean voidFistUnlocked = false;
	/** 空无之拳：本层是否击杀过初始怪（onFloorCreated 重置）。 */
	public boolean floorInitialKilled = false;
	/** 上一层是否击杀过初始怪（新楼层创建时暂存，onFloorDescend 判定后清空）。 */
	public boolean prevFloorInitialKilled = false;
	public int floorDepth = -1;

	{
		type = buffType.NEUTRAL;
		announced = false;
		//2026-11-24 玩家口径：进宝库/安卡复活会走 Hero.live() 清除非持久 buff，
		//悟心之拳在宝库/支线副本不得失效，这里标记随复活保留（棱晶快照兜底见 EscapeCrystal）
		revivePersists = true;
	}

	@Override
	public boolean act() {
		//无为的计数器必须常驻（复活/进宝库后会丢 Buff，这里每回合兜底补挂）
		if (!disabled && insights.contains( Insight.WUWEI ) && target instanceof Hero) {
			Buff.affect( (Hero) target, MindFistNoAction.class );
		}
		spend( TICK );
		return true;
	}

	public static MindFistTracker get( Hero hero ) {
		return hero == null ? null : hero.buff( MindFistTracker.class );
	}

	/** 是否已领悟并处于生效状态（失效后一律 false）。 */
	public static boolean hasInsight( Hero hero, Insight insight ) {
		if (hero == null || insight == null) return false;
		if (!Dungeon.hasLegendTalent( LegendTalent.MIND_FIST )) return false;
		MindFistTracker t = get( hero );
		return t != null && !t.disabled && t.insights.contains( insight );
	}

	/** 是否已永久失效（装备武器后）。 */
	public static boolean isDisabled( Hero hero ) {
		MindFistTracker t = get( hero );
		return t != null && t.disabled;
	}

	/** 空无之拳是否处于生效状态。 */
	public static boolean hasVoidFist( Hero hero ) {
		MindFistTracker t = get( hero );
		return t != null && !t.disabled && t.voidFistUnlocked
				&& Dungeon.hasLegendTalent( LegendTalent.MIND_FIST );
	}

	/** 装备任意武器：永久失效（本局不恢复）。 */
	public static void onWeaponEquipped( Hero hero ) {
		MindFistTracker t = get( hero );
		if (t == null || t.disabled) return;
		t.disabled = true;
		if (hero != null) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.n( "悟心之拳：你握住了武器，心拳之意消散了" );
		}
	}

	/** 已解锁效果名（用于已选天赋描述）。 */
	public String unlockedEffectNames() {
		if (disabled) return "已失效";
		StringBuilder sb = new StringBuilder();
		for (Insight i : Insight.values()) {
			if (!insights.contains( i )) continue;
			if (sb.length() > 0) sb.append( " / " );
			sb.append( title( i ) );
		}
		if (voidFistUnlocked) {
			if (sb.length() > 0) sb.append( " / " );
			sb.append( "空无之拳" );
		}
		return sb.toString();
	}

	public static String title( Insight i ) {
		switch (i) {
			case WUXIN: return "无心";
			case WUZAO: return "无躁";
			case WUWO:  return "无我";
			case WUWEI: return "无为";
			default:    return "";
		}
	}

	private static final String INSIGHTS = "mind_insights";
	private static final String LEVELS   = "mind_levels";
	private static final String DISABLED = "mind_disabled";
	private static final String VOID     = "mind_void";
	private static final String FLOOR_KILLED = "mind_floor_killed";
	private static final String PREV_KILLED  = "mind_prev_floor_killed";
	private static final String FLOOR_DEPTH  = "mind_floor_depth";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		String[] names = new String[insights.size()];
		int n = 0;
		for (Insight i : insights) names[n++] = i.name();
		bundle.put( INSIGHTS, names );
		int[] lv = new int[grantedLevels.size()];
		n = 0;
		for (int l : grantedLevels) lv[n++] = l;
		bundle.put( LEVELS, lv );
		bundle.put( DISABLED, disabled );
		bundle.put( VOID, voidFistUnlocked );
		bundle.put( FLOOR_KILLED, floorInitialKilled );
		bundle.put( PREV_KILLED, prevFloorInitialKilled );
		bundle.put( FLOOR_DEPTH, floorDepth );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		insights.clear();
		if (bundle.contains( INSIGHTS )) {
			for (String s : bundle.getStringArray( INSIGHTS )) {
				try {
					insights.add( Insight.valueOf( s ) );
				} catch (Exception ignored) {}
			}
		}
		grantedLevels.clear();
		if (bundle.contains( LEVELS )) {
			for (int l : bundle.getIntArray( LEVELS )) grantedLevels.add( l );
		}
		disabled = bundle.contains( DISABLED ) && bundle.getBoolean( DISABLED );
		voidFistUnlocked = bundle.contains( VOID ) && bundle.getBoolean( VOID );
		floorInitialKilled = bundle.contains( FLOOR_KILLED ) && bundle.getBoolean( FLOOR_KILLED );
		prevFloorInitialKilled = bundle.contains( PREV_KILLED ) && bundle.getBoolean( PREV_KILLED );
		floorDepth = bundle.contains( FLOOR_DEPTH ) ? bundle.getInt( FLOOR_DEPTH ) : -1;
	}
}
