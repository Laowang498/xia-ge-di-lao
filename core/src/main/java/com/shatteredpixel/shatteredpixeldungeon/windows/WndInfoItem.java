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

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem;
import com.shatteredpixel.shatteredpixeldungeon.items.gems.GemSlots;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.ItemSlot;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.ScrollPane;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;

public class WndInfoItem extends Window {
	
	private static final float GAP	= 2;

	private static final int WIDTH_MIN = 120;
	private static final int WIDTH_MAX = 220;

	//only one WndInfoItem can appear at a time
	private static WndInfoItem INSTANCE;

	public WndInfoItem( Heap heap ) {

		super();

		if (INSTANCE != null){
			INSTANCE.hide();
		}
		INSTANCE = this;

		if (heap.type == Heap.Type.HEAP) {
			fillFields( heap.peek() );

		} else {
			fillFields( heap );

		}
	}
	
	public WndInfoItem( Item item ) {
		super();

		if (INSTANCE != null){
			INSTANCE.hide();
		}
		INSTANCE = this;
		
		fillFields( item );
	}

	@Override
	public void hide() {
		super.hide();
		if (INSTANCE == this){
			INSTANCE = null;
		}
	}

	private void fillFields(Heap heap ) {
		
		IconTitle titlebar = new IconTitle( heap );
		titlebar.color( TITLE_COLOR );
		
		RenderedTextBlock txtInfo = PixelScene.renderTextBlock( heap.info(), 6 );

		layoutFields(titlebar, txtInfo);
	}
	
	private void fillFields( Item item ) {
		
		int color = TITLE_COLOR;
		if (item.levelKnown && item.level() > 0) {
			color = ItemSlot.UPGRADED;
		} else if (item.levelKnown && item.level() < 0) {
			color = ItemSlot.DEGRADED;
		}

		//新增四件武器：物品可覆写标题颜色（铁飞刀变体按状态着色）
		int override = item.infoTitleColor();
		if (override != -1) {
			color = override;
		}

		IconTitle titlebar = new IconTitle( item );
		titlebar.color( color );
		
		RenderedTextBlock txtInfo = PixelScene.renderTextBlock( item.info(), 6 );
		GemSlots gemSlots = GemSlots.supportsGems(item) ? GemSlots.of(item) : null;

		if (gemSlots != null && gemSlots.capacity > 0) gemHost = item;
		layoutFields(titlebar, txtInfo);

		//神圣之剑：主动技能冷却随回合变化 → 本窗每帧按 item.info() 变化重建文本块，实现描述内实时刷新
		if (item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.HolySword
				|| item instanceof com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear
				&& ((com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.SerpentSpear) item).isGolden()){
			liveTitle = titlebar;
			liveBlock = txtInfo;
			liveItem = item;
			liveCache = txtInfo.text();
		}
	}

	//神圣之剑描述实时刷新用
	private IconTitle liveTitle;
	private RenderedTextBlock liveBlock;
	private Item liveItem;
	private String liveCache;
	private Item gemHost;
	private ScrollPane pane;
	private Component gemPanel;
	private RenderedTextBlock body;
	private String[] lastDetails;
	private float refreshDelay;

	@Override
	public void update() {
		super.update();
		if (liveItem == null && pane == null) return;
		refreshDelay -= Game.elapsed;
		if (refreshDelay > 0) return;
		refreshDelay = 0.2f;
		boolean changed = false;
		if (liveItem != null) {
			String now = liveItem.info();
			if (!now.equals(liveCache)) {
				liveCache = now;
				liveBlock.text(now, liveBlock.maxWidth());
				changed = true;
				if (pane == null) {
					liveBlock.setPos(liveTitle.left(), liveTitle.bottom() + GAP);
					resize(width, (int)(liveBlock.bottom() + 2));
				}
			}
		}
		if (pane != null) {
			GemSlots slots = GemSlots.of(gemHost);
			String[] details = detailsFor(slots);
			if (changed || !java.util.Arrays.equals(lastDetails, details)) {
				rebuildPanel(slots, details);
				alignPane();
			}
		}
	}

	private void alignPane() {
		if (pane == null) return;
		pane.setPos(pane.left(), pane.top());
		pane.scrollTo(0, pane.content().camera.scroll.y);
	}

	@Override
	public void resize(int w, int h) {
		super.resize(w, h);
		alignPane();
	}

	@Override
	public void offset(int x, int y) {
		super.offset(x, y);
		alignPane();
	}

	// WndUseItem measures the actual button rows after constructing the description.
	protected int fitGemButtons(int fullHeight) {
		if (pane == null) return 0;
		int excess = fullHeight - (int)PixelScene.uiCamera.height + 24;
		int shrink = Math.min(excess, (int)pane.height() - 24);
		if (shrink <= 0) return 0;
		pane.setSize(pane.width(), pane.height() - shrink);
		return shrink;
	}

