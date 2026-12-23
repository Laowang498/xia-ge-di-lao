package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeResourceArt;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidHistory;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.label;
import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.msg;

/** The battle settlement and a saved record share the same detailed view. */
public class WndRaidResult extends Window {

	private static final int MARGIN = 5;
	private static final int BUTTON_H = 22;
	private final Runnable onClose;

	public WndRaidResult( RaidHistory.Entry entry, boolean defense, Runnable onClose, boolean settlement ) {
		this( entry, defense, onClose, settlement, 0 );
	}

	public WndRaidResult( RaidHistory.Entry entry, boolean defense, Runnable onClose, boolean settlement, int researchStars ) {
		this( entry, defense, onClose, settlement, researchStars, false );
	}

	public WndRaidResult( RaidHistory.Entry entry, boolean defense, Runnable onClose, boolean settlement,
			int researchStars, boolean plunderResourcesEarned ){
		this.onClose = onClose;
		int w = Math.min( 204, WndRaidHistory.availableWidth() );
		int contentW = w - 2 * MARGIN;
		RenderedTextBlock title = label( this, msg( settlement ? "raid_result_title" : "raid_details" ),
				10, TITLE_COLOR, MARGIN, MARGIN, contentW );
		title.setPos( (w - title.width()) / 2, MARGIN );
		int top = (int)Math.ceil( title.bottom() ) + MARGIN;

		Component body = new Component();
		int textW = contentW - 7;
		float y = label( body, opponent( entry, defense ), 9, WHITE, 2, 0, textW ).bottom() + 3;
		y = label( body, date( entry ), 6, 0xB4ADA4, 2, y, textW ).bottom() + 4;
		y = label( body, msg( "raid_stars", entry.stars + "/3" ), 8, TITLE_COLOR, 2, y, textW ).bottom() + 5;
		if (!defense && !entry.delivery().isEmpty()){
			String status = entry.delivery();
			String message = "pending".equals( status ) ? msg( "raid_delivery_pending" )
					: "waiting".equals( status ) ? msg( "raid_delivery_waiting" ) : msg( "raid_delivery_failed", status );
			y = label( body, message, 8, 0xFFC76B, 2, y, textW ).bottom() + 5;
		}
		if (researchStars > 0){
			Image star = HomeResourceArt.star( 9 );
			star.x = 2;
			star.y = y - 1;
			body.add( star );
			y = label( body, msg( "tech_stars_earned", researchStars ), 7, TITLE_COLOR, 13, y, textW - 11 ).bottom() + 4;
		}
		if (plunderResourcesEarned){
			y = label( body, msg( "raid_plunder_spawn" ), 7, TITLE_COLOR, 2, y, textW ).bottom() + 4;
		}
		String buildingCount = defense ? msg( "raid_detail_buildings_lost", entry.buildings.size() )
				: msg( "raid_destroyed", entry.buildings.size(), entry.totalIntact );
		y = field( body, buildingCount, breakdown( entry.buildings, true ), y, textW );
		if (!entry.traps.isEmpty()){
			y = field( body, msg( "raid_detail_traps", entry.traps.size() ),
					breakdown( entry.traps, true ), y, textW );
		}
		y = field( body, msg( "raid_detail_own_units", entry.ownDeaths.size() ),
				breakdown( entry.ownDeaths, false ), y, textW );
		y = field( body, msg( defense ? "raid_summary_enemy" : "raid_detail_kills", casualtyCount( entry.enemyDeaths ) ),
				entry.enemyDeaths == null ? null : breakdown( entry.enemyDeaths, false ), y, textW );
		y = field( body, msg( defense ? "raid_detail_losses" : "raid_detail_loot" ), resources( entry, defense ), y, textW );
		body.setSize( contentW, y );

		int h = Math.min( WndRaidHistory.availableHeight(), top + (int)Math.ceil( y ) + BUTTON_H + 2 * MARGIN );
		resize( w, h );
		int closeY = h - BUTTON_H - MARGIN;
		ScrollPane pane = new ScrollPane( body );
		add( pane );
		pane.setRect( MARGIN, top, contentW, closeY - MARGIN - top );
		RedButton close = new RedButton( msg( settlement ? "raid_return" : "raid_close" ), 8 ) {
			@Override protected void onClick() { onBackPressed(); }
		};
		close.setRect( MARGIN, closeY, contentW, BUTTON_H );
		add( close );
	}

	@Override
	public void onBackPressed() {
		hide();
		if (onClose != null) onClose.run();
	}

	private static float field( Component body, String name, String value, float y, int w ) {
		y = label( body, name, 7, 0xF0C77B, 2, y, w ).bottom() + 3;
		if (value != null) y = label( body, value, 7, WHITE, 2, y, w ).bottom();
		return y + 6;
	}

	static String opponent( RaidHistory.Entry entry, boolean defense ) {
		String name = entry.opponent == null || entry.opponent.trim().isEmpty()
				? msg( "raid_unknown_opponent" ) : entry.opponent;
		return msg( defense ? "raid_attacker" : "raid_defender", name );
	}

	static String date( RaidHistory.Entry entry ) {
		return entry.time <= 0 ? msg( "raid_unknown_time" )
				: new SimpleDateFormat( "yyyy-MM-dd HH:mm", Locale.ROOT ).format( new Date( entry.time ) );
	}

	static String casualtyCount( List<String> units ) {
		return units == null ? msg( "raid_old_report_missing" ) : Integer.toString( units.size() );
	}

	static String resources( RaidHistory.Entry entry, boolean defense ) {
		ArrayList<String> values = new ArrayList<>();
		for (int i = 0; i < HomeSnapshot.RES_KEYS.length; i++){
			int amount = entry.resource( i );
			if (amount > 0){
				String resource = msg( "res_" + HomeSnapshot.RES_KEYS[i] );
				values.add( msg( defense ? "raid_loss_row" : "raid_loot_row", resource, amount ) );
			}
		}
		return values.isEmpty() ? msg( "raid_report_no_loss" ) : String.join( " · ", values );
	}

	private static String breakdown( List<String> items, boolean buildings ) {
		if (items.isEmpty()) return null;
		Map<String, Integer> counts = new LinkedHashMap<>();
		for (String item : items){
			String name;
			if (buildings){
				int at = item.indexOf( '@' );
				String type = at < 0 ? item : item.substring( 0, at );
				try {
					name = HomeScene.buildingName( HomeBuilding.Type.valueOf( type ) );
				} catch (IllegalArgumentException e){
					name = msg( "raid_unknown_building" );
				}
			} else {
				HomeTroop troop = HomeTroop.byKey( item );
				name = troop == null ? msg( "raid_unknown_unit" ) : msg( "troop_" + troop.key );
			}
			counts.put( name, counts.getOrDefault( name, 0 ) + 1 );
		}
		ArrayList<String> values = new ArrayList<>();
		for (Map.Entry<String, Integer> item : counts.entrySet()){
			values.add( msg( "raid_detail_count", item.getKey(), item.getValue() ) );
		}
		return String.join( " · ", values );
	}
}
