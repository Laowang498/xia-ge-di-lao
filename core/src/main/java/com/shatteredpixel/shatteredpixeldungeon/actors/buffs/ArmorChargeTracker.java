/*
 * 护甲充能跟踪器（2026-11-18）
 *
 * 每 3 个英雄回合恢复 1% 充能，受 RingOfEnergy.armorChargeMultiplier（充能速度）增幅。
 * 充能值保存在护甲对象上，换甲保留、读档保留。
 * 只服务实现 ChargeableArmor 的护甲（复苏甲 / 自爆铠甲 / 高爆铠甲）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.ChargeableArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.rings.RingOfEnergy;
import com.watabou.utils.Bundle;

public class ArmorChargeTracker extends Buff {

	private float frac = 0f;

	private static final String FRAC = "ac_frac";

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive() || hero.belongings == null
				|| !(hero.belongings.armor() instanceof ChargeableArmor)){
			detach();
			return true;
		}

		ChargeableArmor armor = (ChargeableArmor) hero.belongings.armor();
		if (armor.isFullyCharged()){
			frac = 0f;
		} else {
			frac += RingOfEnergy.armorChargeMultiplier( hero ) / 3f;
			if (frac >= 1f){
				int gain = (int) frac;
				frac -= gain;
				armor.addCharge( gain );
			}
		}

		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( FRAC, frac );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		frac = bundle.getFloat( FRAC );
	}
}
