package com.shatteredpixel.shatteredpixeldungeon.windows;

import com.shatteredpixel.shatteredpixeldungeon.Chrome;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessDailyRewards;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.GamesInProgress;
import com.shatteredpixel.shatteredpixeldungeon.MetaProgress;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.DungeonChessTitleScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.StartScene;
import com.shatteredpixel.shatteredpixeldungeon.ui.Icons;
import com.shatteredpixel.shatteredpixeldungeon.ui.RenderedTextBlock;
import com.shatteredpixel.shatteredpixeldungeon.ui.StyledButton;
import com.shatteredpixel.shatteredpixeldungeon.ui.Window;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;

/**
 * 地牢之奕独立模式：胜利 / 战败终局结算窗口（2026-12-10）。
 *
 * 展示本局达成波次、剩余生命、棋手等级、历史战绩，
 * 并在触发每日首胜时完整展示三项跨系统奖励明细，提供「再来一局」与「返回主界面」出口。
 */
public class WndChessRunResult extends Window {

	private static final int PAD = 6;
	private static final int BTN_H = 20;

	public WndChessRunResult( boolean won, int wave, int maxWaves, int heroHp, int heroMaxHp,
			int playerLevel, int gold, String detailReason, DungeonChessDailyRewards.Summary dailyReward ){
		super();

		int w = (int)Math.min( 168, PixelScene.uiCamera.width - 14 );
		float y = PAD;

		Image icon = Icons.get( won ? Icons.RANKINGS : Icons.SKULL );
		icon.x = PAD;
		icon.y = y;
		add( icon );

		RenderedTextBlock title = PixelScene.renderTextBlock(
				won ? "地牢之奕 · 胜利通关！" : "地牢之奕 · 棋局落幕", 9 );
		title.hardlight( won ? TITLE_COLOR : 0xFF6666 );
		title.maxWidth( w - (int)icon.width() - PAD * 3 );
		title.setPos( icon.x + icon.width() + 5, y + Math.max( 0f, (icon.height() - title.height()) / 2f ) );
		PixelScene.align( title );
		add( title );

		y = Math.max( icon.y + icon.height(), title.bottom() ) + 5;

		ColorBlock sep1 = new ColorBlock( w - PAD * 2, 1, 0xFF444444 );
		sep1.x = PAD;
		sep1.y = y;
		add( sep1 );
		y += 5;

		String subtitleText = won
				? "五十波攻势已全部守住，你赢得了这场对弈！"
				: (detailReason != null && !detailReason.isEmpty() ? detailReason : "你已无力再战，本局到此结束。");
		RenderedTextBlock subtitle = PixelScene.renderTextBlock( subtitleText, 7 );
		subtitle.hardlight( won ? 0xD8F5D0 : 0xFFCCCC );
		subtitle.maxWidth( w - PAD * 2 );
		subtitle.setPos( PAD, y );
		add( subtitle );
		y = subtitle.bottom() + 6;

		// 本局统计卡片
		String statsText = "达成波次：" + wave + " / " + maxWaves
				+ "\n剩余生命：" + Math.max( 0, heroHp ) + " / " + Math.max( 1, heroMaxHp )
				+ "\n棋手等级：" + playerLevel + " 级    结余金币：" + gold
				+ "\n历史最高：第 " + MetaProgress.chessStandaloneBestWave() + " 波"
				+ "    累计通关：" + MetaProgress.chessStandaloneWins() + " 次"
				+ (com.shatteredpixel.shatteredpixeldungeon.ChessRankings.lastRank > 0
						? "\n本局排行榜名次：第 " + com.shatteredpixel.shatteredpixeldungeon.ChessRankings.lastRank + " 名"
						: "");
		RenderedTextBlock stats = PixelScene.renderTextBlock( statsText, 6 );
		stats.hardlight( 0xCFE3F4 );
		stats.maxWidth( w - PAD * 2 - 6 );

		ColorBlock statsBg = new ColorBlock( w - PAD * 2, stats.height() + 8, 0x55121822 );
		statsBg.x = PAD;
		statsBg.y = y;
		add( statsBg );
		stats.setPos( PAD + 3, y + 4 );
		add( stats );
		y = statsBg.y + statsBg.height() + 6;

		// 每日首胜奖励区块
		if (won){
			String rewardTitleText = (dailyReward != null && dailyReward.granted)
					? "【每日首胜奖励已发放】"
					: "【每日首胜奖励】";
			RenderedTextBlock rewardTitle = PixelScene.renderTextBlock( rewardTitleText, 7 );
			rewardTitle.hardlight( TITLE_COLOR );
			rewardTitle.maxWidth( w - PAD * 2 );
			rewardTitle.setPos( PAD, y );
			add( rewardTitle );
			y = rewardTitle.bottom() + 3;

			StringBuilder rb = new StringBuilder();
			if (dailyReward != null && dailyReward.granted){
				if (dailyReward.unlockedEquipName != null){
					rb.append( "• 解锁任务装备：" ).append( dailyReward.unlockedEquipName ).append( "\n" );
				} else {
					rb.append( "• 任务装备池已全部解锁\n" );
				}
				rb.append( "• 花园奖励箱：" )
						.append( dailyReward.gardenChestGolden ? "【金宝箱】" : "【普通宝箱】" );
				if (dailyReward.gardenSeedsText != null && !dailyReward.gardenSeedsText.isEmpty()){
					rb.append( "（8露水 + " ).append( dailyReward.gardenSeedsText ).append( "）" );
				}
				rb.append( "\n• 家园 2×2 宝箱：" )
						.append( dailyReward.homeChestPlacedNow
								? "已出现在家园空地，前往点击开启"
								: "已入队，进入家园清理出 2×2 空地后自动出现" );
			} else {
				rb.append( "今日首胜奖励已领取，明天再次通关可继续领取。" );
			}

			RenderedTextBlock rewardBody = PixelScene.renderTextBlock( rb.toString(), 6 );
			rewardBody.hardlight( 0xFFE8A8 );
			rewardBody.maxWidth( w - PAD * 2 - 6 );
			ColorBlock rewardBg = new ColorBlock( w - PAD * 2, rewardBody.height() + 8, 0x55221C10 );
			rewardBg.x = PAD;
			rewardBg.y = y;
			add( rewardBg );
			rewardBody.setPos( PAD + 3, y + 4 );
			add( rewardBody );
			y = rewardBg.y + rewardBg.height() + 7;
		}

		float btnW = (w - PAD * 4) / 3f;
		StyledButton btnAgain = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "再来一局", 7 ){
			@Override
			protected void onClick(){
				cleanupAndSwitch( StartScene.class );
			}
		};
		btnAgain.icon( Icons.get( Icons.ENTER ) );
		btnAgain.textColor( TITLE_COLOR );
		btnAgain.setRect( PAD, y, btnW, BTN_H );
		add( btnAgain );

