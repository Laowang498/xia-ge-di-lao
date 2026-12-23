package com.shatteredpixel.shatteredpixeldungeon.items.trinkets;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.utils.Bundle;
import com.watabou.utils.Reflection;

/** 超*陷阱元件挖出的陷阱：放在背包，投掷到目标格重新布置。 */
public class SuperTrapItem extends Item {

	private Class<? extends Trap> trapClass;
	private String trapName;

	{
		image = ItemSpriteSheet.SUPER_TRAP_MECHANISM;
		stackable = false;
		defaultAction = AC_THROW;
		usesTargeting = true;
	}

	public SuperTrapItem() {}

	public SuperTrapItem(Class<? extends Trap> trapClass, String trapName) {
		this.trapClass = trapClass;
		this.trapName = trapName;
	}

	@Override
	public String name() {
		return Messages.get(this, "name", trapName == null ? "?" : trapName);
	}

	@Override
	public String desc() {
		return Messages.get(this, "desc", name());
	}

	@Override
	protected void onThrow(int cell) {
		if (trapClass == null || Dungeon.level == null) return;
		if (Dungeon.level.solid[cell] || Dungeon.level.pit[cell]) {
			GLog.w(Messages.get(this, "invalid"));
			super.onThrow(cell);
			return;
		}
		Trap trap = Reflection.newInstance(trapClass);
		trap.pos = cell;
		trap.visible = true;
		Dungeon.level.traps.put(cell, trap);
		GameScene.updateMap(cell);
		detach(Dungeon.hero.belongings.backpack);
		GLog.p(Messages.get(this, "placed", name()));
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	private static final String TRAP_CLASS = "trap_class";
	private static final String TRAP_NAME = "trap_name";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(TRAP_CLASS, trapClass);
		bundle.put(TRAP_NAME, trapName);
	}

	@SuppressWarnings("unchecked")
	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		trapClass = (Class<? extends Trap>) bundle.getClass(TRAP_CLASS);
		trapName = bundle.getString(TRAP_NAME);
	}
}
