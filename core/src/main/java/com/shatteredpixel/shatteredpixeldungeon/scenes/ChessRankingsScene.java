package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.ChessRankings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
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
 * 地牢之弈 —— 历史战绩排行榜（2026-12-10）。
 *
 * 行样式复刻主排行榜与观察者排行榜：名次 + 盾牌图标（胜=护符 / 负=墓碑）+ 描述 + 日期；
 * 点击行弹出详情（用时、剩余生命、棋手等级、终局阵容与装备）。
 * 数据源：ChessRankings（chess_rankings.dat，已排序，Top 20）。
 */
public class ChessRankingsScene extends PixelScene {

	private static final float ROW_H_MAX = 22;
	private static final float ROW_H_MIN = 16;
	private static final float MAX_ROW_W = 190;

	@Override
	public void create() {
		super.create();

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add( new TitleBackground( w, h ) );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		ExitButton btnExit = new ExitButton() {
			@Override
			protected void onClick() {
				ShatteredPixelDungeon.switchNoFade( DungeonChessTitleScene.class );
			}
		};
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		ChessRankings.load();

		IconTitle title = new IconTitle( Icons.RANKINGS.get(), "地牢之弈 · 排行榜" );
		title.setSize( 200, 0 );
		title.setPos(
				insets.left + (w - title.reqWidth()) / 2f,
				insets.top + (20 - title.height()) / 2f );
		align( title );
		add( title );

		if (ChessRankings.records.isEmpty()) {
			RenderedTextBlock noRec = PixelScene.renderTextBlock( "暂无对局记录", 8 );
			noRec.hardlight( 0xCCCCCC );
			noRec.setPos( insets.left + (w - noRec.width()) / 2, insets.top + (h - noRec.height()) / 2 );
			align( noRec );
			add( noRec );
			fadeIn();
			return;
		}

		int n = ChessRankings.records.size();
		float rowHeight = Math.max( ROW_H_MIN, Math.min( ROW_H_MAX, (h - 30f) / n ) );
		float top = insets.top + Math.max( 28f, (h - rowHeight * n) / 2f );
		float rowW = Math.min( MAX_ROW_W, w - 8 );

		int pos = 0;
		for (ChessRankings.Record rec : ChessRankings.records) {
			Row row = new Row( pos, rec );
			row.setRect( insets.left + (w - rowW) / 2f, top + pos * rowHeight, rowW, rowHeight );
			add( row );
			pos++;
		}

		int wins = 0;
		for (ChessRankings.Record rec : ChessRankings.records) if (rec.win) wins++;
		RenderedTextBlock total = PixelScene.renderTextBlock(
				"榜上 " + n + " 条 · 通关 " + wins + " · 止步 " + (n - wins), 7 );
		total.hardlight( 0xCCCCCC );
		total.setPos( insets.left + (w - total.width()) / 2, insets.top + h - total.height() - 4 );
		align( total );
		add( total );

		fadeIn();
	}

	@Override
	protected void onBackPressed() {
		ShatteredPixelDungeon.switchNoFade( DungeonChessTitleScene.class );
	}

	private static String classTitle( ChessRankings.Record rec ) {
		return rec.heroClass != null ? Messages.titleCase( rec.heroClass.title() ) : "-";
	}

	private static class Row extends Button {

		private final int rank;
		private final ChessRankings.Record rec;

		private Image shield;
		private BitmapText rankText;
		private RenderedTextBlock desc;
		private BitmapText date;

		Row( int pos, ChessRankings.Record rec ) {
			super();
			this.rank = pos + 1;
			this.rec = rec;

			rankText = new BitmapText( Integer.toString( rank ), PixelScene.pixelFont );
			rankText.measure();
			rankText.hardlight( rank == 1 ? 0xFFD700 : rank <= 3 ? 0xFFFFFF : 0xAAAAAA );
			add( rankText );

			shield = new ItemSprite( rec.win ? ItemSpriteSheet.AMULET : ItemSpriteSheet.TOMB, null );
			add( shield );

			desc = renderTextBlock(
					(rec.win ? "通关" : "止步") + " · 第" + rec.wave + "波 · Lv" + rec.level
							+ " · " + classTitle( rec ) + " · " + ChessRankings.formatDuration( rec.seconds ), 7 );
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

			rankText.x = x + 3;
			rankText.y = y + (height - rankText.height()) / 2f + 1;
			align( rankText );

			shield.x = x + 16;
			shield.y = y + (height - shield.height) / 2f;
			align( shield );

			desc.maxWidth( (int) (width - 40 - date.width()) );
			desc.setPos( x + 34, y + (height - desc.height()) / 2f + 1 );
			align( desc );

			date.x = x + width - date.width() - 2;
			date.y = y + (height - date.height()) / 2f + 1;
			align( date );
		}

		@Override
		protected void onClick() {
			StringBuilder body = new StringBuilder();
			body.append( rec.win ? "通关：守住五十波" : "止步：第 " + rec.wave + " 波" );
			if (rec.reason != null && !rec.reason.isEmpty() && !rec.win) {
				body.append( "\n结局：" ).append( rec.reason );
			}
			body.append( "\n职业：" ).append( classTitle( rec ) )
					.append( "\n棋手等级：" ).append( rec.level )
					.append( "\n剩余生命：" ).append( rec.hp ).append( " / " ).append( rec.hpMax )
					.append( "\n结余金币：" ).append( rec.gold )
					.append( "\n用时：" ).append( ChessRankings.formatDuration( rec.seconds ) )
					.append( "\n时间：" ).append( rec.date() );
			if (rec.lineup != null && !rec.lineup.isEmpty()) {
				body.append( "\n\n终局阵容：\n" ).append( rec.lineup );
			}
			ShatteredPixelDungeon.scene().addToFront( new WndJournalItem( new Image( shield ),
					"第 " + rank + " 名 · " + (rec.win ? "通关" : "止步") + " · 第" + rec.wave + "波",
					body.toString() ) );
		}
	}
}
