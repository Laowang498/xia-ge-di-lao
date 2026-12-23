/*
 * 灵魂披风·无实体计时（2026-10-29）
 *
 * 每 4 回合（5 级起 3 回合）在英雄回合结束时获得 1 回合 EtherealForm。
 * 只在该甲装备时存在；换甲/死亡/非英雄自检移除。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.SoulCloakArmor;
import com.watabou.utils.Bundle;

public class SoulCloakTracker extends Buff {

	private int ticks = 0;

	private static final String TICKS = "ticks";

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive()
				|| !(hero.belongings != null && hero.belongings.armor() instanceof SoulCloakArmor)){
			detach();
			return true;
		}

		int interval = SoulCloakArmor.etherealInterval( ((SoulCloakArmor) hero.belongings.armor()).buffedLvl() );
		if (++ticks >= interval){
			ticks = 0;
			Buff.prolong( hero, EtherealForm.class, 1f );
		}
		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( TICKS, ticks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		ticks = bundle.getInt( TICKS );
	}
}
