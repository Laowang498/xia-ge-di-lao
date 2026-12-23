package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** 超*陷阱元件：原版效果 + 铲子挖观察者已解锁陷阱/收纳/投掷放置。 */
public class SuperTrapMechanism extends SuperTrinket {

	private final ArrayList<Boolean> levelFeels = new ArrayList<>();
	private int shuffles = 0;

	{
		image = ItemSpriteSheet.SUPER_TRAP_MECHANISM;
	}

	public static float overrideNormalLevelChance(int level) {
		if (level < 0) return 0f;
		return 0.25f + 0.25f * level;
	}

	public static float revealHiddenTrapChance(int level) {
		if (level < 0) return 0f;
		return 0.10f + 0.10f * level;
	}

	@Override
	public String statsDesc() {
		int lvl = activeLevel();
		if (isIdentified()) {
			return Messages.get(this, "stats_desc",
					(int) (100 * overrideNormalLevelChance(lvl)),
					(int) (100 * revealHiddenTrapChance(lvl)));
		}
		return Messages.get(this, "typical_stats_desc",
				(int) (100 * overrideNormalLevelChance(0)),
				(int) (100 * revealHiddenTrapChance(0)));
	}

	/**
	 * 铲子挖掘陷阱：只允许观察者已解锁的陷阱；挖出后放进背包，投掷重新放置。
	 * @return true 表示本格挖到了陷阱（调用方不再按植物处理）
	 */
	public static boolean digTrap(com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero hero, int cell) {
		if (Dungeon.level == null || hero == null || !SuperTrinketSystem.enabled()) return false;
		if (!SuperTrinketSystem.installed(SuperTrapMechanism.class)) return false;
		com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap trap = Dungeon.level.traps.get(cell);
		if (trap == null) return false;
		if (!com.shatteredpixel.shatteredpixeldungeon.SpectatorUnlock.isUnlocked(trap.getClass())) {
			com.shatteredpixel.shatteredpixeldungeon.utils.GLog.w(Messages.get(SuperTrapMechanism.class, "trap_locked"));
			return true;
		}
		Dungeon.level.traps.remove(cell);
		com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene.updateMap(cell);
		SuperTrapItem item = new SuperTrapItem(trap.getClass(), trap.name());
		if (!item.collect(hero.belongings.backpack)) {
			Dungeon.level.drop(item, hero.pos);
		}
		com.shatteredpixel.shatteredpixeldungeon.utils.GLog.p(Messages.get(SuperTrapMechanism.class, "trap_dig", trap.name()));
		return true;
	}

	public static Level.Feeling getNextFeeling() {
		SuperTrapMechanism mech = Dungeon.hero == null ? null : Dungeon.hero.belongings.getItem(SuperTrapMechanism.class);
		if (mech == null || !SuperTrinketSystem.enabled() || !mech.isActiveCopy()) return null;
		if (mech.levelFeels.isEmpty()) {
			Random.pushGenerator(Dungeon.seed + 1);
			mech.levelFeels.add(true);
			mech.levelFeels.add(true);
			mech.levelFeels.add(true);
			mech.levelFeels.add(false);
			mech.levelFeels.add(false);
			mech.levelFeels.add(false);
			for (int i = 0; i <= mech.shuffles; i++) Random.shuffle(mech.levelFeels);
			mech.shuffles++;
			Random.popGenerator();
		}
		return mech.levelFeels.remove(0) ? Level.Feeling.TRAPS : Level.Feeling.CHASM;
	}

	private static final String FEELS = "feels";
	private static final String SHUFFLES = "shuffles";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		boolean[] arr = new boolean[levelFeels.size()];
		for (int i = 0; i < arr.length; i++) arr[i] = levelFeels.get(i);
		bundle.put(FEELS, arr);
		bundle.put(SHUFFLES, shuffles);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		levelFeels.clear();
		if (bundle.contains(FEELS)) for (boolean b : bundle.getBooleanArray(FEELS)) levelFeels.add(b);
		shuffles = bundle.getInt(SHUFFLES);
	}
}
