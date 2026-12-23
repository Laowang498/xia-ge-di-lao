/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 巨手擒抱（GiantHandGrab）：被死亡洞窟·巨手机器人吸附控制的单位。
 *  - 被控期间无法进行任何攻击（近战/投掷/普通攻击，入口拦截见 Char.attack / MissileWeapon.cast）；
 *  - 巨手每回合刷新本 BUFF 并叠加 Vertigo（移动混乱）；
 *  - 困难词条挑战下玩家护甲被临时卸到背包，控制结束时自动装回。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.buffs;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Image;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public class GiantHandGrab extends FlavourBuff {

	private int grabberId = -1;
	/** 被卸下护甲的类名（null = 未卸甲） */
	private String armorClass = null;

	{
		type = buffType.NEGATIVE;
		announced = true;
	}

	public void set(int grabberId, String armorClass) {
		this.grabberId = grabberId;
		if (armorClass != null) {
			this.armorClass = armorClass;
		}
	}

	/** 被擒抱期间禁止一切攻击 */
	public boolean preventsAttack() {
		return true;
	}

	public int grabberId() {
		return grabberId;
	}

	@Override
	public boolean act() {
		Actor grabber = Actor.findById(grabberId);
		if (!target.isAlive()
				|| !(grabber instanceof Char)
				|| !((Char) grabber).isAlive()) {
			detach();
			return true;
		}
		spend(TICK);
		if (cooldown() <= 0f) {
			detach();
		}
		return true;
	}

	@Override
	public void detach() {
		rearmArmor();
		super.detach();
	}

	/** 控制结束：把临时卸下的护甲从背包装回（仅当英雄当前未穿护甲） */
	private void rearmArmor() {
		if (armorClass == null || !(target instanceof Hero)) return;

		Hero hero = (Hero) target;
		if (hero.belongings.armor != null) return;

		Class<?> cls;
		try {
			cls = Class.forName(armorClass);
		} catch (ClassNotFoundException e) {
			return;
		}

		for (Item item : new ArrayList<>(hero.belongings.backpack.items)) {
			if (cls.isInstance(item)) {
				hero.belongings.backpack.items.remove(item);
				hero.belongings.armor = (Armor) item;
				GLog.p("你重新穿上了护甲。");
				return;
			}
		}
	}

	@Override
	public int icon() {
		return BuffIndicator.WEAKNESS;
	}

	@Override
	public void tintIcon(Image icon) {
		icon.hardlight(0.55f, 0.55f, 0.6f);
	}

	@Override
	public String iconTextDisplay() {
		return Integer.toString((int) cooldown());
	}

	// ==================== 存档 ====================

	private static final String GRABBER_ID = "grabber_id";
	private static final String ARMOR_CLASS = "armor_class";

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		bundle.put(GRABBER_ID, grabberId);
		if (armorClass != null) bundle.put(ARMOR_CLASS, armorClass);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		grabberId = bundle.getInt(GRABBER_ID);
		armorClass = bundle.contains(ARMOR_CLASS) ? bundle.getString(ARMOR_CLASS) : null;
	}
}
