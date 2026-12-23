/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 战士军需官·交互窗：描述文本 + 两个选项（出售武器 / 用高级装备兑换物品）。
 */

package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.npcs.WarriorQuartermaster;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.affix.CharmInteractions;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.utils.GLog;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.RedButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.audio.Sample;

public class WndWarriorQuartermaster extends Window {

	private static final int WIDTH_P = 120;
	private static final int WIDTH_L = 180;
	private static final int GAP = 2;

	public WndWarriorQuartermaster( final WarriorQuartermaster npc ) {
		super();

		int width = PixelScene.landscape() ? WIDTH_L : WIDTH_P;

		IconTitle titlebar = new IconTitle();
		titlebar.icon( npc.sprite() );
		titlebar.label( Messages.titleCase( npc.name() ) );
		titlebar.setRect( 0, 0, width, 0 );
		add( titlebar );

		//描述（已成交 2 件武器后改为"没有钱了"版本）
		RenderedTextBlock intro = PixelScene.renderTextBlock( npc.introText(), 6 );
		intro.maxWidth( width );
		intro.setPos( 0, titlebar.bottom() + GAP );
		add( intro );

		float pos = intro.bottom() + 2 * GAP;

		//选项1：出售武器（最多 2 件后变灰）
		RedButton sell = new RedButton( Messages.get( this, "option_sell" ), 6 ) {
			@Override
			protected void onClick() {
				GameScene.show( new WndQuartermasterSell( npc, WndWarriorQuartermaster.this ) );
			}
		};
		sell.leftJustify = true;
		sell.multiline = true;
		sell.setRect( 0, 0, width, sell.reqHeight() );
		sell.enable( npc.canSellMore() );
		sell.setRect( 0, pos, width, sell.reqHeight() );
		add( sell );
		pos = sell.bottom() + GAP;

		//选项2：用高级装备兑换物品（升级套件 / 升级卷轴）——只能兑换一次，兑换后变灰不可再点
		RedButton exchange = new RedButton( Messages.get( this, "option_exchange" ), 6 ) {
			@Override
			protected void onClick() {
				GameScene.show( new WndQuartermasterExchange( npc, WndWarriorQuartermaster.this ) );
			}
		};
		exchange.leftJustify = true;
		exchange.multiline = true;
		exchange.setRect( 0, 0, width, exchange.reqHeight() );
		exchange.enable( npc.canExchange() );
		exchange.setRect( 0, pos, width, exchange.reqHeight() );
		add( exchange );
		pos = exchange.bottom() + GAP;

		//2026-10-25 魅力「谈判」：每个军需官一次；成功给 1~4 阶随机近战武器
		if (CharmInteractions.hasCharm() && npc.canCharmBargain()){
			RedButton bargain = new RedButton( Messages.get( this, "option_bargain" ), 6 ) {
				@Override
				protected void onClick(){
					Hero hero = Dungeon.hero;
					if (hero == null || !hero.isAlive() || !npc.isAlive()) return;
					if (!CharmInteractions.hasCharm()) return;

					boolean success = CharmInteractions.rollSuccess();
					npc.markCharmBargainUsed();

					String msg;
					if (success){
						Item reward = npc.charmBargainReward();
						if (!reward.doPickUp( hero )){
							Dungeon.level.drop( reward, hero.pos ).sprite.drop();
						}
						Sample.INSTANCE.play( Assets.Sounds.EVOKE );
						msg = Messages.get( WndWarriorQuartermaster.class, "bargain_success", reward.name() );
						GLog.p( msg );
					} else {
						msg = Messages.get( WndWarriorQuartermaster.class, "bargain_fail" );
						GLog.w( msg );
					}

					hide();
					GameScene.show( new WndTitledMessage( npc.sprite(),
							Messages.titleCase( npc.name() ), msg ) );
				}
			};
			bargain.leftJustify = true;
			bargain.multiline = true;
			bargain.setRect( 0, 0, width, bargain.reqHeight() );
			bargain.setRect( 0, pos, width, bargain.reqHeight() );
			add( bargain );
			pos = bargain.bottom() + GAP;
		}

		resize( width, (int) pos );
	}
}
