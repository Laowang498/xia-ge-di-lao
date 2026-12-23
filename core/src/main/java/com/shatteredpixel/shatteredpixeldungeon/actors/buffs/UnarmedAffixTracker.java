/*
 * 虾哥地牢 · 空手词条状态（2026-11-20）
 * 透体之拳：累计空手命中 3 次后，下一次命中发射拳风。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.watabou.utils.Bundle;

public class UnarmedAffixTracker extends Buff {

	public int punchHits = 0;
	public boolean punchPrimed = false;

	{
		type = buffType.NEUTRAL;
		announced = false;
	}

	@Override
	public boolean act() {
		spend(TICK);
		return true;
	}

	private static final String HITS = "unarmed_punch_hits";
	private static final String PRIMED = "unarmed_punch_primed";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(HITS, punchHits);
		bundle.put(PRIMED, punchPrimed);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		punchHits = bundle.contains(HITS) ? bundle.getInt(HITS) : 0;
		punchPrimed = bundle.contains(PRIMED) && bundle.getBoolean(PRIMED);
	}
}
