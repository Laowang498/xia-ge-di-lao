package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTraining;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.windows.WndOptions;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.Locale;

public final class WndTrainingGround extends Window {
	private static final int ROW_HEIGHT = 47;
	private final RenderedTextBlock stars;
	private final ScrollPane roster;
	private final ArrayList<HomeTroop> recruits = new ArrayList<>();
	private final EnumMap<HomeTroop, RenderedTextBlock> actions = new EnumMap<>( HomeTroop.class );

	public WndTrainingGround( HomeBuilding ground, Runnable manage ){
		int width = Math.min( 240, WndRaidHistory.availableWidth() );
		int height = Math.min( 251, WndRaidHistory.availableHeight() );
		resize( width, height );
		WndRaidHistory.label( this, msg( "b_training_ground" ), 9, TITLE_COLOR, 4, 3, width - 8 );
		Image star = HomeResourceArt.star( 9 );
		star.x = 4;
		star.y = 15;
		add( star );
		stars = WndRaidHistory.label( this, "", 7, TITLE_COLOR, 15, 16, width - 19 );
		WndRaidHistory.label( this, msg( "training_xp", ground.level + 3 ), 6, WHITE, 4, 28, width - 8 );

		Component list = new Component();
		int y = 0;
		for (HomeTroop troop : HomeTroop.TRAINABLE){
			if (!troop.trainingGroundTroop()) continue;
			recruits.add( troop );
			WndRaidHistory.label( list, msg( "troop_" + troop.key ), 7, TITLE_COLOR, 1, y + 2, width - 14 );
			String cost = troop.trainingGroundLevel > 0
					? msg( "training_buildings_required", troop.unlocksAtBarracksLevel, troop.trainingGroundLevel )
					//2026-12-10：纯星星即时解锁（骷髅热气球 3 星）不显示耗时
					: troop.unlockDurationMs == 0
							? msg( "training_cost_stars", troop.unlockStars, troop.unlocksAtBarracksLevel )
							: msg( "training_cost", troop.unlockStars, troop.unlockDurationMs / 60_000L, troop.unlocksAtBarracksLevel );
			WndRaidHistory.label( list, cost, 6, WHITE, 1, y + 14, width - 14 );
			ColorBlock button = new ColorBlock( width - 15, 18, 0xFF63362E );
			button.x = 1;
			button.y = y + 25;
			list.add( button );
			actions.put( troop, WndRaidHistory.label( list, "", 6, WHITE, 5, y + 30, width - 23 ) );
			y += ROW_HEIGHT;
		}
		list.setSize( width - 9, y );
		float actionRight = width - 14;
		roster = new ScrollPane( list ){
			@Override protected void onTap( float x, float y, float startX, float startY ){
				int row = actionRow( x, y, actionRight );
				if (row < 0 || row != actionRow( startX, startY, actionRight )) return;
				HomeTroop troop = recruits.get( row );
				if (HomeData.training().status( troop ) == HomeTraining.Status.AVAILABLE) confirm( troop );
			}
		};
		add( roster );
		roster.setRect( 3, 43, width - 6, Math.max( 10, height - 72 ) );
		RedButton details = new RedButton( msg( "tech_manage" ), 7 ){
			@Override protected void onClick(){ hide(); manage.run(); }
		};
		RedButton close = new RedButton( msg( "info_close" ), 7 ){
			@Override protected void onClick(){ hide(); }
		};
		details.setRect( 3, height - 24, width / 2f - 5, 22 );
		close.setRect( width / 2f + 2, height - 24, width / 2f - 5, 22 );
		add( details );
		add( close );
		refresh();
	}

	private int actionRow( float x, float y, float actionRight ){
		if (x < 1 || x >= actionRight || y < 0 || y >= recruits.size() * ROW_HEIGHT) return -1;
		float localY = y % ROW_HEIGHT;
		return localY >= 25f && localY < 43f ? (int)(y / ROW_HEIGHT) : -1;
	}

	@Override public void update(){
		super.update();
		refresh();
	}

	private void refresh(){
		HomeTraining training = HomeData.training();
		stars.text( msg( "training_stars", HomeData.research().stars() ) );
		for (HomeTroop troop : actions.keySet()){
			HomeTraining.Status status = training.status( troop );
			RenderedTextBlock button = actions.get( troop );
			if (status == HomeTraining.Status.IN_PROGRESS){
				long sec = (training.remainingMs( System.currentTimeMillis() ) + 999L) / 1000L;
				button.text( msg( "training_in_progress", sec / 60, sec % 60 ) );
			} else {
				button.text( msg( "training_" + status.name().toLowerCase( Locale.ROOT ) ) );
			}
			button.hardlight( status == HomeTraining.Status.AVAILABLE ? WHITE : 0xC5B7B0 );
		}
	}

	private void confirm( HomeTroop troop ){
		parent.add( new WndOptions( msg( "troop_" + troop.key ), msg( "training_confirm", troop.unlockStars ),
				msg( "training_available" ), msg( "info_close" ) ){
			@Override protected void onSelect( int index ){
				if (index == 0) HomeData.startTroopUnlock( troop, System.currentTimeMillis() );
			}
		} );
	}

	private static String msg( String key, Object... args ){
		return Messages.get( HomeScene.class, key, args );
	}
}
