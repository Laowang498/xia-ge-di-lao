/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 魔法斗篷充能计时器：装备星夜斗篷/宇宙斗篷时挂载，每回合为对应斗篷累积百分比充能。
 * - 星夜斗篷：每 4 回合 +2%（持有充能 buff 时 +3%）
 * - 宇宙斗篷：每 7 回合 +1%（持有充能 buff 时 +3%）
 * 设计要点（BUG 044 教训）：充能数值存于护甲物品实例（随档持久化），本 Buff 只负责计时；
 * revivePersists=true 保证死亡复活后不断链；act() 自检兜底（未装备对应斗篷即自行移除）。
 */
package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.CosmicCloak;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.StarNightCloak;

public class MagicCloakCharger extends Buff {

	{
		//死亡复活后保留：充能计时不得因清 buff 断链
		revivePersists = true;
	}

	@Override
	public boolean act() {
		if (!(target instanceof Hero)){
			detach();
			return true;
		}
		Hero hero = (Hero) target;
		if (hero.belongings != null && hero.belongings.armor instanceof StarNightCloak){
			((StarNightCloak) hero.belongings.armor).tickCharge( hero );
		} else if (hero.belongings != null && hero.belongings.armor instanceof CosmicCloak){
			((CosmicCloak) hero.belongings.armor).tickCharge( hero );
		} else {
			//未装备对应斗篷：自行移除（换装/掉包兜底）
			detach();
			return true;
		}
		spend( TICK );
		return true;
	}
}