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
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.Rankings;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.effects.Flare;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.IconButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndDailies;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndRanking;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndVictoryCongrats;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.DeviceCompat;
import com.watabou.utils.GameMath;
import com.watabou.utils.RectF;

public class RankingsScene extends PixelScene {
	
	private static final float ROW_HEIGHT_MAX	= 20;
	private static final float ROW_HEIGHT_MIN	= 12;

	private static final float MAX_ROW_WIDTH    = 160;

	private static final float GAP	= 4;

	//排行榜美术优化（2026-11-21）：标题分隔线与总场次底衬统一色卡
	private static final int COLOR_TITLE_LINE = 0x66FFD24A;
	private static final int COLOR_TOTAL_BG   = 0x44000000;

	@Override
	public void create() {
		
		super.create();

		Music.INSTANCE.playTracks(
				new String[]{Assets.Music.THEME_1, Assets.Music.THEME_2},
				new float[]{1, 1},
				false);

		uiCamera.visible = false;
		
		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		TitleBackground BG = new TitleBackground(w, h);
		add( BG );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		Rankings.INSTANCE.load();

		IconTitle title = new IconTitle( Icons.RANKINGS.get(), Messages.get(this, "title"));
		title.setSize(200, 0);
		title.setPos(
				insets.left + (w - title.reqWidth()) / 2f,
				insets.top + (20 - title.height()) / 2f
		);
		align(title);
		add(title);

		//排行榜美术优化（2026-11-21）：标题下方加一条细金线，和列表区分开
		ColorBlock titleLine = new ColorBlock( Math.min( MAX_ROW_WIDTH, w ) - 8, 1, COLOR_TITLE_LINE );
		titleLine.x = insets.left + (w - titleLine.width()) / 2f;
		titleLine.y = insets.top + 21;
		align(titleLine);
		add(titleLine);
		
		if (Rankings.INSTANCE.records.size() > 0) {

			//attempts to give each record as much space as possible, ideally as much space as portrait mode
			float rowHeight = GameMath.gate(ROW_HEIGHT_MIN, (h - 26)/Rankings.INSTANCE.records.size(), ROW_HEIGHT_MAX);

			float left = (w - Math.min( MAX_ROW_WIDTH, w )) / 2 + GAP;
			float top = (h - rowHeight  * Rankings.INSTANCE.records.size()) / 2;
			
			int pos = 0;
			
			for (Rankings.Record rec : Rankings.INSTANCE.records) {
				Record row = new Record( pos, pos == Rankings.INSTANCE.lastRecord, rec );
				//排行榜美术优化（2026-11-21）：小屏时不再左右交错，保持统一左对齐更整齐
				row.setRect( insets.left + left, insets.top + top + pos * rowHeight, w - left * 2, rowHeight );
				add(row);
				
				pos++;
			}
			
			if (Rankings.INSTANCE.totalNumber >= Rankings.TABLE_SIZE) {
				
				RenderedTextBlock label = PixelScene.renderTextBlock( 8 );
				label.hardlight( 0xCCCCCC );
				label.setHightlighting(true, Window.SHPX_COLOR);
				label.text( Messages.get(this, "total") + " _" + Rankings.INSTANCE.wonNumber + "_/" + Rankings.INSTANCE.totalNumber );

				//排行榜美术优化（2026-11-21）：总场次加一条深色底衬，避免压在地牢背景上看不清
				ColorBlock labelBg = new ColorBlock( Math.min( MAX_ROW_WIDTH, w ), label.height() + 4, COLOR_TOTAL_BG );
				labelBg.x = insets.left + (w - labelBg.width()) / 2f;
				labelBg.y = insets.top + h - label.height() - 2*GAP - 2;
				align(labelBg);
				add( labelBg );

				add( label );
				
				label.setPos(
						insets.left + (w - label.width()) / 2,
						insets.top + h - label.height() - 2*GAP
				);
				align(label);

			}
			
		} else {

			RenderedTextBlock noRec = PixelScene.renderTextBlock(Messages.get(this, "no_games"), 8);
			noRec.hardlight( 0xCCCCCC );
			noRec.setPos(
					insets.left + (w - noRec.width()) / 2,
					insets.top + (h - noRec.height()) / 2
			);
			align(noRec);
			add(noRec);
			
		}

		ExitButton btnExit = new ExitButton();
		btnExit.setPos( Camera.main.width - btnExit.width() - insets.right, insets.top );
		add( btnExit );

		float left = insets.left + (PixelScene.landscape() && !DeviceCompat.isDesktop() ? 10 : 0);

		if (Rankings.INSTANCE.latestDaily != null) {
			IconButton btnDailies = new IconButton(Icons.CALENDAR.get()) {
				@Override
				protected void onClick() {
					ShatteredPixelDungeon.scene().addToFront(new WndDailies());
				}

				@Override
				protected void onPointerUp() {
					icon.hardlight(0.5f, 1f, 2f);
				}
			};
			btnDailies.icon().hardlight(0.5f, 1f, 2f);
			btnDailies.setRect( left, insets.top, 16, 20 );
			left += 16;
			add(btnDailies);
		}

		if (Dungeon.daily){
			addToFront(new WndDailies());
		} else if (Badges.isUnlocked(Badges.Badge.VICTORY) && !SPDSettings.victoryNagged()) {
			SPDSettings.victoryNagged(true);
			add(new WndVictoryCongrats());
		}

		fadeIn();
	}

