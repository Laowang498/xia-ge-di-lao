/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 战士军需官·出售武器窗：列出背包内可出售的武器（售价 = 正常售价 150%，无出售价的武器不可售）。
 * 每成交一件 → 军需官记数 → 回到主窗（描述/选项随状态刷新）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Callback;

import java.util.ArrayList;

public class WndQuartermasterSell extends Window {

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 180;
	private static final int GAP = 2;

	private final WarriorQuartermaster npc;
	/** 打开本窗的那个「主窗」实例（成交后需一并移除，见 reopenMain 注释） */
	private final WndWarriorQuartermaster mainWindow;

	public WndQuartermasterSell( final WarriorQuartermaster npc, final WndWarriorQuartermaster mainWindow ) {
		super();
		this.npc = npc;
		this.mainWindow = mainWindow;

		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		IconTitle titlebar = new IconTitle();
		titlebar.icon( npc.sprite() );
		titlebar.label( Messages.get( this, "title" ) );
		titlebar.setRect( 0, 0, width, 0 );
		add( titlebar );

		RenderedTextBlock prompt = PixelScene.renderTextBlock( Messages.get( this, "prompt" ), 6 );
		prompt.maxWidth( width );
		prompt.setPos( 0, titlebar.bottom() + GAP );
		add( prompt );

		float pos = prompt.bottom() + 2 * GAP;

		ArrayList<Item> weapons = npc.sellableWeapons();
		if (weapons.isEmpty()) {
			RenderedTextBlock empty = PixelScene.renderTextBlock( Messages.get( this, "no_items" ), 6 );
			empty.maxWidth( width );
			empty.setPos( 0, pos );
			add( empty );
			pos = empty.bottom() + GAP;
		} else {
			for (Item item : weapons) {
				final Item weapon = item;
				final int price = WarriorQuartermaster.buyPrice( weapon );
				RedButton b = new RedButton( Messages.get( this, "entry", weapon.name(), price ), 6 ) {
					@Override
					protected void onClick() {
						GameScene.show( new WndOptions(
								npc.sprite(),
								Messages.titleCase( npc.name() ),
								Messages.get( WndQuartermasterSell.class, "verify", weapon.name(), price ),
								Messages.get( WndQuartermasterSell.class, "yes" ),
								Messages.get( WndQuartermasterSell.class, "no" ) ) {
							@Override
							protected void onSelect( int index ) {
								if (index == 0) sell( weapon, price );
							}
						} );
					}
				};
				b.icon( new ItemSprite( weapon.image() ) );
				b.leftJustify = true;
				b.multiline = true;
				b.setRect( 0, 0, width, b.reqHeight() );
				b.setRect( 0, pos, width, b.reqHeight() );
				add( b );
				pos = b.bottom() + GAP;
			}
		}

		resize( width, (int) pos );
	}

	/** 出售一件武器：移出背包 → 付金币 → 军需官记数 → 回主窗 */
	private void sell( Item weapon, int price ) {
		Hero hero = Dungeon.hero;
		if (hero == null) return;

		//已到收购上限（2 件）：不再受理（与兑换窗 canExchange 同口径兜底）
		if (!npc.canSellMore()) {
			reopenMain();
			return;
		}

		Bag bag = WarriorQuartermaster.bagOf( hero, weapon );
		if (bag == null) {
			//物品已不在背包（异常）：直接回主窗
			reopenMain();
			return;
		}

		weapon.detach( bag );

		Gold gold = new Gold( price, false );
		if (!gold.doPickUp( hero )) {
			Dungeon.level.drop( gold, hero.pos ).sprite.drop();
		}

		npc.recordSoldWeapon();
		Item.updateQuickslot();

		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		GLog.p( Messages.get( this, "sold", weapon.name(), price ) );

		reopenMain();
	}

	/** 成交后：关闭本窗并延迟一帧重开主窗（反映最新描述/选项状态） */
	private void reopenMain() {
		hide();
		//BUG修复（军需官可反复出售）：GameScene.show 是「叠窗」而非「换窗」——
		//   只压一个新主窗，成交前那个陈旧主窗仍留在场景里（其"出售武器"按钮停在旧的可用状态），
		//   关掉新窗就会露出旧窗 → 可接着卖（突破 2 件上限）。
		//   故此处先把陈旧主窗移除，保证军需官任何时刻只有一个主窗、状态即当前真实状态。
		if (mainWindow != null && mainWindow.parent != null) {
			mainWindow.hide();
		}
		final WarriorQuartermaster n = npc;
		Game.runOnRenderThread( new Callback() {
			@Override
			public void call() {
				GameScene.show( new WndWarriorQuartermaster( n ) );
			}
		} );
	}
}
