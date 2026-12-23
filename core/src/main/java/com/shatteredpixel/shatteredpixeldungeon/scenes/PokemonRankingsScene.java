/*
 * 宝可梦模式·排行榜列表（玩家口径 2026-11-10）
 * 独立数据源 PokemonRankings（pokemon/rankings.dat），与主排行榜互不读写。
 * 行内展示：胜负 · 得分 · 层数 · 日期；点击打开详情窗（统计 / 宠物两页）。
 */

package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.PokemonRankings;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.ui.Button;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.windows.IconTitle;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndPokemonRanking;
import com.watabou.noosa.BitmapText;
import com.watabou.noosa.Camera;
import com.watabou.utils.RectF;

public class PokemonRankingsScene extends PixelScene {

	private static final float ROW_H_MIN = 18f;
	private static final float ROW_H_MAX = 30f;
	private static final float MAX_ROW_W = 220f;

	@Override
	public void create(){
		super.create();

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		ExitButton btnExit = new ExitButton(){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade( PokemonTitleScene.class );
			}
		};
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		PokemonRankings.load();

		IconTitle title = new IconTitle( Icons.RANKINGS.get(), "宝可梦排行榜" );
		title.setSize( 200, 0 );
		title.setPos(
				insets.left + (w - title.reqWidth()) / 2f,
				insets.top + (20 - title.height()) / 2f );
		align( title );
		add( title );

		if (PokemonRankings.records.isEmpty()){
			RenderedTextBlock none = PixelScene.renderTextBlock( "暂无对局记录", 8 );
			none.hardlight( 0xCCCCCC );
			none.setPos(
					insets.left + (w - none.width()) / 2f,
					insets.top + (h - none.height()) / 2f );
			align( none );
			add( none );
			fadeIn();
			return;
		}

		int n = PokemonRankings.records.size();
		float rowHeight = Math.max( ROW_H_MIN, Math.min( ROW_H_MAX, (h - 30f) / n ) );
		float top = insets.top + Math.max( 28f, (h - rowHeight * n) / 2f );
		float rowW = Math.min( MAX_ROW_W + 40, w - 8 );

		int pos = 0;
		for (PokemonRankings.Record rec : PokemonRankings.records){
			Row row = new Row( pos, rec );
			row.setRect( insets.left + (w - rowW) / 2f, top + pos * rowHeight, rowW, rowHeight );
			add( row );
			pos++;
		}

		RenderedTextBlock total = PixelScene.renderTextBlock(
				"近 " + n + " 局 · 胜 " + countWins() + " 负 " + (n - countWins()), 7 );
		total.hardlight( 0xCCCCCC );
		total.setPos( insets.left + (w - total.width()) / 2f, insets.top + h - total.height() - 4 );
		align( total );
		add( total );

		fadeIn();
	}

	private static int countWins(){
		int c = 0;
		for (PokemonRankings.Record rec : PokemonRankings.records){
			if (rec.win) c++;
		}
		return c;
	}

	@Override
	protected void onBackPressed(){
		ShatteredPixelDungeon.switchNoFade( PokemonTitleScene.class );
	}

	private static class Row extends Button {

		private final PokemonRankings.Record rec;

		private RenderedTextBlock desc;
		private BitmapText date;

		Row( int pos, PokemonRankings.Record rec ){
			super();
			this.rec = rec;

			desc = renderTextBlock(
					"#" + (pos + 1) + "  " + (rec.win ? "胜利" : "失败")
							+ " · 得分 " + rec.score
							+ " · 第 " + rec.depth + " 层", 7 );
			desc.hardlight( rec.win ? 0xFFFF88 : 0xDDDDDD );
			add( desc );

			date = new BitmapText( rec.date(), PixelScene.pixelFont );
			date.measure();
			date.hardlight( 0x888888 );
			add( date );
		}

		@Override
		protected void layout(){
			super.layout();

			desc.maxWidth( (int)(width - 76) );
			desc.setPos( x + 4, y + (height - desc.height()) / 2f + 1 );
			align( desc );

			date.x = x + width - date.width() - 2;
			date.y = y + (height - date.height()) / 2f + 1;
			align( date );
		}

		@Override
		protected void onClick(){
			ShatteredPixelDungeon.scene().addToFront( new WndPokemonRanking( rec ) );
		}
	}
}
