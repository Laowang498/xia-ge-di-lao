/*
 * Shattered Pixel Dungeon
 *
 * 符咒（Talisman）：新道具大类。
 *  - 可直接「释放」（消耗物品）；
 *  - 可「贴附」到武器/防具上（需子类支持，canAffix()），并可由装备方「拆卸」取回；
 *  - 与印章(BrokenSeal)/胖次(EinoPanty)/其他符咒 互斥（同时只能存在一个贴附物）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items.talisman;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.Weapon;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;

import java.util.ArrayList;

public abstract class Talisman extends Item {

	public static final String AC_RELEASE = "RELEASE";
	public static final String AC_AFFIX   = "AFFIX";

	{
		//美术：暂用既有帧占位，6 张符咒图标后续按美术审核流程替换
		image = ItemSpriteSheet.SEAL;

		defaultAction = AC_RELEASE;
		cursedKnown = levelKnown = true;
		bones = false;
	}

	/** 该符咒是否可贴附到武器/防具（默认不可，仅定义了贴附效果的符咒返回 true）。 */
	public boolean canAffix(){
		return false;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_RELEASE);
		if (canAffix()) actions.add(AC_AFFIX);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (action.equals(AC_RELEASE)) {
			curUser = hero;
			curItem = this;
			beginRelease(hero);
		} else if (action.equals(AC_AFFIX)) {
			curUser = hero;
			curItem = this;
			GameScene.selectItem(affixSelector);
		}
	}

	/** 直接释放（子类实现）。成功须调用 consumeRelease()，失败调用 failRelease()。 */
	protected abstract void beginRelease(Hero hero);

	/** 释放成功：消耗本符咒并消耗 1 回合。 */
	protected void consumeRelease(Hero hero){
		if (hero == null || hero.belongings == null) return;
		detach(hero.belongings.backpack);
		updateQuickslot();
		hero.spendAndNext(Actor.TICK);
	}

	/** 释放失败：提示且不消耗。传入 base 文案 key（items.talisman.<key>）。 */
	protected void failRelease(String msgKey){
		GLog.w(Messages.get(Talisman.class, msgKey));
	}

	//==================== 贴附 / 拆卸 ====================

	protected static WndBag.ItemSelector affixSelector = new WndBag.ItemSelector() {

		@Override
		public String textPrompt() {
			return Messages.get(Talisman.class, "affix_prompt");
		}

		@Override
		public Class<? extends Bag> preferredBag(){
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return item instanceof Weapon || item instanceof Armor;
		}

		@Override
		public void onSelect(Item item) {
			if (!(curItem instanceof Talisman)) return;
			Talisman t = (Talisman) curItem;
			if (item instanceof Armor) {
				t.affixToArmor((Armor) item);
			} else if (item instanceof Weapon) {
				t.affixToWeapon((Weapon) item);
			}
		}
	};

	/** 贴附到防具：与印章/胖次/其他符咒互斥。 */
	public void affixToArmor(Armor armor){
		if (armor == null) return;
		if (armor.checkSeal() != null || armor.checkPanty() != null || armor.checkTalisman() != null){
			GLog.w(Messages.get(Talisman.class, "conflict"));
			return;
		}
		detach(Dungeon.hero.belongings.backpack);
		GLog.p(Messages.get(Talisman.class, "affix"));
		Dungeon.hero.sprite.operate(Dungeon.hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		armor.affixTalisman(this);
		Dungeon.hero.next();
	}

	/** 贴附到武器：与武器上已有的符咒互斥（武器无印章/胖次）。 */
	public void affixToWeapon(Weapon weapon){
		if (weapon == null) return;
		if (weapon.checkTalisman() != null){
			GLog.w(Messages.get(Talisman.class, "conflict"));
			return;
		}
		detach(Dungeon.hero.belongings.backpack);
		GLog.p(Messages.get(Talisman.class, "affix"));
		Dungeon.hero.sprite.operate(Dungeon.hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		weapon.affixTalisman(this);
		Dungeon.hero.next();
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public boolean isIdentified() {
		return true;
	}
}
