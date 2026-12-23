package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** 超*凝血试管：原版总治疗倍率，取消每回合上限。 */
public class SuperVialOfBlood extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_VIAL_OF_BLOOD;
	}

	public static float totalHealMultiplier(int level) {
		if (level < 0) return 1f;
		return 1f + 0.125f * (level + 1);
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc",
					Messages.decimalFormat("#.##", 100 * (totalHealMultiplier(lvl) - 1f)));
		}
		return Messages.get(this, "typical_stats_desc",
				Messages.decimalFormat("#.##", 100 * (totalHealMultiplier(0) - 1f)));
	}
}
