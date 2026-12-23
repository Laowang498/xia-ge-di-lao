package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.SpectatorRankings;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndJournalItem;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.utils.RectF;

/**
 * 惊天大变（观察者防守）—— 模式专属排行榜（玩家口径 2026-10-10）。
 *
 * 行样式复刻主排行榜（RankingsScene.Record）：盾牌图标（胜=护符 / 负=墓碑）+ 描述 + 层数 + 职业头像；
 * 右侧多一列本模式的累积战损。点击行弹简单详情（不复刻主模式的 WndRanking 全量战绩窗）。
 * 数据源：SpectatorRankings（spectator/rankings.dat，最新在前，最多 20 条）。
 */
public class SpectatorRankingsScene extends PixelScene {

	private static final float ROW_H_MAX = 22;
	private static final float ROW_H_MIN = 16;
	private static final float MAX_ROW_W = 160;

	@Override
	public void create() {
		super.create();

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add( new TitleBackground( w, h ) );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		ExitButton btnExit = new ExitButton(){
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( SpectatorTitleScene.class );
			}
		};
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		SpectatorRankings.load();

		IconTitle title = new IconTitle( Icons.RANKINGS.get(), "惊天大变 · 排行榜" );
		title.setSize( 200, 0 );
		title.setPos(
				insets.left + (w - title.reqWidth()) / 2f,
				insets.top + (20 - title.height()) / 2f
		);
		align( title );
		add( title );

		if (SpectatorRankings.records.isEmpty()) {
			RenderedTextBlock noRec = PixelScene.renderTextBlock( "暂无对局记录", 8 );
			noRec.hardlight( 0xCCCCCC );
			noRec.setPos(
					insets.left + (w - noRec.width()) / 2,
					insets.top + (h - noRec.height()) / 2
			);
			align( noRec );
			add( noRec );
			fadeIn();
			return;
		}

		int n = SpectatorRankings.records.size();
		float rowHeight = Math.max( ROW_H_MIN, Math.min( ROW_H_MAX, (h - 30f) / n ) );
		float top = insets.top + Math.max( 28f, (h - rowHeight * n) / 2f );
		float rowW = Math.min( MAX_ROW_W + 40, w - 8 );

		int pos = 0;
		for (SpectatorRankings.Record rec : SpectatorRankings.records) {
			Row row = new Row( pos, rec );
			row.setRect( insets.left + (w - rowW) / 2f, top + pos * rowHeight, rowW, rowHeight );
			add( row );
			pos++;
		}

		RenderedTextBlock total = PixelScene.renderTextBlock(
				"近 " + n + " 局 · 胜 " + countWins() + " 负 " + (n - countWins()), 7 );
		total.hardlight( 0xCCCCCC );
		total.setPos( insets.left + (w - total.width()) / 2, insets.top + h - total.height() - 4 );
		align( total );
		add( total );

		fadeIn();
	}

	private static int countWins() {
		int c = 0;
		for (SpectatorRankings.Record rec : SpectatorRankings.records) {
			if (rec.win) c++;
		}
		return c;
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade( SpectatorTitleScene.class );
	}

	private static class Row extends Button {

		private final SpectatorRankings.Record rec;

		private Image shield;
		private RenderedTextBlock desc;
		private BitmapText date;

		Row( int pos, SpectatorRankings.Record rec ) {
			super();
			this.rec = rec;

			shield = new ItemSprite( rec.win ? ItemSpriteSheet.AMULET : ItemSpriteSheet.TOMB, null );
			add( shield );

			String cls = rec.heroClass != null ? Messages.titleCase( rec.heroClass.title() ) : "-";
			desc = renderTextBlock(
					(rec.win ? "胜利" : "失败") + " · 第" + rec.depth + "层 · " + cls
							+ " · 战损 " + rec.damage, 7 );
			desc.hardlight( rec.win ? 0xFFFF88 : 0xDDDDDD );
			add( desc );

			date = new BitmapText( rec.date(), PixelScene.pixelFont );
			date.measure();
			date.hardlight( 0x888888 );
			add( date );
		}

		@Override
		protected void layout() {
			super.layout();

			shield.x = x + 1;
			shield.y = y + (height - shield.height) / 2f;
			align( shield );

			desc.maxWidth( (int) (width - 70) );
			desc.setPos( x + 20, y + (height - desc.height()) / 2f + 1 );
			align( desc );

			date.x = x + width - date.width() - 2;
			date.y = y + (height - date.height()) / 2f + 1;
			align( date );
		}

		@Override
		protected void onClick() {
			String cls = rec.heroClass != null ? Messages.titleCase( rec.heroClass.title() ) : "-";
			String body = (rec.win ? "胜利" : "失败") + " · 到达第 " + rec.depth + " 层"
					+ "\n职业：" + cls
					+ "\n累积战损：" + rec.damage
					+ "\n时间：" + rec.date();
			ShatteredPixelDungeon.scene().addToFront(
					new WndJournalItem( new Image( shield ), (rec.win ? "胜利" : "失败") + " · 第" + rec.depth + "层", body ) );
		}
	}
}
