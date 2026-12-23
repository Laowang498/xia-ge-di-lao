/*
 * 多兰护甲·充能（2026-11-03）
 *
 * 穿着多兰护甲期间挂载（doEquip 挂 / doUnequip 卸 / act 自检）：
 *  - 每回合充能 +1%（受充能速度属性影响，见 DoranArmor.chargePerTurn）；
 *  - 生命水晶恢复期间（DoranRegen 存在）不充能，恢复结束从 0 重新充能；
 *  - 充能值存于护甲实例（随物品入档），本 Buff 只负责推进。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.DoranArmor;
import com.watabou.utils.Bundle;

public class DoranChargeTracker extends Buff {

	{
		type = buffType.POSITIVE;
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive()
				|| !(hero.belongings != null && hero.belongings.armor() instanceof DoranArmor)){
			detach();
			return true;
		}
		DoranArmor armor = (DoranArmor) hero.belongings.armor();

		//恢复期间不充能（触发消耗后从 0 重新充）
		if (hero.buff( DoranRegen.class ) == null){
			armor.addCharge( DoranArmor.chargePerTurn( hero ) );
		}

		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
	}
}
