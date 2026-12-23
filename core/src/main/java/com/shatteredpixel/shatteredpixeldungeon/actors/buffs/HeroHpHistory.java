/*
 * 英雄 3 回合 HP 历史（供时间领主被动「每7次攻击把英雄血量设为3回合前的数值」使用）。
 * 挂在英雄身上，每回合末记录当前 HP，环形保留最近 3 次。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.utils.Bundle;

public class HeroHpHistory extends Buff {

	private final int[] hist = new int[3];
	private final int[] posHist = new int[3];
	private int idx = 0;     // 下一个写入位
	private int count = 0;   // 已记录回合数

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	public static void ensure( Char ch ) {
		if (ch != null && ch.buff(HeroHpHistory.class) == null) {
			Buff.affect(ch, HeroHpHistory.class);
		}
	}

	/** 3 回合前的 HP；记录不足 3 回合时返回 -1（表示无有效基线）。 */
	public int hp3TurnsAgo() {
		if (count < 3) return -1;
		return hist[idx % 3];
	}

	/** 3 回合前所在格；记录不足 3 回合时返回 -1（无有效基线）。 */
	public int pos3TurnsAgo() {
		if (count < 3) return -1;
		return posHist[idx % 3];
	}

	@Override
	public boolean act() {
		hist[idx % 3] = target.HP;
		posHist[idx % 3] = target.pos;
		idx++;
		count++;
		spend(TICK);
		return true;
	}

	@Override
	public int icon() {
		return BuffIndicator.NONE;
	}

	private static final String HIST = "hist";
	private static final String POS_HIST = "pos_hist";
	private static final String IDX = "idx";
	private static final String COUNT = "count";

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( HIST, hist );
		bundle.put( POS_HIST, posHist );
		bundle.put( IDX, idx );
		bundle.put( COUNT, count );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		if (bundle.contains( HIST )) {
			int[] h = bundle.getIntArray( HIST );
			for (int i = 0; i < hist.length && i < h.length; i++) hist[i] = h[i];
		}
		if (bundle.contains( POS_HIST )) {
			int[] p = bundle.getIntArray( POS_HIST );
			for (int i = 0; i < posHist.length && i < p.length; i++) posHist[i] = p[i];
		}
		idx = bundle.getInt( IDX );
		count = bundle.getInt( COUNT );
	}
}