		StyledButton btnRank = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "排行榜", 7 ){
			@Override
			protected void onClick(){
				cleanupAndSwitch( com.shatteredpixel.shatteredpixeldungeon.scenes.ChessRankingsScene.class );
			}
		};
		btnRank.icon( Icons.get( Icons.RANKINGS ) );
		btnRank.setRect( btnAgain.right() + PAD, y, btnW, BTN_H );
		add( btnRank );

		StyledButton btnHome = new StyledButton( Chrome.Type.GREY_BUTTON_TR, "返回主界面", 7 ){
			@Override
			protected void onClick(){
				cleanupAndSwitch( DungeonChessTitleScene.class );
			}
		};
		btnHome.icon( Icons.get( Icons.EXIT ) );
		btnHome.setRect( btnRank.right() + PAD, y, btnW, BTN_H );
		add( btnHome );

		y = btnAgain.bottom() + PAD;
		resize( w, (int)Math.ceil( y ) );
	}

	private void cleanupAndSwitch( Class<? extends PixelScene> target ){
		hide();
		try {
			Dungeon.deleteGame( GamesInProgress.curSlot, true );
		} catch (Exception ignored){
		}
		DungeonChessMode.enter();
		ShatteredPixelDungeon.switchNoFade( target );
	}

	@Override
	public void onBackPressed(){
		cleanupAndSwitch( DungeonChessTitleScene.class );
	}
}
