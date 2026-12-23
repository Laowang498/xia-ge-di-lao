/*
 * 寒冰护甲·穿戴期逐回合结算（2026-11-03）
 *
 * 穿着寒冰护甲期间挂载（doEquip 挂 / doUnequip 卸 / act 自检）：
 *  - 护甲不施加冻伤；只有穿戴者身上实际带有冻伤（Chill）时，冰甲状态才生效（玩家口径 2026-11-03）；
 *  - 冰甲修复：冰甲状态生效期间每回合耐久 +1（不低于 0）；
 *  - 20~24 层环境损耗：每 10 回合耐久 -1（仅穿着时；破碎走 BreakableMail 统一序列）。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.IceArmor;
import com.watabou.utils.Bundle;

public class IceArmorTracker extends Buff {

	/** 20~24 层环境损耗计数（每 10 回合 -1 耐久）。 */
	private int ambientTicks = 0;

	private static final String AMBIENT_TICKS = "ambient_ticks";

	{
		type = buffType.POSITIVE; //整体是正面装备状态（冻伤子图标由 Chill 自己显示）
	}

	@Override
	public boolean act() {
		Hero hero = target instanceof Hero ? (Hero) target : null;
		if (hero == null || !hero.isAlive()
				|| !(hero.belongings != null && hero.belongings.armor() instanceof IceArmor)){
			detach();
			return true;
		}
		IceArmor armor = (IceArmor) hero.belongings.armor();

		if (armor.isIceStateActive()){
			//冰甲修复：每回合耐久 +1
			armor.repairTick();
		}

		//20~24 层环境损耗：每 10 回合 -1 耐久
		int depth = Dungeon.depth;
		if (depth >= 20 && depth <= 24){
			if (++ambientTicks >= 10){
				ambientTicks = 0;
				armor.ambientHit( hero );
			}
		} else {
			ambientTicks = 0;
		}

		spend( TICK );
		return true;
	}

	@Override
	public void storeInBundle( Bundle bundle ) {
		super.storeInBundle( bundle );
		bundle.put( AMBIENT_TICKS, ambientTicks );
	}

	@Override
	public void restoreFromBundle( Bundle bundle ) {
		super.restoreFromBundle( bundle );
		ambientTicks = bundle.getInt( AMBIENT_TICKS );
	}
}
