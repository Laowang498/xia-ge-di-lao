package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/** 卢登的回响：魔法飞弹命中后，对 2 格内其他敌人追加 2 枚小飞弹。 */
public class SuperLudenEcho extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_LUDEN_ECHO;
	}

	public static int minDamage(int level) {
		return 2 + Math.max(0, level);
	}

	public static int maxDamage(int level) {
		return 5 + Math.max(0, level);
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", minDamage(lvl), maxDamage(lvl), minDamage(lvl + 1), maxDamage(lvl + 1));
		}
		return Messages.get(this, "typical_stats_desc", minDamage(0), maxDamage(0));
	}
}
