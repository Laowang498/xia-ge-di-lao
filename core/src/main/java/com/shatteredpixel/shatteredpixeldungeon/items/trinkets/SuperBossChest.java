package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** BOSS宝箱：BOSS 死亡时在房间内生成金宝箱 + 钥匙。 */
public class SuperBossChest extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_BOSS_CHEST;
	}

	@Override
	protected int upgradeEnergyCost() {
		return 0;
	}

	@Override
	public boolean canUpgradeInAlchemy() {
		return false;
	}

	@Override
	public String statsDesc() {
		return Messages.get(this, "stats_desc");
	}
}
