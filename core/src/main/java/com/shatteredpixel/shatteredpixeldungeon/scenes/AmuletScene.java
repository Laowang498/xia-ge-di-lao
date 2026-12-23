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

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Badges;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.effects.BadgeBanner;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenPlant;
import com.shatteredpixel.shatteredpixeldungeon.items.Amulet;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.bags.Bag;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.plants.Plant;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Music;
import com.watabou.noosa.tweeners.Delayer;
import com.watabou.utils.Random;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;

public class AmuletScene extends PixelScene {
	
	private static final int WIDTH			= 120;
	private static final int BTN_HEIGHT		= 20;
	private static final float SMALL_GAP	= 2;
	private static final float LARGE_GAP	= 8;
	
	public static boolean noText = false;
	
	private Image amulet;

	{
		inGameScene = true;
	}

	StyledButton btnExit = null;
	StyledButton btnStay = null;
	
	@Override
	public void create() {
		super.create();
		
		RenderedTextBlock text = null;
		if (!noText) {
			text = renderTextBlock( Messages.get(this, "text"), 8 );
			text.maxWidth( PixelScene.landscape() ? 2*WIDTH-4 : WIDTH);
		}
		
		amulet = new Image( Assets.Sprites.AMULET );
		add( amulet );

		btnExit = new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(this, "exit") ) {
			@Override
			protected void onClick() {
				//护符口径 2026-10-27：非克苏鲁通关只拿底档（12+挑战 3 / 9+ 2 / 其余 1）；
				//作弊局（本局开过控制台）与种子局（自定义/每日种子）不发放。
				MetaProgress.loadGlobal();
				if (!Dungeon.consoleCheated && Dungeon.customSeedText.isEmpty()){
					MetaProgress.addYendorCharm( MetaProgress.victoryCharmAmount( false ), "带出Yendor护符" );
					MetaProgress.saveGlobal( true );
				}
				Dungeon.win( Amulet.class );
				Dungeon.deleteGame( GamesInProgress.curSlot, true );
				Badges.saveGlobal();
				btnExit.enable(false);
				btnStay.enable(false);

				AmuletScene.this.add(new Delayer(0.1f){
					@Override
					protected void onComplete() {
						if (BadgeBanner.isShowingBadges()){
							AmuletScene.this.add(new Delayer(3f){
								@Override
								protected void onComplete() {
									Game.switchScene( RankingsScene.class );
								}
							});
						} else {
							Game.switchScene( RankingsScene.class );
						}
					}
				});
				Music.INSTANCE.playTracks(
						new String[]{Assets.Music.THEME_2, Assets.Music.THEME_1},
						new float[]{1, 1},
						false);
			}
		};
		btnExit.icon(new ItemSprite(ItemSpriteSheet.AMULET));
		btnExit.setSize( WIDTH, BTN_HEIGHT );
		add( btnExit );
		
		btnStay = new StyledButton(Chrome.Type.GREY_BUTTON_TR, Messages.get(this, "stay") ) {
			@Override
			protected void onClick() {
				onBackPressed();
				btnExit.enable(false);
				btnStay.enable(false);
			}
		};
		btnStay.icon(Icons.CLOSE.get());
		btnStay.setSize( WIDTH, BTN_HEIGHT );
		add( btnStay );

		RectF insets = getCommonInsets();
		int w = (int) (Camera.main.width - insets.left + insets.right);
		int h = (int) (Camera.main.height - insets.top + insets.bottom);

		float height;
		if (noText) {
			height = amulet.height + LARGE_GAP + btnExit.height() + SMALL_GAP + btnStay.height();
			
			amulet.x = insets.left + (w - amulet.width) / 2;
			amulet.y = insets.top + (h - height) / 2;
			align(amulet);

			btnExit.setPos( insets.left + (w - btnExit.width()) / 2, amulet.y + amulet.height + LARGE_GAP );
			btnStay.setPos( btnExit.left(), btnExit.bottom() + SMALL_GAP );
			
		} else {
			height = amulet.height + LARGE_GAP + text.height() + LARGE_GAP + btnExit.height() + SMALL_GAP + btnStay.height();

			amulet.x = insets.left + (w - amulet.width) / 2;
			amulet.y = insets.top + (h - height) / 2;
			align(amulet);

			text.setPos(insets.left + (w - text.width()) / 2, amulet.y + amulet.height + LARGE_GAP);
			align(text);
			add(text);

			btnExit.setPos( insets.left + (w - btnExit.width()) / 2, text.top() + text.height() + LARGE_GAP );
			btnStay.setPos( btnExit.left(), btnExit.bottom() + SMALL_GAP );
		}

