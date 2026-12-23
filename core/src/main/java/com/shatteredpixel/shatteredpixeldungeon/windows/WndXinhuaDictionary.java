/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 新华字典·二级窗口：
 *   - Selector（一级选物）：武器 / 护甲 / 法杖 / 神器（已鉴定；法杖走法杖口径、神器走神器口径）；
 *       有词条空位 → 直接随机添加 1 条；已满 → 打开本窗口选词条整体重随。
 *   - WndXinhuaDictionary（二级选词条）：列出目标现有词条，选中后「种类变、数值重掷、槽位不变」（D9）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.TrollCraftsman;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.XinhuaDictionary;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class WndXinhuaDictionary extends WndOptions {

	private final XinhuaDictionary dict;
	private final Item item;
	private final ArrayList<Affix> affixes;

	/** 二级窗口：列出目标现有词条供选择。 */
	public WndXinhuaDictionary(XinhuaDictionary dict, Item item, ArrayList<Affix> affixes) {
		super(Messages.titleCase(Messages.get(WndXinhuaDictionary.class, "title")),
				Messages.get(WndXinhuaDictionary.class, "prompt", item.name()),
				buildLabels(item, affixes));
		this.dict = dict;
		this.item = item;
		this.affixes = affixes;
	}

	private static String[] buildLabels(Item item, ArrayList<Affix> affixes) {
		String[] labels = new String[affixes.size()];
		for (int i = 0; i < affixes.size(); i++) {
			Affix af = affixes.get(i);
			labels[i] = af.displayName() + " " + af.valueText(item.affixValue(af.id()));
		}
		return labels;
	}

	@Override
	protected void onSelect(int index) {
		if (index < 0 || index >= affixes.size()) return;
		Affix old = affixes.get(index);
		if (XinhuaDictionary.rerollAffixKind(item, old)) {
			Item.updateQuickslot();
			dict.consumeOne(Dungeon.hero);
			GLog.p(Messages.get(WndXinhuaDictionary.class, "done_reroll", item.name(), old.displayName()));
		} else {
			GLog.w(Messages.get(WndXinhuaDictionary.class, "fail_reroll"));
		}
	}

	/**
	 * 一级选物：武器 / 护甲 / 法杖 / 神器（已鉴定）。
	 * 有词条空位 → 加 1 条；已满 → 打开二级窗口选词条整体重随。
	 */
	public static class Selector extends WndBag.ItemSelector {

		private final XinhuaDictionary dict;

		public Selector(XinhuaDictionary dict) {
			this.dict = dict;
		}

		@Override
		public String textPrompt() {
			return Messages.get(WndXinhuaDictionary.class, "prompt_select");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return null;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return XinhuaDictionary.isApplicable(item) && item.isIdentified();
		}

		@Override
		public void onSelect(Item item) {
			if (item == null || !XinhuaDictionary.isApplicable(item) || !item.isIdentified()) return;

			//有词条空位：直接随机添加 1 条（D10）
			if (XinhuaDictionary.hasRoom(item)) {
				int before = item.hasAffixes() ? item.affixes().size() : 0;
				TrollCraftsman.addRandomAffixes(item, 1);
				int after = item.hasAffixes() ? item.affixes().size() : 0;
				if (after > before) {
					Item.updateQuickslot();
					dict.consumeOne(Dungeon.hero);
					GLog.p(Messages.get(WndXinhuaDictionary.class, "done_add", item.name()));
				} else {
					GLog.w(Messages.get(WndXinhuaDictionary.class, "fail_add"));
				}
				return;
			}

			//词条已满：列出词条供整体重随（D9）
			ArrayList<Affix> affixes = new ArrayList<>();
			if (item.hasAffixes()) {
				for (int[] a : item.affixes()) {
					Affix af = Affix.byId(a[0]);
					if (af != null) affixes.add(af);
				}
			}
			if (affixes.isEmpty()) return;
			GameScene.show(new WndXinhuaDictionary(dict, item, affixes));
		}
	}
}