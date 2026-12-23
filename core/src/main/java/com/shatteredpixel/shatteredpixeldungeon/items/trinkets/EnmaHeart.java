package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** 阎魔之心：烈火之心的进阶，追加近战/远程点火。 */
public class EnmaHeart extends SuperFlameHeart {

	{
		image = ItemSpriteSheet.SUPER_ENMA_HEART;
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc",
					fireBonus(lvl), conversion(lvl), fireBonus(lvl + 1), conversion(lvl + 1));
		}
		return Messages.get(this, "typical_stats_desc", fireBonus(0), conversion(0));
	}
}
