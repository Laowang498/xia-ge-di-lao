/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 永野一夏的胖次（EinoPanty）：祭坛束缚事件房的奖励道具。
 *
 * 用户口径：
 *  - 有大概率是好胖次，也可能是盗版的（即"使用"的 75% / 25% 判定）；
 *  - 可贴在防具上（同战士纹章），可拆卸，也可直接使用；
 *  - 额外两个按钮：
 *      1. 使用：75% 获得「10 回合内每回合恢复 2% 最大生命」，否则中毒 3 回合；消耗 1 回合且道具消失；
 *      2. 贴膜：贴在防具上，防具描述额外新增「每次受到攻击物理伤害时，恢复 2 点生命（受治疗增幅）」；
 *  - 不可与战士的纹章共存（互斥时拒绝并提示）。
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package com.shatteredpixel.shatteredpixeldungeon.items;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EinoPantyHeal;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndBag;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Random;

import java.util.ArrayList;

public class EinoPanty extends Item {

	public static final String AC_USE = "USE";
	public static final String AC_AFFIX = "AFFIX";

	{
		image = ItemSpriteSheet.EINO_PANTY;

		unique = true;
		bones = false;

		defaultAction = AC_USE;
	}

	@Override
	public ArrayList<String> actions(Hero hero) {
		ArrayList<String> actions = super.actions(hero);
		actions.add(AC_USE);
		actions.add(AC_AFFIX);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {

		super.execute(hero, action);

		if (action.equals(AC_USE)) {
			usePanty(hero);
		} else if (action.equals(AC_AFFIX)) {
			curItem = this;
			GameScene.selectItem(armorSelector);
		}
	}

	/** 使用：75% 回血 buff，25% 中毒 3 回合；消耗 1 回合且道具消失。 */
	private void usePanty(Hero hero) {
		if (Random.Float() < 0.75f) {
			Buff.affect(hero, EinoPantyHeal.class);
			GLog.p(Messages.get(this, "use_good"));
		} else {
			Buff.affect(hero, Poison.class).set(3f);
			GLog.w(Messages.get(this, "use_bad"));
		}

		detach(hero.belongings.backpack);

		hero.sprite.operate(hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.DRINK);
		hero.spendAndNext(1f);
	}

	/** 贴到防具上：与战士纹章互斥。 */
	public void affixToArmor(Armor armor) {
		if (armor == null) return;

		if (armor.checkSeal() != null || armor.checkTalisman() != null) {
			GLog.w(Messages.get(this, "seal_conflict"));
			return;
		}

		detach(Dungeon.hero.belongings.backpack);

		GLog.p(Messages.get(this, "affix"));
		Dungeon.hero.sprite.operate(Dungeon.hero.pos);
		Sample.INSTANCE.play(Assets.Sounds.UNLOCK);
		armor.affixPanty(this);
		Dungeon.hero.next();
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	/**
	 * 鼠王财产事件房（2026-10-12）：投给皇家老鼠守卫 → 贿赂（胖次分支：守卫收下，
	 * 追加台词后去本层入口消失；期间被击杀正常掉落胖次）。命中则不再落地。
	 */
	@Override
	protected void onThrow( int cell ) {
		com.shatteredpixel.shatteredpixeldungeon.actors.Char target =
				com.shatteredpixel.shatteredpixeldungeon.actors.Actor.findChar( cell );
		if (target instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard
				&& com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard
						.tryBribe( (com.shatteredpixel.shatteredpixeldungeon.actors.mobs.RoyalRatGuard) target, true )) {
			return;
		}
		super.onThrow( cell );
	}

	@Override
	public boolean isIdentified() {
		return true;
	}

	private final WndBag.ItemSelector armorSelector = new WndBag.ItemSelector() {

		@Override
		public String textPrompt() {
			return Messages.get(EinoPanty.class, "prompt");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return Belongings.Backpack.class;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return item instanceof Armor;
		}

		@Override
		public void onSelect(Item item) {
			if (item instanceof Armor) {
				EinoPanty panty = (EinoPanty) curItem;
				panty.affixToArmor((Armor) item);
			}
		}
	};
}