/*
 * 无畏先锋甲·开战增益 BUFF（2026-11-18）
 *
 * 战斗开始时若不在冷却：最小抵挡 +roll(1+lvl/2 ~ 4+2*lvl)，持续 10 个英雄回合；
 * 战斗结束：移除加成并进入 20 回合冷却（按英雄回合计）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.VanguardArmor;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

public class VanguardArmorBuff extends Buff {

	private int bonus = 0;
	private int bonusTurns = 0;
	private int cooldown = 0;

	private static final String BONUS = "vb_bonus";
	private static final String BONUS_TURNS = "vb_turns";
	private static final String COOLDOWN = "vb_cd";

	public static void trigger( Hero hero ){
		if (hero == null || hero.belongings == null) return;
		if (!(hero.belongings.armor() instanceof VanguardArmor)) return;
		VanguardArmor armor = (VanguardArmor) hero.belongings.armor();
		VanguardArmorBuff b = Buff.affect( hero, VanguardArmorBuff.class );
		if (b.bonusTurns > 0 || b.cooldown > 0) return;
		int lvl = armor.buffedLvl();
		b.bonus = Random.IntRange( 1 + lvl/2, 4 + 2*lvl );
		b.bonusTurns = 10;
	}

	public static void endCombat( Hero hero ){
		if (hero == null) return;
		VanguardArmorBuff b = hero.buff( VanguardArmorBuff.class );
		if (b == null) return;
		if (b.bonusTurns > 0) b.bonusTurns = 0;
		b.cooldown = 20;
	}

	/** 当前最小抵挡加成（未触发/已结束 → 0）。 */
	public static int bonus( Hero hero ){
		if (hero == null) return 0;
		VanguardArmorBuff b = hero.buff( VanguardArmorBuff.class );
		return b == null ? 0 : (b.bonusTurns > 0 ? b.bonus : 0);
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive() || hero.belongings == null
				|| !(hero.belongings.armor() instanceof VanguardArmor)){
			detach();
			return true;
		}
		if (bonusTurns > 0){
			bonusTurns--;
		} else if (cooldown > 0){
			cooldown--;
		}
		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( BONUS, bonus );
		bundle.put( BONUS_TURNS, bonusTurns );
		bundle.put( COOLDOWN, cooldown );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		bonus = bundle.getInt( BONUS );
		bonusTurns = bundle.getInt( BONUS_TURNS );
		cooldown = bundle.getInt( COOLDOWN );
	}
}
