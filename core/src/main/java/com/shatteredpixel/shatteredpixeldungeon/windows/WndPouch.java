/*
 * 虾哥地牢 · 收纳袋双栏窗口（2026-11-20）
 *
 * 左栏：英雄背包及子背包中符合袋类型的物品；点击存入。
 * 右栏：袋内 6 格；点击取出（主背包满时掉在脚边）。
 * 只做存取，不执行物品默认动作，不消耗回合。
 */
package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Pouch;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.InventorySlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.HashMap;

public class WndPouch extends Window {

	private static final int COLS = 3;
	private static final int MAX_ROWS = 4;
	private static final int GAP = 1;
	private static final int PANE_GAP = 8;

	private final Pouch pouch;
	private final Hero hero;

	public WndPouch(Pouch pouch, Hero hero) {
		super();

		this.pouch = pouch;
		this.hero = hero;

		if (hero == null || !hero.belongings.contains(pouch)) {
			// 袋子已不在身上（被偷/丢失）：直接关闭
			resize(1, 1);
			return;
		}

		int slot = PixelScene.landscape() ? 24 : 22;
		int paneW = COLS * slot + (COLS - 1) * GAP;
		int width = paneW * 2 + PANE_GAP + 4;
		// 窄屏保护：窗口宽度不超过可用宽度
		while (slot > 16 && width + chrome.marginHor() > PixelScene.uiCamera.width) {
			slot--;
			paneW = COLS * slot + (COLS - 1) * GAP;
			width = paneW * 2 + PANE_GAP + 4;
		}

		float top = 0;

		IconTitle title = new IconTitle(new com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite(pouch),
				Messages.titleCase(pouch.name()));
		title.setRect(0, top, width, 0);
		add(title);
		top = title.bottom() + 2;

		RenderedTextBlock count = PixelScene.renderTextBlock(
				pouch.items.size() + "/" + pouch.capacity(), 6);
		count.hardlight(0xAAAAAA);
		count.setPos(width - count.width(), 1);
		PixelScene.align(count);
		add(count);

		RenderedTextBlock hint = PixelScene.renderTextBlock(Messages.get(Pouch.class, "hint"), 6);
		hint.maxWidth(width);
		hint.hardlight(0x999999);
		hint.setPos(0, top);
		add(hint);
		top = hint.bottom() + 3;

		RenderedTextBlock leftTitle = PixelScene.renderTextBlock(Messages.get(Pouch.class, "left_title"), 6);
		leftTitle.hardlight(TITLE_COLOR);
		leftTitle.setPos(0, top);
		add(leftTitle);

		RenderedTextBlock rightTitle = PixelScene.renderTextBlock(Messages.get(Pouch.class, "right_title"), 6);
		rightTitle.hardlight(TITLE_COLOR);
		rightTitle.setPos(paneW + PANE_GAP, top);
		add(rightTitle);

		top = leftTitle.bottom() + 2;

		// ==================== 左栏：背包中的可收纳物品（可滚动） ====================

		HashMap<Item, Bag> sources = new HashMap<>();
		ArrayList<Item> leftItems = new ArrayList<>();
		for (Bag bag : hero.belongings.getBags()) {
			for (Item item : bag.items.toArray(new Item[0])) {
				if (pouch.accepts(item) && !leftItems.contains(item)) {
					leftItems.add(item);
					sources.put(item, bag);
				}
			}
		}

		int leftRows = Math.max(1, (leftItems.size() + COLS - 1) / COLS);
		int visibleRows = Math.min(leftRows, MAX_ROWS);
		int viewH = visibleRows * (slot + GAP) - GAP;

		Component content = new Component();
		for (int i = 0; i < leftItems.size(); i++) {
			final Item item = leftItems.get(i);
			InventorySlot itemSlot = new InventorySlot(item) {
				@Override
				protected void onClick() {
					if (pouch.items.size() >= pouch.capacity()) {
						GLog.w(Messages.get(Pouch.class, "full"));
						return;
					}
					Bag source = sources.get(item);
					if (pouch.store(item, source)) {
						refresh();
					}
				}

				@Override
				protected void onRightClick() {
					onClick();
				}

				@Override
				protected boolean onLongClick() {
					return true; // 不使用物品自身动作
				}

				@Override
				protected String hoverText() {
					return null;
				}
			};
			itemSlot.showExtraInfo(false);
			//左栏槽位在 ScrollPane 内：PointerController 注册更晚（栈模式分发优先），
			//会吞掉槽位点击导致「只能取出不能存入」；提优先级 + 不吞拖动事件（WndTamedParty 同款）。
			itemSlot.givePointerPriority();
			itemSlot.allowScrollDrag();
			itemSlot.setRect(
					(i % COLS) * (slot + GAP),
					(i / COLS) * (slot + GAP),
					slot, slot);
			content.add(itemSlot);
		}
		int contentH = Math.max(viewH, leftRows * (slot + GAP) - GAP);
		content.setRect(0, 0, paneW, contentH);

		ScrollPane pane = new ScrollPane(content);
		add(pane);

		// ==================== 右栏：袋内 6 格 ====================

		int rightRows = (pouch.capacity() + COLS - 1) / COLS;
		for (int i = 0; i < pouch.capacity(); i++) {
			final Item item = i < pouch.items.size() ? pouch.items.get(i) : null;
			InventorySlot itemSlot = new InventorySlot(item) {
				@Override
				protected void onClick() {
					if (item == null) {
						return;
					}
					pouch.retrieve(item, hero);
					refresh();
				}

				@Override
				protected void onRightClick() {
					onClick();
				}

				@Override
				protected boolean onLongClick() {
					return true;
				}

				@Override
				protected String hoverText() {
					return null;
				}
			};
			itemSlot.showExtraInfo(false);
			itemSlot.setRect(
					paneW + PANE_GAP + (i % COLS) * (slot + GAP),
					top + (i / COLS) * (slot + GAP),
					slot, slot);
			add(itemSlot);
		}

		int gridH = Math.max(viewH, rightRows * (slot + GAP) - GAP);

		// ==================== 底部关闭按钮 ====================

		StyledButton close = new StyledButton(Chrome.Type.GREY_BUTTON_TR,
				Messages.get(Pouch.class, "close")) {
			@Override
			protected void onClick() {
				hide();
			}
		};
		close.setRect((width - 60) / 2f, top + gridH + 4, 60, 16);
		add(close);

		resize(width, (int) (close.bottom() + 2));
		// 先确定窗口尺寸，再设置 ScrollPane（与 WndTamedParty 同序，避免内容相机偏移）
		pane.setRect(0, top, paneW, viewH);
	}

	private void refresh() {
		hide();
		GameScene.show(new WndPouch(pouch, hero));
	}
}
