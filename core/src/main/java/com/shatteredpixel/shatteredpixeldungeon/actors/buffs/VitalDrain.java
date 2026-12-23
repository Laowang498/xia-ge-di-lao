/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * Custom buff：黑暗行走机器人·生命吸取（挂在被吸取的目标身上）。
 * 机制：
 *  - 首次吸取瞬间记录目标的最大生命值 baseHT；
 *  - 立即降低 15% × baseHT，此后由行走机器人每回合再降低 5% × baseHT；
 *  - 总降低上限 = 50% × baseHT（目标至少保留一半最大生命值）；
 *  - 多台行走机器人共用同一吸取池，总量不超过上限；
 *  - 目标为英雄时，最大生命值由 Hero.updateHT 动态重算，故本 buff 只记录 reduced，
 *    通过 Hero.updateHT 中的查询钩子统一扣除（照 Wounded / ZealotTalentFuncs 范式）；
 *    非英雄单位 HT 不重算，直接调整 HT。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class VitalDrain extends Buff {

	/** 首次吸取瞬间的目标最大生命值（吸取上限基准） */
	private int baseHT = 0;

	/** 当前已降低的最大生命值总量 */
	private int reduced = 0;

	private static final String BASE_HT = "base_ht";
	private static final String REDUCED = "reduced";

	/** 初始化吸取基准（仅在首次创建时调用一次） */
	public void init( int ht ) {
		baseHT = Math.max( 1, ht );
		spend( TICK );
	}

	public int baseHT() {
		return baseHT;
	}

	/** 供 Hero.updateHT 查询的当前降低总量 */
	public int reducedTotal() {
		return reduced;
	}

	/** 吸取上限 = 基准的 50% */
	public int cap() {
		return baseHT / 2;
	}

	public boolean atCap() {
		return reduced >= cap();
	}

	/** 吸取指定量（受 50% 上限限制），返回实际吸取量。 */
	public int drain( int amount ) {
		if (amount <= 0) return 0;
		int room = cap() - reduced;
		if (room <= 0) return 0;
		int actual = Math.min( amount, room );
		applyReduction( reduced + actual );
		return actual;
	}

	/** 返还指定量给目标，返回实际返还量；完全返还后自动移除。 */
	public int release( int amount ) {
		if (amount <= 0) return 0;
		int actual = Math.min( amount, reduced );
		if (actual <= 0) return 0;
		applyReduction( reduced - actual );
		if (reduced <= 0) detach();
		return actual;
	}

	/**
	 * 换层全额返还：把目标身上所有未返还的最大生命值一次性还清。
	 * 恢复的是「最大生命值」（HT），当前生命值（HP）不增加。
	 * 用途：黑暗行走机器人被留在旧楼层后，其衰竭/死亡返还不再触发，
	 *      故在下楼/换层时统一返还，避免玩家永久亏血上限。
	 */
	public static void refundAll( Char target ) {
		if (target == null) return;
		VitalDrain vd = target.buff( VitalDrain.class );
		if (vd == null || vd.reduced <= 0) return;
		vd.release( vd.reduced );
	}

	/** 应用降低总量变化（diff>0 表示进一步降低）。 */
	private void applyReduction( int newReduced ) {
		int diff = newReduced - reduced;
		reduced = newReduced;
		if (target instanceof Hero) {
			// 英雄最大生命值走 updateHT 动态重算（其中含本 buff 的扣除钩子）
			((Hero) target).updateHT( false );
		} else {
			target.HT -= diff;
			if (target.HT < 1) target.HT = 1;
		}
		if (target.HP > target.HT) target.HP = target.HT;
	}

	@Override
	public boolean act() {
		// 数值变化全部由行走机器人驱动，这里只维持存活并推进时间
		spend( TICK );
		return true;
	}

	@Override
	public void detach() {
		// 兜底：若仍有未返还的降低量，移除前先恢复
		if (reduced > 0) {
			int back = reduced;
			reduced = 0;
			if (target instanceof Hero) {
				((Hero) target).updateHT( false );
			} else if (target != null) {
				target.HT += back;
				if (target.HP > target.HT) target.HP = target.HT;
			}
		}
		super.detach();
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	@Override
	public String toString() {
		return "生命吸取";
	}

	@Override
	public String name() {
		return toString();
	}

	@Override
	public String desc() {
		return "最大生命值已被吸取，最多降低至原来的 50%。";
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BASE_HT, baseHT );
		bundle.put( REDUCED, reduced );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		baseHT = bundle.getInt( BASE_HT );
		reduced = bundle.getInt( REDUCED );
	}
}