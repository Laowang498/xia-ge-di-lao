/*
 * 虾哥地牢 —— 机关师主动技「淘金热」挂在防御塔上的增益。
 *
 * 供 Tower 读取：攻速翻倍（间隔减半）、攻击力 +15%，可选射程翻倍。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.engineer;

import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.FlavourBuff;
import com.watabou.utils.Bundle;

public class TowerGoldRushBuff extends FlavourBuff {

	public float damagePct = 0.15f;
	public boolean rangeDouble = false;

	private static final String DAMAGE_PCT = "gold_rush_damage";
	private static final String RANGE_DOUBLE = "gold_rush_range";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(DAMAGE_PCT, damagePct);
		bundle.put(RANGE_DOUBLE, rangeDouble);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		damagePct = bundle.getFloat(DAMAGE_PCT);
		rangeDouble = bundle.getBoolean(RANGE_DOUBLE);
	}
}
