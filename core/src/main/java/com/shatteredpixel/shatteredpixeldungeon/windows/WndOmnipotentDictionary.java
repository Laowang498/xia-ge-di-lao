/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 全能词典·二级窗口（范式同 WndXinhuaDictionary）：
 *   - Selector（一级选物）：武器 / 护甲 / 法杖 / 神器，且已鉴定、**且已有≥1条词条**；
 *       选中即打开本窗口列出其词条。
 *   - WndOmnipotentDictionary（二级选词条）：列出目标**现有**词条，选中一条（=要顶替掉的那条）
 *       → 打开三级窗口 {@link WndOmnipotentPicker} 列出可替换词条（池 − 当前全部种类，数值已预掷）
 *       由玩家自己挑一条生效（见 OmnipotentDictionary.candidates / applyCandidate）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.OmnipotentDictionary;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.Affix;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;

import java.util.ArrayList;

public class WndOmnipotentDictionary extends WndOptions {

	private final OmnipotentDictionary dict;
	private final Item item;
	private final ArrayList<Affix> affixes;

	/** 二级窗口：列出目标现有词条供选择。 */
	public WndOmnipotentDictionary(OmnipotentDictionary dict, Item item, ArrayList<Affix> affixes) {
		super(Messages.titleCase(Messages.get(WndOmnipotentDictionary.class, "title")),
				Messages.get(WndOmnipotentDictionary.class, "prompt", item.name()),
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
		//三级窗口：列出可替换词条（池 − 目标当前全部词条种类，数值已预掷）供玩家自己挑
		ArrayList<OmnipotentDictionary.Candidate> candidates = OmnipotentDictionary.candidates(item, old);
		if (candidates.isEmpty()) {
			GLog.w(Messages.get(WndOmnipotentDictionary.class, "fail_replace"));
			return;
		}
		GameScene.show(new WndOmnipotentPicker(dict, item, old, candidates));
	}

	/**
	 * 一级选物：武器 / 护甲 / 法杖 / 神器（已鉴定），且**已有≥1条词条**。
	 * 无词条目标不可选（本词典只做替换，不添加）。
	 */
	public static class Selector extends WndBag.ItemSelector {

		private final OmnipotentDictionary dict;

		public Selector(OmnipotentDictionary dict) {
			this.dict = dict;
		}

		@Override
		public String textPrompt() {
			return Messages.get(WndOmnipotentDictionary.class, "prompt_select");
		}

		@Override
		public Class<? extends Bag> preferredBag() {
			return null;
		}

		@Override
		public boolean itemSelectable(Item item) {
			return OmnipotentDictionary.isApplicable(item)
					&& item.isIdentified()
					&& OmnipotentDictionary.hasAffix(item);
		}

		@Override
		public void onSelect(Item item) {
			if (item == null || !OmnipotentDictionary.isApplicable(item)
					|| !item.isIdentified() || !OmnipotentDictionary.hasAffix(item)) return;

			//列出目标现有词条供顶替
			ArrayList<Affix> affixes = new ArrayList<>();
			for (int[] a : item.affixes()) {
				Affix af = Affix.byId(a[0]);
				if (af != null) affixes.add(af);
			}
			if (affixes.isEmpty()) return;
			GameScene.show(new WndOmnipotentDictionary(dict, item, affixes));
		}
	}
}
