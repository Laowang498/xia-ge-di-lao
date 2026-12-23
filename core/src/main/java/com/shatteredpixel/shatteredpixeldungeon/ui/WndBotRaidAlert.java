/*
 * 人机家园来袭提示窗：人机名、推演星级与预计损失概要。
 * 「迎战」启动 Defense 缩放版波次防御战；「弃防」立即按战报结算；
 * 右上角 X 关闭保留 pending，下次进家园再次提示。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidReport;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;

import java.util.ArrayList;

public class WndBotRaidAlert extends Window {

	private static final int MARGIN = 6;
	private static final int GAP = 4;
	private static final int BTN_H = 20;
	private static final int WARN_COLOR = 0xFF9D82;
	private static final int BODY_COLOR = 0xB4ADA4;

	public WndBotRaidAlert( RaidReport report, Runnable fight, Runnable forfeit ){
		super();

		int w = Math.min( 220, WndRaidHistory.availableWidth() );
		int contentW = w - 2 * MARGIN;

		RenderedTextBlock title = WndRaidHistory.label( this, msg( "bot_alert_title" ),
				9, WARN_COLOR, MARGIN, MARGIN, contentW );
		title.setPos( (w - title.width()) / 2f, MARGIN );
		float y = title.bottom() + 2 * GAP;

		RenderedTextBlock attacker = WndRaidHistory.label( this, msg( "bot_alert_attacker", report.attacker ),
				8, TITLE_COLOR, MARGIN, y, contentW );
		y = attacker.bottom() + GAP;

		RenderedTextBlock stars = WndRaidHistory.label( this, msg( "bot_alert_stars", report.stars ),
				7, BODY_COLOR, MARGIN, y, contentW );
		y = stars.bottom() + GAP;

		RenderedTextBlock loss = WndRaidHistory.label( this, msg( "bot_alert_loss", lossSummary( report ) ),
				7, BODY_COLOR, MARGIN, y, contentW );
		y = loss.bottom() + 2 * GAP;

		RedButton fightBtn = new RedButton( msg( "bot_alert_fight" ) ) {
			@Override protected void onClick() {
				hide();
				if (fight != null) fight.run();
			}
		};
		fightBtn.setRect( MARGIN, y, (contentW - GAP) / 2f, BTN_H );
		add( fightBtn );

		RedButton forfeitBtn = new RedButton( msg( "bot_alert_forfeit" ) ) {
			@Override protected void onClick() {
				hide();
				if (forfeit != null) forfeit.run();
			}
		};
		forfeitBtn.setRect( fightBtn.right() + GAP, y, fightBtn.width(), BTN_H );
		add( forfeitBtn );

		resize( w, (int) Math.ceil( forfeitBtn.bottom() ) + MARGIN );
	}

	private static String lossSummary( RaidReport report ){
		ArrayList<String> rows = new ArrayList<>();
		for (int i = 0; i < HomeSnapshot.RES_KEYS.length; i++){
			if (report.loss[i] > 0){
				rows.add( msg( "raid_loss_row", msg( "res_" + HomeSnapshot.RES_KEYS[i] ), report.loss[i] ) );
			}
		}
		return rows.isEmpty() ? msg( "raid_report_no_loss" ) : String.join( " · ", rows );
	}

	private static String msg( String key, Object... args ){
		return Messages.get( HomeScene.class, key, args );
	}
}
