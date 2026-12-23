/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 至暗领域商品交易窗口：以灵魂碎片为货币从至暗商人处购买物品。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.DarkShopkeeper;
import com.shatteredpixel.shatteredpixeldungeon.items.Heap;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;

public class WndDarkRealmTradeItem extends WndInfoItem {

	private static final float GAP		= 2;
	private static final int BTN_HEIGHT	= 18;

	public WndDarkRealmTradeItem( final Heap heap ) {

		super(heap);

		Item item = heap.peek();

		float pos = height;

		final int price = DarkShopkeeper.shardPrice( item );

		RedButton btnBuy = new RedButton( Messages.get(this, "buy", price) ) {
			@Override
			protected void onClick() {
				hide();
				Hero hero = Dungeon.hero;
				if (hero == null) return;
				if (!DarkShopkeeper.payShards( hero, price )){
					return;
				}
				Item bought = heap.pickUp();
				if (bought == null) return;
				if (!bought.doPickUp( Dungeon.hero )) {
					Dungeon.level.drop( bought, heap.pos ).sprite.drop();
				}
			}
		};
		btnBuy.setRect( 0, pos + GAP, width, BTN_HEIGHT );
		btnBuy.icon(new ItemSprite(ItemSpriteSheet.SHARD));
		btnBuy.enable( DarkShopkeeper.shardCount( Dungeon.hero ) >= price );
		add( btnBuy );

		pos = btnBuy.bottom();

		resize( width, (int)pos );
	}
}