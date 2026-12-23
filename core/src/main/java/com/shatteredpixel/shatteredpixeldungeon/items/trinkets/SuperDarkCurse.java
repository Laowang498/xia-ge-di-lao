package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

/**
 * 黑暗诅咒：非 BOSS/非机械敌人首次发现你时恐惧；黑暗系列怪出现率提升。
 */
public class SuperDarkCurse extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_DARK_CURSE;
	}

	public static int fearDuration(int level) {
		return 5 + Math.max(0, level);
	}

	public static float darkSpawnBonus(int level) {
		return 0.02f + 0.01f * Math.max(0, level);
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc",
					fearDuration(lvl), (int) (darkSpawnBonus(lvl) * 100),
					fearDuration(lvl + 1), (int) (darkSpawnBonus(lvl + 1) * 100));
		}
		return Messages.get(this, "typical_stats_desc", fearDuration(0), (int) (darkSpawnBonus(0) * 100));
	}
}
