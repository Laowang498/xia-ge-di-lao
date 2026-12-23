package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;

/** 克苏鲁之眼：非 BOSS 单位发现你时，999 魔法激光；冷却 300-15×等级。 */
public class CthulhuEyeTrinket extends SuperTrinket {

	private int cooldown = 0;

	{
		image = ItemSpriteSheet.CTHULHU_EYE_TRINKET;
	}

	public static int cooldownFor(int level) {
		return Math.max(30, 300 - 15 * Math.max(0, level));
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", cooldownFor(lvl), cooldownFor(lvl + 1));
		}
		return Messages.get(this, "typical_stats_desc", cooldownFor(0));
	}

	public static void onMobNoticed(Mob mob) {
		if (mob == null || Dungeon.hero == null) return;
		CthulhuEyeTrinket eye = Dungeon.hero.belongings.getItem(CthulhuEyeTrinket.class);
		if (eye == null || !SuperTrinketSystem.enabled() || !eye.isActiveCopy()) return;
		if (eye.cooldown > 0) return;
		if (Char.hasProp(mob, Char.Property.BOSS) || Char.hasProp(mob, Char.Property.MINIBOSS)) return;
		eye.cooldown = cooldownFor(eye.buffedLvl());
		fire(Dungeon.hero, mob);
	}

	private static void fire(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero, Mob mob) {
		if (hero.sprite != null && hero.sprite.parent != null) {
			MagicMissile.boltFromChar(hero.sprite.parent,
					MagicMissile.RAINBOW, hero.sprite, mob.pos, null);
		}
		mob.damage(999, hero);
	}

	public static class CthulhuEyeTracker extends Buff {
		@Override
		public boolean act() {
			CthulhuEyeTrinket eye = Dungeon.hero == null ? null : Dungeon.hero.belongings.getItem(CthulhuEyeTrinket.class);
			if (eye == null || !SuperTrinketSystem.enabled() || !eye.isActiveCopy()) {
				detach();
				return true;
			}
			if (eye.cooldown > 0) eye.cooldown--;
			spend(1f);
			return true;
		}
	}

	private static final String COOLDOWN = "cooldown";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(COOLDOWN, cooldown);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		cooldown = bundle.getInt(COOLDOWN);
		if (cooldown < 0) cooldown = 0;
	}
}
