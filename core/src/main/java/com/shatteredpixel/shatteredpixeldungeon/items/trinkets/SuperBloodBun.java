package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.noosa.audio.Sample;

/**
 * 人血馒头：自残掉血按比例转金币。
 * 比例 2.0 / 2.5 / 3.0 / 3.5（0~3 级）；主动扣 10 HP（至少保留 1），不致死。
 */
public class SuperBloodBun extends SuperTrinket {

	{
		image = ItemSpriteSheet.SUPER_BLOOD_BUN;
		makeActive();
	}

	@Override
	public boolean activeUse() {
		return true;
	}

	public static float ratio(int level) {
		return 2f + 0.5f * Math.max(0, level);
	}

	public static int goldFor(int level, int hpLost) {
		if (hpLost <= 0) return 0;
		return (int) Math.floor(hpLost * ratio(level));
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc",
					Messages.decimalFormat("#.##", ratio(lvl)),
					Messages.decimalFormat("#.##", ratio(lvl + 1)));
		}
		return Messages.get(this, "typical_stats_desc", Messages.decimalFormat("#.##", ratio(0)));
	}

	@Override
	protected void useSuper(Hero hero) {
		if (!isActiveCopy() || hero.HP <= 1) return;
		int lost = Math.min(10, hero.HP - 1);
		if (lost <= 0) return;
		hero.HP -= lost;
		if (hero.sprite != null) {
			hero.sprite.showStatus(com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite.NEGATIVE, "-" + lost);
		}
		SuperTrinketHooks.onSelfDamage(hero, lost, this);
		Sample.INSTANCE.play(Assets.Sounds.HIT_STAB, 0.7f);
		hero.spendAndNext(1f);
	}
}
