package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.KindOfWeapon;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;

/** 烈火之心：每层一次给武器附烈焰；火伤增幅 + 烈焰武器转化。 */
public class SuperFlameHeart extends SuperTrinket {

	private int lastFloor = -1;

	{
		image = ItemSpriteSheet.SUPER_FLAME_HEART;
		makeActive();
	}

	/** 无尽循环（2026-11-16）：层号回退后“每层一次”应在新循环重新生效。 */
	public void onEndlessLoop(){
		lastFloor = -1;
	}

	@Override
	public boolean activeUse() {
		return true;
	}

	public static int fireBonus(int level) {
		return 15 + 5 * Math.max(0, level);
	}

	public static int conversion(int level) {
		return 25 + 5 * Math.max(0, level);
	}

	public static boolean passiveActive() {
		return Dungeon.level != null && Dungeon.hero != null
				&& SuperTrinketSystem.installed(SuperFlameHeart.class)
				&& Dungeon.level.map[Dungeon.hero.pos] != com.shatteredpixel.shatteredpixeldungeon.levels.Terrain.WATER;
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc", fireBonus(lvl), conversion(lvl), fireBonus(lvl + 1), conversion(lvl + 1));
		}
		return Messages.get(this, "typical_stats_desc", fireBonus(0), conversion(0));
	}

	@Override
	protected void useSuper(Hero hero) {
		if (!isActiveCopy()) return;
		int floor = Dungeon.depth * 100 + Dungeon.branch;
		if (lastFloor == floor) {
			GLog.w(Messages.get(this, "used_floor"));
			return;
		}
		KindOfWeapon wep = hero.belongings.weapon();
		if (wep == null) {
			GLog.w(Messages.get(this, "no_weapon"));
			return;
		}
		if (!(wep instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon)) {
			GLog.w(Messages.get(this, "no_weapon"));
			return;
		}
		com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon weapon =
				(com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon) wep;
		if (weapon.enchantment instanceof Blazing) {
			GLog.w(Messages.get(this, "already"));
			return;
		}
		weapon.enchant(new Blazing());
		lastFloor = floor;
		GLog.p(Messages.get(this, "enchanted", wep.name()));
		hero.spendAndNext(1f);
	}

	private static final String LAST_FLOOR = "last_floor";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(LAST_FLOOR, lastFloor);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		lastFloor = bundle.getInt(LAST_FLOOR);
	}
}