	@Override
	public void destroy() {
		super.destroy();
		//so that opening daily records does not trigger WndDailies opening on future visits
		Dungeon.daily = Dungeon.dailyReplay = false;
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade(TitleScene.class);
	}
	
	public static class Record extends Button {
		
		private static final float GAP	= 4;
		
		private static final int[] TEXT_WIN	= {0xFFFF88, 0xB2B25F};
		private static final int[] TEXT_LOSE= {0xDDDDDD, 0x888888};
		private static final int FLARE_WIN	= 0x888866;
		private static final int FLARE_LOSE	= 0x666666;

		//排行榜美术优化（2026-11-21）：前三名名次用金银铜，行底色用极淡的斑马纹
		private static final int[] RANK_TOP = {0xFFD24A, 0xDCE8F5, 0xE2945A};
		private static final int BG_LATEST  = 0x33FFD24A;
		private static final int BG_WIN     = 0x282E2A12;
		private static final int BG_ROW_A   = 0x1E000000;
		private static final int BG_ROW_B   = 0x2E000000;
		private static final int BG_DIVIDER = 0x22FFFFFF;
		
		private Rankings.Record rec;
		
		protected Image shield;
		private Flare flare;
		private ColorBlock bg;
		private ColorBlock divider;
		private BitmapText position;
		private RenderedTextBlock desc;
		private Image steps;
		private BitmapText depth;
		//无尽模式：楼层图标左侧的「无尽」图标底 + 红色层数
		private Image endlessIcon;
		private BitmapText endless;
		private Image classIcon;
		private BitmapText level;
		
		public Record( int pos, boolean latest, Rankings.Record rec ) {
			super();
			
			this.rec = rec;
			
			if (latest) {
				flare = new Flare( 6, 24 );
				flare.angularSpeed = 90;
				flare.color( rec.win ? FLARE_WIN : FLARE_LOSE );
				addToBack( flare );
			}

			if (pos != Rankings.TABLE_SIZE-1) {
				position.text(Integer.toString(pos + 1));
			} else
				position.text(" ");
			position.measure();
			
			//菜鸟模式配套（2026-11-11）：排行榜条目追加显示本局收集的总营地金币（旧档无数据不显示）
			String campGoldText = rec.campGold >= 0
					? "·" + Messages.get(RankingsScene.class, "record_camp_gold", rec.campGold)
					: "";
			desc.text( Messages.titleCase(rec.desc()) + campGoldText );

			int odd = pos % 2;

			//排行榜美术优化（2026-11-21）：最新一局金框底、胜利淡金底、其余斑马纹底
			int bgColor;
			if (latest) {
				bgColor = BG_LATEST;
			} else if (rec.win) {
				bgColor = BG_WIN;
			} else {
				bgColor = (odd == 0) ? BG_ROW_A : BG_ROW_B;
			}
			//分隔线先垫、底色再垫，两层都沉到内容下面
			divider = new ColorBlock( 1, 1, BG_DIVIDER );
			addToBack( divider );
			bg = new ColorBlock( 1, 1, bgColor );
			addToBack( bg );
			
			if (rec.win) {
				shield.copy( new ItemSprite(ItemSpriteSheet.AMULET, null) );
				position.hardlight( TEXT_WIN[odd] );
				desc.hardlight( TEXT_WIN[odd] );
				depth.hardlight( TEXT_WIN[odd] );
				level.hardlight( TEXT_WIN[odd] );
			} else {
				position.hardlight( TEXT_LOSE[odd] );
				desc.hardlight( TEXT_LOSE[odd] );
				depth.hardlight( TEXT_LOSE[odd] );
				level.hardlight( TEXT_LOSE[odd] );

				if (rec.depth != 0){
					depth.text( Integer.toString(rec.depth) );
					depth.measure();
					steps.copy(Icons.STAIRS.get());

					add(steps);
					add(depth);
				}

				if (rec.ascending){
					shield.copy( new ItemSprite(ItemSpriteSheet.AMULET, null) );
					shield.hardlight(0.4f, 0.4f, 0.7f);
				}

			}

			//排行榜美术优化（2026-11-21）：前三名名次用金/银/铜，拉开头部层次
			if (pos < RANK_TOP.length) {
				position.hardlight( RANK_TOP[pos] );
			}

			//无尽模式：该局有循环数时，在楼层图标左侧加图标底 + 红字（0 不显示）
			if (rec.endlessLoops > 0){
				endlessIcon.copy( Icons.DEPTH.get() );
				endless.text( Integer.toString( rec.endlessLoops ) );
				endless.hardlight( 0xFF3333 );
				endless.measure();
				add( endlessIcon );
				add( endless );
			}

			if (rec.daily){
				shield.copy( Icons.get(Icons.CALENDAR) );
				shield.hardlight(0.5f, 1f, 2f);
			} else if (!rec.customSeed.isEmpty()){
				shield.copy( Icons.get(Icons.SEED) );
				shield.hardlight(1f, 1.5f, 0.67f);
			}

			if (rec.herolevel != 0){
				level.text( Integer.toString(rec.herolevel) );
				level.measure();
				add(level);
			}
			
			classIcon.copy( Icons.get( rec.heroClass ) );
			if (rec.heroClass == HeroClass.ROGUE){
				//cloak of shadows needs to be brightened a bit
				classIcon.brightness(2f);
			}
		}
		
