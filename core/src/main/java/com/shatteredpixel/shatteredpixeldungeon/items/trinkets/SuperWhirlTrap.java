package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** 超级旋风无敌逆天陷阱元件：继承超*陷阱元件 + 陷阱伤害 +10%+10%/级。 */
public class SuperWhirlTrap extends SuperTrapMechanism {

	{
		image = ItemSpriteSheet.SUPER_WHIRL_TRAP;
	}

	public static float trapDamageMultiplier(int level) {
		if (level < 0) return 1f;
		return 1f + 0.10f + 0.10f * level;
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", (int) (100 * (trapDamageMultiplier(lvl) - 1f)));
		}
		return Messages.get(this, "typical_stats_desc", 10);
	}
}
