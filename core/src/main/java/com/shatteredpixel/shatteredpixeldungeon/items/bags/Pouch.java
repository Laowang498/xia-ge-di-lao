/*
 * 虾哥地牢 · 收纳袋基类（2026-11-20）
 *
 * 独立物品形态的收纳容器：
 *  - 容量固定 6；
 *  - 不出现在背包窗口标签页（Belongings.getBags 过滤）；
 *  - 自动收纳（2026-11-25 修复「无法把戒指放进去」）：符合类型的物品拾取即自动进袋；
 *  - 存档复用 Bag 的 items 字段。
 */
package com.shatteredpixel.shatteredpixeldungeon.items.bags;

import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPouch;

public abstract class Pouch extends Bag {

	public static final String AC_OPEN = "OPEN";

	@Override
	public int capacity() {
		return 6;
	}

	/** 收纳袋作为独立物品，不参与背包标签页（改在背包格子中按普通物品显示）。 */
	@Override
	public boolean showInBagTabs() {
		return false;
	}

	/** 收纳袋没有标签页，只能从背包格子点开：必须提供「打开」动作入口（放最前，作为主要操作）。 */
	@Override
	public java.util.ArrayList<String> actions(Hero hero) {
		java.util.ArrayList<String> actions = super.actions(hero);
		actions.add(0, AC_OPEN);
		return actions;
	}

	@Override
	public void execute(Hero hero, String action) {
		if (AC_OPEN.equals(action)) {
			GameScene.show(new WndPouch(this, hero));
			return;
		}
		super.execute(hero, action);
	}

	@Override
	public boolean collect(Bag container) {
		boolean result = super.collect(container);
		if (result && container != null && container.owner instanceof Hero) {
			markAcquired();
		}
		return result;
	}

	/** 首次被英雄获得时置位每局唯一标记；子类覆写。 */
	protected void markAcquired() {
	}

	/**
	 * 自动收纳（2026-11-25 修复「无法把戒指放进去」）：
	 * 符合类型的物品在拾取/收集时自动进入对应收纳袋（与原版绒布袋装种子同口径），
	 * 拾取收纳袋时也会把背包里已有的同类物品自动吸进来；双栏窗口保留为手动存取。
	 */
	@Override
	public boolean canHold(Item item) {
		if (bypassAutoCollect) return false;
		return super.canHold(item) && canStore(item);
	}

	/** 取出时的临时豁免：避免 collect 的自动收纳把刚取出的物品立刻吸回本袋。 */
	private static boolean bypassAutoCollect = false;

	/** 手动存入校验：类型由子类限制，容量由基类统一限制。 */
	public boolean canStore(Item item) {
		return accepts(item) && items.size() < capacity();
	}

	/** 类型校验（不判断容量）：双栏窗口用它筛选左侧可存入的物品。 */
	public boolean accepts(Item item) {
		return item != null && item != this && acceptType(item);
	}

	protected abstract boolean acceptType(Item item);

	/** 手动存入：从原容器移出后直接放入本袋（绕过 canHold 的自动收纳禁令）。 */
	public boolean store(Item item, Bag source) {
		if (!canStore(item) || source == null || source == this) {
			return false;
		}
		item.detachAll(source);
		items.add(item);
		Item.updateQuickslot();
		return true;
	}

	/** 手动取出：优先放回主背包（取出时临时豁免自动收纳），背包满时掉在英雄脚边。 */
	public void retrieve(Item item, Hero hero) {
		if (!items.contains(item)) {
			return;
		}
		items.remove(item);
		bypassAutoCollect = true;
		try {
			if (!item.collect(hero.belongings.backpack)) {
				com.shatteredpixel.shatteredpixeldungeon.Dungeon.level.drop(item, hero.pos).sprite.drop();
			}
		} finally {
			bypassAutoCollect = false;
		}
		Item.updateQuickslot();
	}

	// 自动抓取（2026-11-25）：获得收纳袋时把背包里已有的同类物品吸进来（原版绒布袋口径）
	@Override
	public void grabItems(Bag container) {
		if (container == null || container == this) return;
		for (Item item : container.items.toArray(new Item[0])) {
			if (item != this && canHold(item)) {
				int slot = com.shatteredpixel.shatteredpixeldungeon.Dungeon.quickslot.getSlot(item);
				item.detachAll(container);
				if (!item.collect(this)) {
					item.collect(container);
				}
				if (slot != -1) {
					com.shatteredpixel.shatteredpixeldungeon.Dungeon.quickslot.setSlot(slot, item);
				}
			}
		}
	}

	@Override
	public boolean isUpgradable() {
		return false;
	}

	@Override
	public int value() {
		return 50;
	}
}
