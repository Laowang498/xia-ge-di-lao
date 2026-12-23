package com.shatteredpixel.shatteredpixeldungeon.scenes;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.effects.BannerSprites;
import com.shatteredpixel.shatteredpixeldungeon.garden.GardenData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.ui.ExitButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.TitleBackground;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Image;
import com.watabou.noosa.NinePatch;
import com.watabou.noosa.audio.Music;
import com.watabou.utils.RectF;

/**
 * 地牢之弈 —— 模式主页面（2026-12-10 界面优化）。
 *
 * 展示：模式标识、历史战绩与每日首胜奖励状态卡、
 * 「进入地牢」「棋局图鉴」「返回主菜单」清晰分区排版（兼容横竖屏）。
 */
public class DungeonChessTitleScene extends PixelScene {

	@Override
	public void create(){
		super.create();

		MetaProgress.loadGlobal();
		GardenData.ensureInitialized();

		Music.INSTANCE.playTracks(
				new String[]{ Assets.Music.THEME_1, Assets.Music.THEME_2 },
				new float[]{ 1, 1 },
				false );

		uiCamera.visible = false;

		int w = Camera.main.width;
		int h = Camera.main.height;
		RectF insets = getCommonInsets();

		add( new TitleBackground( w, h ) );

		w -= insets.left + insets.right;
		h -= insets.top + insets.bottom;

		boolean land = landscape();

		Image title = BannerSprites.get( land
				? BannerSprites.Type.TITLE_LAND : BannerSprites.Type.TITLE_PORT );
		add( title );

		float topRegion = Math.max( title.height - 8, h * (land ? 0.34f : 0.32f) );
		title.x = insets.left + (w - title.width()) / 2f;
		title.y = insets.top + 2 + Math.max( 0f, (topRegion - title.height()) / 2f );
		align( title );

		RenderedTextBlock modeTag = PixelScene.renderTextBlock( "—— 地牢之弈 ——", 9 );
		modeTag.hardlight( Window.TITLE_COLOR );
		modeTag.setPos( insets.left + (w - modeTag.width()) / 2f, title.y + title.height() + 2 );
		align( modeTag );
		add( modeTag );

		RenderedTextBlock sub = PixelScene.renderTextBlock( "商店刷新 · 升星合成 · 50 波自动对弈", 6 );
		sub.hardlight( 0x9AB0C8 );
		sub.setPos( insets.left + (w - sub.width()) / 2f, modeTag.bottom() + 2 );
		align( sub );
		add( sub );

		ExitButton btnExit = new ExitButton(){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade( TitleScene.class );
			}
		};
		btnExit.setPos( insets.left + w - btnExit.width(), insets.top );
		add( btnExit );

		// 棋局战绩 & 每日首胜状态卡片
		float cardW = Math.min( land ? 210 : 126, w - 12 );
		NinePatch infoBg = Chrome.get( Chrome.Type.TOAST_TR );
		add( infoBg );

		int bestWave = MetaProgress.chessStandaloneBestWave();
		int wins = MetaProgress.chessStandaloneWins();
		int runs = MetaProgress.chessStandaloneRuns();
		int winRate = runs > 0 ? Math.round( wins * 100f / runs ) : 0;
		boolean dailyDone = MetaProgress.isChessDailyFirstWinClaimedToday();
		int homeChests = HomeData.chessChests().size() + HomeData.pendingChessChests();

		RenderedTextBlock recordText = PixelScene.renderTextBlock(
				"历史最高：第 " + bestWave + " 波    累计通关：" + wins + " 次\n累计对局：" + runs + " 局    通关率：" + winRate + "%", 6 );
		recordText.hardlight( 0xCFE3F4 );
		recordText.maxWidth( (int)(cardW - infoBg.marginHor() - 6) );
		add( recordText );

		String dailyStr = dailyDone
				? "今日首胜奖励：已领取（明日重置）"
				: "今日首胜：通关50波获任务装备 + 花园箱 + 家园宝箱";
		if (homeChests > 0){
			dailyStr += "\n家园待开启棋局宝箱：" + homeChests + " 个";
		}
		RenderedTextBlock dailyText = PixelScene.renderTextBlock( dailyStr, 6 );
		dailyText.hardlight( dailyDone ? 0x8CE89A : 0xFFE680 );
		dailyText.maxWidth( (int)(cardW - infoBg.marginHor() - 6) );
		add( dailyText );

		float cardContentH = recordText.height() + 3 + dailyText.height();
		float cardH = cardContentH + infoBg.marginVer() + 6;
		float cardX = insets.left + (w - cardW) / 2f;
		float cardY = sub.bottom() + 6;

		infoBg.size( cardW, cardH );
		infoBg.x = cardX;
		infoBg.y = cardY;
		align( infoBg );

		recordText.setPos( cardX + (cardW - recordText.width()) / 2f,
				cardY + infoBg.marginTop() + 3 );
		align( recordText );
		dailyText.setPos( cardX + (cardW - dailyText.width()) / 2f,
				recordText.bottom() + 3 );
		align( dailyText );

		// 按钮区：主按钮「进入地牢」，次行并排「棋局图鉴」+「返回主菜单」
		float btnAreaW = Math.min( land ? 210 : 126, w - 12 );
		float btnH = 21;
		float btnX = insets.left + (w - btnAreaW) / 2f;
		float btnTop = Math.min( infoBg.y + infoBg.height() + 6,
				insets.top + h - btnH * 3 - 16 );
		btnTop = Math.max( infoBg.y + infoBg.height() + 4, btnTop );

		StyledButton btnDungeon = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "进入地牢" ){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchScene( StartScene.class );
			}
		};
		btnDungeon.icon( Icons.get( Icons.ENTER ) );
		btnDungeon.textColor( Window.TITLE_COLOR );
		btnDungeon.setRect( btnX, btnTop, btnAreaW, btnH );
		add( btnDungeon );

		float halfW = (btnAreaW - 4) / 2f;
		StyledButton btnJournal = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "棋局图鉴", 7 ){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade( DungeonChessJournalScene.class );
			}
		};
		btnJournal.icon( Icons.get( Icons.JOURNAL ) );
		btnJournal.textColor( Window.TITLE_COLOR );
		btnJournal.setRect( btnX, btnDungeon.bottom() + 4, halfW, btnH );
		add( btnJournal );

		StyledButton btnRank = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "排行榜", 7 ){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade( ChessRankingsScene.class );
			}
		};
		btnRank.icon( Icons.get( Icons.RANKINGS ) );
		btnRank.textColor( Window.TITLE_COLOR );
		btnRank.setRect( btnJournal.right() + 4, btnDungeon.bottom() + 4, halfW, btnH );
		add( btnRank );

		StyledButton btnBack = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "返回主菜单", 7 ){
			@Override
			protected void onClick(){
				ShatteredPixelDungeon.switchNoFade( TitleScene.class );
			}
		};
		btnBack.icon( Icons.get( Icons.EXIT ) );
		btnBack.setRect( btnX, btnJournal.bottom() + 4, btnAreaW, btnH );
		add( btnBack );

		fadeIn();
	}

	@Override
	protected void onBackPressed(){
		ShatteredPixelDungeon.switchNoFade( TitleScene.class );
	}
}