	private void layoutFields(IconTitle title, RenderedTextBlock info) {
		int width = gemHost == null ? WIDTH_MIN : Math.max(WIDTH_MIN, Math.min(160, (int)PixelScene.uiCamera.width - 24));

		info.maxWidth(width);

		//window can go out of the screen on landscape, so widen it as appropriate
		while (PixelScene.landscape()
				&& info.height() > 100
				&& width < WIDTH_MAX){
			width += 20;
			info.maxWidth(width);
		}

		//leaves some space to add the journal button in WndUseItem. This is messy I know.
		if (this instanceof WndUseItem){
			title.setRect( 0, 0, width-16, 0 );
		} else {
			title.setRect( 0, 0, width, 0 );
		}
		add( title );

		if (gemHost == null) {
			info.setPos(title.left(), title.bottom() + GAP);
			add(info);
			resize(width, (int)(info.bottom() + 2));
			return;
		}

		body = info;
		body.maxWidth(width - 3);
		body.setPos(0, 0);
		Component content = new Component();
		content.add(body);
		pane = new ScrollPane(content);
		add(pane);
		GemSlots slots = GemSlots.of(gemHost);
		rebuildPanel(slots, detailsFor(slots));
		int top = (int)Math.ceil(title.bottom() + GAP);
		int reserve = getClass() == WndInfoItem.class || this instanceof WndUseItem ? 0 : 42;
		int available = Math.max(24, (int)PixelScene.uiCamera.height - top - reserve - 26);
		int visible = Math.min(available, (int)Math.ceil(content.height()));
		pane.setRect(0, top, width, visible);
		resize(width, top + visible + 2);
	}

	private String[] detailsFor(GemSlots slots) {
		String[] result = new String[slots.capacity + 1];
		result[0] = slots.formatInfoSection();
		for (int i = 0; i < slots.capacity; i++) {
			Gem gem = i < slots.gems.size() ? slots.gems.get(i) : null;
			result[i+1] = GemSlots.effectInfo(gem, gemHost, Dungeon.hero);
		}
		return result;
	}

	private void rebuildPanel(GemSlots slots, String[] details) {
		lastDetails = details;
		Component content = pane.content();
		if (gemPanel != null) {
			content.remove(gemPanel);
			gemPanel.destroy();
		}
		gemPanel = new Component();
		content.add(gemPanel);
		int w = body.maxWidth();
		float y = body.bottom() + GAP + 2;
		ColorBlock line = new ColorBlock(w, 1, 0xFF8C6B32);
		line.y = y;
		gemPanel.add(line);
		float top = y + 2;
		ColorBlock bg = new ColorBlock(w, 1, 0xAA2A1E17);
		bg.y = top;
		gemPanel.add(bg);
		String[] labels = details[0].split("\n");
		y = addLine(labels[0], 3, top + 3, 0xFFFFD966) + 3;
		for (int i = 0; i < slots.capacity; i++) {
			Gem gem = i < slots.gems.size() ? slots.gems.get(i) : null;
			boolean cursed = gem != null && gem.cursed && gem.cursedKnown;
			boolean unknown = gem != null && !gem.isKnown();
			int edge = cursed ? 0xFFFF2266 : unknown ? 0xFF8899AA : gem == null ? 0xFF5A5A5A : 0xFF1A1A1A;
			int fill = cursed ? 0xFF4B1C6E : unknown ? 0xFFCCCCCC : gem == null ? 0xFF1F1A18 : 0xFF000000 | gem.gemColor();
			ColorBlock frame = new ColorBlock(5, 5, edge);
			frame.x = 3;
			frame.y = y + 1;
			gemPanel.add(frame);
			ColorBlock dot = new ColorBlock(3, 3, fill);
			dot.x = 4;
			dot.y = y + 2;
			gemPanel.add(dot);
			y = addLine(labels[i+1], 11, y, cursed ? 0xFFFF6688 : gem == null ? 0xFF999999 : 0xFFEEEEEE);
			if (!details[i+1].isEmpty()) y = addLine(details[i+1], 11, y + 2, 0xFFC7BBA7);
			y += 4;
		}
		bg.size(w, y - top);
		content.setSize(w + 3, (float)Math.ceil(y));
	}

	private float addLine(String text, int left, float y, int color) {
		RenderedTextBlock block = PixelScene.renderTextBlock(text, 6);
		block.maxWidth(body.maxWidth() - left - 3);
		block.hardlight(color);
		block.setPos(left, y);
		gemPanel.add(block);
		return block.bottom();
	}
}
