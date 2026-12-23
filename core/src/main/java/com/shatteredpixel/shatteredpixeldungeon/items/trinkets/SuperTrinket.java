/*
 * 虾哥地牢 · 超级饰品基类（2026-10-29）
 *
 * 与普通饰品的区别：
 *  - 炼金升级/制作能量翻倍（12/16/20）；
 *  - 同类只允许一个生效（见 SuperTrinketSystem.activeLevel）；
 *  - 主动型子类实现 AC_USE，可放入快捷栏；
 *  - 描述只显示「描述 + 数值」，不显示注释。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;

import java.util.ArrayList;

public abstract class SuperTrinket extends Trinket {

	public static final String AC_USE = "USE";

	public boolean transmuted = false;
	// 随物品保存，嬗变后继续计时，丢下再拾取也不会串用其它饰品的进度。
	int changeTurns = 0;

	{
		unique = true;
	}

	@Override
	public String name() {
		return transmuted ? Messages.get(SuperTrinket.class, "transmuted_prefix", super.name()) : super.name();
	}

	/** 超级饰品制作/升级费用：普通饰品的 2 倍。 */
	@Override
	protected int upgradeEnergyCost() {
		return 12 + 4 * Math.max(0, level());
	}

	public boolean isSuperTrinket() {
		return true;
	}

	/** 是否主动型（决定快捷栏是否可用）。 */
	public boolean activeUse() {
		return false;
	}

	/** 主动型子类在构造器里设置 defaultAction = AC_USE。 */
	protected void makeActive() {
		defaultAction = AC_USE;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		if (activeUse()) {
			actions.add(AC_USE);
		}
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);
		if (AC_USE.equals(action) && activeUse()) {
			if (!SuperTrinketSystem.enabled()) {
				return;
			}
			if (!SuperTrinketSystem.isActive(this)) {
				return;
			}
			useSuper(hero);
		}
	}

	/** 主动型的具体效果；子类覆写。 */
	protected void useSuper(Hero hero) {
		// 默认无主动效果
	}

	/** 当前生效等级（同类取最高等级；没有生效返回 -1）。 */
	protected int activeLevel() {
		return SuperTrinketSystem.activeLevel(getClass());
	}

	/** 当前是否为本类生效的那一件。 */
	public boolean isActiveCopy() {
		return SuperTrinketSystem.isActive(this);
	}

	@Override
	public String info() {
		String info = super.info();
		if (!SuperTrinketSystem.enabled()) {
			info += "\n\n" + Messages.get(SuperTrinket.class, "disabled");
		}
		return info;
	}

	public static int activeLevel(Class<? extends SuperTrinket> type) {
		return SuperTrinketSystem.activeLevel(type);
	}

	public static boolean installed(Class<? extends SuperTrinket> type) {
		return SuperTrinketSystem.activeLevel(type) >= 0;
	}

	public static int activeLevelOrZero(Class<? extends SuperTrinket> type) {
		return Math.max(0, SuperTrinketSystem.activeLevel(type));
	}

	protected static int levelOf(Class<? extends SuperTrinket> type) {
		return SuperTrinketSystem.activeLevel(type);
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	private static final String TRANSMUTED = "transmuted";
	private static final String CHANGE_TURNS = "change_turns";

	@Override
	public void storeInBundle(com.watabou.utils.Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TRANSMUTED, transmuted);
		bundle.put(CHANGE_TURNS, changeTurns);
	}

	@Override
	public void restoreFromBundle(com.watabou.utils.Bundle bundle) {
		super.restoreFromBundle(bundle);
		transmuted = bundle.contains(TRANSMUTED) && bundle.getBoolean(TRANSMUTED);
		changeTurns = bundle.getInt(CHANGE_TURNS);
	}
}
