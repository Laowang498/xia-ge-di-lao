/*
 * 亚特兰蒂斯之甲·能量恢复跟踪器（2026-10-29）
 *
 * 基础 3 回合 +1；受 RingOfEnergy.armorChargeMultiplier（充能速度）与
 * Recharging 充能 BUFF 增幅；能量本身存在护甲对象上，换甲后保留。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.AtlantisArmor;
import com.watabou.utils.Bundle;

public class AtlantisEnergyTracker extends Buff {

	private float frac = 0f;

	private static final String FRAC = "atl_frac";

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive()
				|| !(hero.belongings != null && hero.belongings.armor() instanceof AtlantisArmor)){
			detach();
			return true;
		}

		AtlantisArmor armor = (AtlantisArmor) hero.belongings.armor();
		int max = armor.energyMax();
		if (armor.energy() >= max){
			frac = 0f;
		} else {
			frac += AtlantisArmor.energyPer3Turns( hero ) / AtlantisArmor.REGEN_TURNS;
			int gain = (int) frac;
			if (gain > 0){
				frac -= gain;
				armor.addEnergy( gain );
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