		new Flare( 8, 48 ).color( 0xFFDDBB, true ).show( amulet, 0 ).angularSpeed = +30;

		//拿起护符 = 一局结束，这时才谈得上「把种子带回营地」；noText 表示是从背包里再点一次，不用再带
		//玩家口径 2026-10-11：不再弹选种界面（该界面会卡死），改为随机带种
		if (!noText) {
			grantRandomWinSeeds();
		}

		fadeIn();
	}
	
	@Override
	protected void onBackPressed() {
		if (btnExit.isActive()) {
			InterlevelScene.mode = InterlevelScene.Mode.CONTINUE;
			Game.switchScene(InterlevelScene.class);
		}
	}
	
	private float timer = 0;
	
	@Override
	public void update() {
		super.update();
		
		if ((timer -= Game.elapsed) < 0) {
			timer = Random.Float( 0.5f, 5f );
			
			Speck star = (Speck)recycle( Speck.class );
			star.reset( 0, amulet.x + 10.5f, amulet.y + 5.5f, Speck.DISCOVER );
			add( star );
		}
	}

	//******************************** 通关带种 ********************************

	/** 一次最多能带回营地花园的种子数（颗数，种类不限） */
	private static final int KEEP_MAX = 5;

	/**
	 * 通关随机带种回营地花园（玩家口径 2026-10-11：不再弹选种界面——该界面会卡死，改为随机选取）。
	 * <p>
	 * 从背包（含各种袋子）里把种子摊平成一堆，随机抽最多 {@link #KEEP_MAX} 颗；
	 * 抽中的暂存进花园存档（等 {@code Dungeon.win()} 里 grantWinChest() 和露水一起装进奖励箱），
	 * 之后就是删档 / 结算流程，等不了脏标记那条懒写路径，这里必须强制落盘。
	 */
	private void grantRandomWinSeeds() {
		GardenData.ensureInitialized();

		//摊平：同一种按数量重复入池，保证抽取不偏向「种类多但每样只有 1 颗」的分布
		ArrayList<GardenPlant> pool = new ArrayList<>();
		if (Dungeon.hero != null) {
			for (Bag b : Dungeon.hero.belongings.getBags()) {
				for (Item it : b.items) {
					if (!(it instanceof Plant.Seed)) continue;
					//种子类都是嵌在植物类里的（Sungrass.Seed 这种），所以外层类名就是植物名
					Class<?> outer = it.getClass().getEnclosingClass();
					GardenPlant p = GardenPlant.byClassName( outer == null ? null : outer.getSimpleName() );
					if (p == null) continue;   //花园没登记的种子，跳过
					int n = Math.max( 1, it.quantity() );
					for (int i = 0; i < n; i++) pool.add( p );
				}
			}
		}

		Random.shuffle( pool );

		int take = Math.min( KEEP_MAX, pool.size() );
		LinkedHashMap<GardenPlant, Integer> picked = new LinkedHashMap<>();
		for (int i = 0; i < take; i++) {
			GardenPlant p = pool.get( i );
			Integer c = picked.get( p );
			picked.put( p, (c == null ? 0 : c) + 1 );
		}

		ArrayList<GardenData.Stack> carried = new ArrayList<>();
		for (Map.Entry<GardenPlant, Integer> e : picked.entrySet()) {
			GardenData.Stack st = new GardenData.Stack();
			st.plant = e.getKey();
			st.count = e.getValue();
			carried.add( st );
		}

		GardenData.stageWinSeeds( carried );
		MetaProgress.saveGlobal( true );
	}
}