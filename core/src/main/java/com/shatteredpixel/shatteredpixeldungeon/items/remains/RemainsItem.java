/*
 * Pixel Dungeon
 * Copyright (C) 2012-2015 Oleg Dolya
 *
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>
 */

package com.shatteredpixel.shatteredpixeldungeon.items.remains;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.journal.Catalog;
import com.watabou.utils.Bundle;

import java.util.ArrayList;

public abstract class RemainsItem extends Item {

	{
		bones = false;

		defaultAction = AC_USE;
	}

	public static final String AC_USE =  "USE";

	//残骸原主人的职业：纹章残蜡（战士/大力士/骑士）与旧版断折剑柄（武术家/剑仙）共用物品，
	//仅凭物品类型无法区分台词，故在生成时写入并随档序列化。
	private static final String OWNER_CLASS = "owner_class";
	private HeroClass ownerClass;

	/** 残骸主人职业；旧档物品没有该字段时按物品类型回退。 */
	public HeroClass ownerClass(){
		if (ownerClass != null) return ownerClass;
		if (this instanceof SpiritSwordShard) return HeroClass.JIANXIAN;
		if (this instanceof PortableTripMine) return HeroClass.ENGINEER;
		if (this instanceof SealShard) return HeroClass.WARRIOR;
		if (this instanceof BrokenStaff) return HeroClass.MAGE;
		if (this instanceof CloakScrap) return HeroClass.ROGUE;
		if (this instanceof BowFragment) return HeroClass.HUNTRESS;
		if (this instanceof BrokenHilt) return HeroClass.DUELIST;
		if (this instanceof TornPage) return HeroClass.CLERIC;
		if (this instanceof NecromancerRemains) return HeroClass.NECROMANCER;
		if (this instanceof TornSectNote) return HeroClass.ZEALOT;
		if (this instanceof BrokenElementalStone) return HeroClass.ELEMENTAL_ELF;
		return null;
	}

	@Override
	public void storeInBundle(Bundle bundle) {
		super.storeInBundle(bundle);
		if (ownerClass != null) bundle.put(OWNER_CLASS, ownerClass);
	}

	@Override
	public void restoreFromBundle(Bundle bundle) {
		super.restoreFromBundle(bundle);
		if (bundle.contains(OWNER_CLASS)) {
			ownerClass = bundle.getEnum(OWNER_CLASS, HeroClass.class);
		}
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		super.execute(hero, action);

		if (action.equals(AC_USE)){
			// 需要选择目标的遗物在回调再次校验背包，成功后才消耗和推进回合。
			if (chooseTarget) {
				if (canUse(hero)) doEffect(hero);
				return;
			}
			hero.sprite.operate(hero.pos);

			Catalog.countUse(getClass());
			doEffect(hero);

			hero.spendAndNext(Actor.TICK);
			detach(hero.belongings.backpack);
		}
	}

	protected abstract void doEffect(Hero hero);

	protected boolean chooseTarget;

	private boolean canUse(Hero hero) {
		return hero != null && hero == Dungeon.hero && hero.isAlive()
				&& hero.belongings != null && quantity() > 0 && hero.belongings.contains(this);
	}

	/** 只在选择器已校验目标和楼层后调用。先从真实背包扣除，后提交效果和回合。 */
	protected final boolean applyChoice(Hero hero, int cell, Runnable apply) {
		if (!canUse(hero) || detach(hero.belongings.backpack) == null) return false;
		apply.run();
		Catalog.countUse(getClass());
		if (hero.sprite != null) hero.sprite.operate(cell);
		hero.spendAndNext(Actor.TICK);
		return true;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int value() {
		return 50;
	}

	public static RemainsItem get(HeroClass cls){
		RemainsItem item;
		switch (cls){
			case MAGE:
				item = new BrokenStaff();
				break;
			case ROGUE:
				item = new CloakScrap();
				break;
			case HUNTRESS:
				item = new BowFragment();
				break;
			case DUELIST:
				item = new BrokenHilt();
				break;
			case CLERIC:
				item = new TornPage();
				break;
			case STRONGMAN:
				item = new SealShard();
				break;
			case NECROMANCER:
				item = new NecromancerRemains();
				break;
			case ZEALOT:
				item = new TornSectNote();
				break;
			case ELEMENTAL_ELF:
				item = new BrokenElementalStone();
				break;
			case JIANXIAN:
				item = new SpiritSwordShard();
				break;
			case ENGINEER:
				item = new PortableTripMine();
				item.quantity(2);
				break;
			case WARRIOR:
			case KNIGHT:
			default:
				item = new SealShard();
				break;
		}
		item.ownerClass = cls;
		return item;
	}

}
