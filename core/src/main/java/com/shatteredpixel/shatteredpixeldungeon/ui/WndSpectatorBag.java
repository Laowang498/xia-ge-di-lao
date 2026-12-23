package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorMode;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorSpawn;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Belongings;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem;
import com.shatteredpixel.shatteredpixeldungeon.items.SpectatorTrapItem;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndInfoItem;
import com.watabou.noosa.Image;

import java.util.ArrayList;

/**
 * 惊天大变（观察者防守）—— 玩家（观察者）的背包窗口。
 *
 * 为什么不直接用 WndBag：WndBag 写死了英雄装备栏那 5 格、而且它的格子点下去是
 * 拿/用/装备（InventorySlot + WndUseItem）。玩家要看的是自己的东西，碰不得英雄的，
 * 所以这里自己画一个：只显示格子，点一下看物品描述，别的什么也做不了。
 *
 * 底部两个按钮在「玩家背包」和「AI背包」之间切：
 *   玩家背包 = SpectatorMode.playerBag（放怪消耗品，跟英雄的 belongings 完全两回事）
 *   AI背包   = 英雄的装备 + 主背包内容，只读
 */
public class WndSpectatorBag extends Window {

	private static final int COLS      = 5;
	private static final int SLOT      = 28;
	private static final int MARGIN    = 1;
	private static final int TITLE_H   = 14;
	private static final int BTN_H     = 16;
	private static final int GAP       = 1;
	/** 最少画几格，免得空背包只有半排看着别扭 */
	private static final int MIN_SLOTS = 15;

	/** 冷却/没解锁时图标往这个灰上压（tint 的第二个参数是强度） */
	private static final int GREY = 0x808080;

