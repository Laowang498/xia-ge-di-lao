/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 战士军需官·高级装备兑换窗：
 *  - 可兑换：tier >= 4 任意等级，或 tier <= 3 且升级等级 >= 3 的武器/防具（投掷物不可）；
 *  - 奖励 20% 升级套件 / 80% 升级卷轴，是哪个才显示哪个（窗口内按当次掷定结果显示）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.UpgradeKit;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.items.scrolls.ScrollOfUpgrade;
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
import com.watabou.utils.Random;

import java.util.ArrayList;

public class WndQuartermasterExchange extends Window {

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 180;
	private static final int GAP = 2;

	private final WarriorQuartermaster npc;
	/** 打开本窗的那个「主窗」实例（成交后需一并移除，见 reopenMain 注释） */
	private final WndWarriorQuartermaster mainWindow;
	/** 本窗当次掷定的奖励：true=升级套件，false=升级卷轴（是哪个才显示哪个） */
	private final boolean givesKit;

	public WndQuartermasterExchange( final WarriorQuartermaster npc, final WndWarriorQuartermaster mainWindow ) {
		super();
		this.npc = npc;
		this.mainWindow = mainWindow;
		this.givesKit = Random.Float() < 0.2f;

		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		IconTitle titlebar = new IconTitle();
		titlebar.icon( npc.sprite() );
		titlebar.label( Messages.get( this, "title" ) );
		titlebar.setRect( 0, 0, width, 0 );
			add( titlebar );

		//奖励名称 / 图标：只显示当次掷定的那一种
		final Item rewardPreview = givesKit ? new UpgradeKit() : new ScrollOfUpgrade();
		String rewardName = rewardPreview.name();

		RenderedTextBlock prompt = PixelScene.renderTextBlock(
				Messages.get( this, "prompt" ), 6 );
		prompt.maxWidth( width );
		prompt.setPos( 0, titlebar.bottom() + GAP );
		add( prompt );

		float pos = prompt.bottom() + GAP;

		//奖励图标 + 名称（"是那个才显示哪个"）
		RenderedTextBlock rewardLine = PixelScene.renderTextBlock(
				Messages.get( this, "reward_line", rewardName ), 6 );
		rewardLine.maxWidth( width );
		rewardLine.setPos( 0, pos );
		rewardLine.hardlight( 0xFFFF44 );
		add( rewardLine );
		pos = rewardLine.bottom() + 2 * GAP;

		ArrayList<Item> items = npc.exchangeableItems();
		if (items.isEmpty()) {
			RenderedTextBlock empty = PixelScene.renderTextBlock( Messages.get( this, "no_items" ), 6 );
			empty.maxWidth( width );
			empty.setPos( 0, pos );
			add( empty );
			pos = empty.bottom() + GAP;
		} else {
			for (Item it : items) {
				final Item item = it;
				RedButton b = new RedButton( Messages.get( this, "entry", item.name() ), 6 ) {
					@Override
					protected void onClick() {
						GameScene.show( new WndOptions(
								npc.sprite(),
								Messages.titleCase( npc.name() ),
								Messages.get( WndQuartermasterExchange.class, "verify",
										item.name(), givesKit ? new UpgradeKit().name() : new ScrollOfUpgrade().name() ),
								Messages.get( WndQuartermasterExchange.class, "yes" ),
								Messages.get( WndQuartermasterExchange.class, "no" ) ) {
							@Override
							protected void onSelect( int index ) {
								if (index == 0) exchange( item );
							}
						} );
					}
				};
				b.icon( new ItemSprite( item.image() ) );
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

	/** 兑换一件装备：移出背包 → 发放当次掷定的奖励 → 标记"已兑换过" → 回主窗（该项变灰不可再用） */
	private void exchange( Item item ) {
		Hero hero = Dungeon.hero;
		if (hero == null) return;

		//只能兑换一次：已兑换过则直接回主窗
		if (!npc.canExchange()) {
			reopenMain();
			return;
		}

		Bag bag = WarriorQuartermaster.bagOf( hero, item );
		if (bag == null) {
			reopenMain();
			return;
		}

		item.detach( bag );

		Item reward = givesKit ? new UpgradeKit() : new ScrollOfUpgrade();
		if (!reward.doPickUp( hero )) {
			Dungeon.level.drop( reward, hero.pos ).sprite.drop();
		}

		//兑换只能进行一次：标记后主窗内该项变灰
		npc.markExchangeUsed();
		Item.updateQuickslot();

		Sample.INSTANCE.play( Assets.Sounds.EVOKE );
		GLog.p( Messages.get( this, "traded", item.name(), reward.name() ) );

		reopenMain();
	}

	/** 成交后：关闭本窗并延迟一帧重开主窗（兑换项变灰、描述/选项随状态刷新） */
	private void reopenMain() {
		hide();
		//BUG修复（同出售窗）：GameScene.show 是「叠窗」而非「换窗」，陈旧主窗不移除会残留可用状态，
		//   关掉新窗即露出旧窗 → 兑换项又可点。故成交前一并移除旧主窗。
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
