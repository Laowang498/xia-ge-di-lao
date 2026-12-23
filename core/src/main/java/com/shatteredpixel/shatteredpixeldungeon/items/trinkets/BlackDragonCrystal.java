package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** 不可思议的黑龙水晶：持有时每局额外 1 次花园传说天赋选择。 */
public class BlackDragonCrystal extends SuperTrinket {

	{
		image = ItemSpriteSheet.BLACK_DRAGON_CRYSTAL;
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

	public static boolean held() {
		return SuperTrinketSystem.enabled() && SuperTrinketSystem.installed(BlackDragonCrystal.class);
	}
}