	public WndSpectatorBag( boolean heroBag ) {
		super();

		ArrayList<Item> items = new ArrayList<>();
		if (heroBag) {
			Belongings b = Dungeon.hero.belongings;
			if (b.weapon != null)   items.add(b.weapon);
			if (b.armor != null)    items.add(b.armor);
			if (b.artifact != null) items.add(b.artifact);
			if (b.misc != null)     items.add(b.misc);
			if (b.ring != null)     items.add(b.ring);
			items.addAll(b.backpack.items);
		} else {
			//玩家口径 2026-10-07：第二阶段怪池整组换新 → 已退场（retireDepth 已过）的怪不再显示。
			for (com.shatteredpixel.shatteredpixeldungeon.items.SpectatorMonsterItem it : SpectatorMode.playerBag) {
				if (it.visible()) items.add(it);
			}
			items.addAll(SpectatorMode.playerTraps);   //放陷阱道具排在放怪后面，同一页
		}

		int slots = Math.max(items.size(), MIN_SLOTS);
		int rows  = (int)Math.ceil(slots / (float)COLS);
		int gridW = COLS * SLOT + (COLS - 1) * MARGIN;
		int gridH = rows * SLOT + (rows - 1) * MARGIN;

		RenderedTextBlock title = PixelScene.renderTextBlock(
				Messages.get(this, heroBag ? "title_hero" : "title_player"), 8);
		title.hardlight(TITLE_COLOR);
		title.setPos((gridW - title.width()) / 2f, (TITLE_H - title.height()) / 2f - 1);
		PixelScene.align(title);
		add(title);

		for (int i = 0; i < slots; i++) {
			final Item it = i < items.size() ? items.get(i) : null;
			final float cellX = (i % COLS) * (SLOT + MARGIN);
			final float cellY = TITLE_H + (i / COLS) * (SLOT + MARGIN);

			//玩家口径 2026-10-07：用 InventorySlot 而不是素 ItemSlot —— 前者自带那块
			//深灰格子底（ColorBlock bg），普通背包的「格子框」就是它画出来的；素 ItemSlot 什么都不画。
			InventorySlot slot = new InventorySlot(it) {
				@Override
				protected void onClick() {
					//放怪道具：关窗去选格。能量在这里不扣，等真选中了格子才扣（选格那下也算一回合）
					if (it instanceof SpectatorMonsterItem) {
						hide();
						SpectatorSpawn.begin((SpectatorMonsterItem) it);
						return;
					}
					//放陷阱道具：同样关窗去选格（口径不同，见 SpectatorSpawn.beginTrap）
					if (it instanceof SpectatorTrapItem) {
						hide();
						SpectatorSpawn.beginTrap((SpectatorTrapItem) it);
						return;
					}
					//其余只读：点一下看描述，不拿不用不装备
					if (it != null) GameScene.show(new WndInfoItem(it));
				}

				//长按 = 看详细介绍（玩家口径 2026-10-07）。
				//放怪/放陷阱那两种道具的**轻点**被「选格放置」占了（关窗走人），描述压根点不出来，
				//长按是它们唯一的查看入口；普通道具长按等价于轻点，多点一条路不亏。
				//只用 Button 基类自带的 onLongClick（按住 0.5s，Button.java:164），
				//⚠️别去动 Button.longClick 那个 static —— 那是全局的，所有按钮一起变（GardenScene 有警告）。
				@Override
				protected boolean onLongClick() {
					if (it != null) GameScene.show(new WndInfoItem(it));
					return true;
				}
			};

			//放怪/放陷阱道具的贴图换成怪物模型 / 陷阱自己的地面贴图（右下角数字就是能量消耗）
			Image model = it instanceof SpectatorMonsterItem ? SpectatorIcons.monsterIcon((SpectatorMonsterItem) it)
					: it instanceof SpectatorTrapItem ? SpectatorIcons.trapIcon((SpectatorTrapItem) it)
					: null;
			if (model != null) slot.sprite.visible(false);   //盖住底下的占位图，免得从边缘透出来

			//ItemSlot 默认是 enable(false)（灰、不可点），这里要它可点只为弹描述
			slot.enable(true);
			slot.setRect(cellX, cellY, SLOT, SLOT);
			add(slot);

			if (model != null) {
				//必须画在 slot 之后（它自己的底图和占位贴图都在 slot 里），否则会被盖住
				model.x = cellX + (SLOT - model.width) / 2f;
				model.y = cellY + (SLOT - model.height) / 2f;
				add(model);
			}

			//没解锁 / 冷却中：把图标灰掉。不用 slot.enable(false)：那样连点都点不了，
			//描述就看不了了；点下去由 SpectatorSpawn.begin 说明原因。
			boolean grey = (it instanceof SpectatorMonsterItem
						&& (!((SpectatorMonsterItem)it).unlocked() || ((SpectatorMonsterItem)it).cooldownLeft() > 0))
					|| (it instanceof SpectatorTrapItem
						&& (!((SpectatorTrapItem)it).unlocked() || ((SpectatorTrapItem)it).cooldownLeft() > 0));
			if (grey) {
				//玩家口径 2026-10-07：是「变灰」不是「变淡」—— alpha 压下去在深色底上几乎看不见。
				slot.sprite.tint( GREY, 0.8f );
				if (model != null) model.tint( GREY, 0.8f );
			}

			//冷却中：剩余回合数写在格子正中间，右下角那个小数字就别再重复了（玩家口径 2026-10-07）。
			int cd = it instanceof SpectatorMonsterItem ? ((SpectatorMonsterItem)it).cooldownLeft()
					: it instanceof SpectatorTrapItem ? ((SpectatorTrapItem)it).cooldownLeft() : 0;
			if (cd > 0) {
				slot.status.visible = false;
				RenderedTextBlock cdText = PixelScene.renderTextBlock( Integer.toString( cd ), 9 );
				cdText.hardlight( 0xFFFFFF );
				add( cdText );
				cdText.setPos( cellX + (SLOT - cdText.width()) / 2f, cellY + (SLOT - cdText.height()) / 2f );
				PixelScene.align( cdText );
			}
		}

		int btnW = (gridW - GAP) / 2;
		int btnY = TITLE_H + gridH + GAP;

		//当前所在那页用红按钮，另一页灰按钮
		StyledButton btnPlayer = new StyledButton(
				heroBag ? Chrome.Type.GREY_BUTTON : Chrome.Type.RED_BUTTON,
				Messages.get(this, "tab_player")) {
			@Override
			protected void onClick() {
				hide();
				GameScene.show(new WndSpectatorBag(false));
			}
		};
		btnPlayer.setRect(0, btnY, btnW, BTN_H);
		add(btnPlayer);

		StyledButton btnHero = new StyledButton(
				heroBag ? Chrome.Type.RED_BUTTON : Chrome.Type.GREY_BUTTON,
				Messages.get(this, "tab_hero")) {
			@Override
			protected void onClick() {
				hide();
				GameScene.show(new WndSpectatorBag(true));
			}
		};
		btnHero.setRect(btnW + GAP, btnY, gridW - btnW - GAP, BTN_H);
		add(btnHero);

		resize(gridW, btnY + BTN_H);
	}
}