		@Override
		protected void createChildren() {
			
			super.createChildren();
			
			shield = new Image(new ItemSprite( ItemSpriteSheet.TOMB, null ));
			add( shield );
			
			position = new BitmapText( PixelScene.pixelFont);
			add( position );
			
			desc = renderTextBlock( 7 );
			add( desc );

			depth = new BitmapText( PixelScene.pixelFont);

			steps = new Image();

			endlessIcon = new Image();
			endless = new BitmapText( PixelScene.pixelFont );
			
			classIcon = new Image();
			add( classIcon );

			level = new BitmapText( PixelScene.pixelFont);
		}
		
		@Override
		protected void layout() {
			
			super.layout();

			//排行榜美术优化（2026-11-21）：底色铺满整行，底部细线只在小屏以上显示
			if (bg != null) {
				bg.x = x;
				bg.y = y;
				bg.size( width, height );
			}
			if (divider != null) {
				divider.visible = height >= 13;
				if (divider.visible) {
					divider.x = x + 2;
					divider.y = y + height - 1;
					divider.size( Math.max( 1, width - 4 ), 1 );
					align(divider);
				}
			}
			
			shield.x = x + (16 - shield.width) / 2f;
			shield.y = y + (height - shield.height) / 2f;
			align(shield);
			
			position.x = shield.x + (shield.width - position.width()) / 2f;
			position.y = shield.y + (shield.height - position.height()) / 2f + 1;
			align(position);
			
			if (flare != null) {
				flare.point( shield.center() );
			}

			classIcon.x = x + width - 16 + (16 - classIcon.width())/2f;
			classIcon.y = shield.y + (16 - classIcon.height())/2f;
			align(classIcon);

			level.x = classIcon.x + (classIcon.width - level.width()) / 2f;
			level.y = classIcon.y + (classIcon.height - level.height()) / 2f + 1;
			align(level);

			steps.x = x + width - 32 + (16 - steps.width())/2f;
			steps.y = shield.y + (16 - steps.height())/2f;
			align(steps);

			depth.x = steps.x + (steps.width - depth.width()) / 2f;
			depth.y = steps.y + (steps.height - depth.height()) / 2f + 1;
			align(depth);

			//无尽模式：图标底 + 红字（放在楼层图标左侧）
			if (rec.endlessLoops > 0){
				endlessIcon.x = x + width - 48 + (16 - endlessIcon.width())/2f;
				endlessIcon.y = shield.y + (16 - endlessIcon.height())/2f;
				align(endlessIcon);

				endless.x = endlessIcon.x + (endlessIcon.width - endless.width()) / 2f;
				endless.y = endlessIcon.y + (endlessIcon.height - endless.height()) / 2f + 1;
				align(endless);
			}

			float descRight = (rec.endlessLoops > 0) ? endlessIcon.x : steps.x;
			desc.maxWidth((int)Math.max(20, descRight - (x + 16 + GAP)));
			desc.setPos(x + 16 + GAP, shield.y + (shield.height - desc.height()) / 2f + 1);
			align(desc);
		}
		
		@Override
		protected void onClick() {
			parent.add( new WndRanking( rec ) );
		}
	}
}
