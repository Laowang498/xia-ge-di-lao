package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.HomeSnapshot;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidNet;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidProfile;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.bot.BotHomeCatalog;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;

import java.util.ArrayList;

import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.label;
import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.msg;

public class WndRaidSearch extends Window {

	public static final String UPDATE_REQUIRED = "raid_update_required";

	public interface Listener {
		void onSearch( WndRaidSearch window, boolean refresh );
		void onPick( WndRaidSearch window, HomeSnapshot target );
	}

	private static final int PAD = 5;
	private static final int BUTTON_H = 24;
	private static final int GAP = 4;
	private final Listener listener;
	private Group body;
	private RaidNet.SearchResult result;
	private boolean busy;
	private boolean layoutPending;
	private String refreshMessage;

	public WndRaidSearch( Listener listener ) {
		this.listener = listener;
		layout();
	}

	public boolean isOpen() {
		return parent != null;
	}

	public void setSearching( boolean searching ) {
		if (searching) refreshMessage = null;
		busy = searching;
		if (active) layout();
		else layoutPending = true;
	}

	public void showResults( RaidNet.SearchResult result ) {
		refreshMessage = null;
		this.result = result;
		setSearching( false );
	}

	public java.util.List<String> shownOwners() {
		ArrayList<String> owners = new ArrayList<>();
		if (result != null) for (HomeSnapshot candidate : result.candidates) owners.add( candidate.owner );
		return owners;
	}

	public void showRefreshMessage( String key ) {
		refreshMessage = key;
		setSearching( false );
	}

	private void layout() {
		layoutPending = false;
		if (body != null){
			remove( body );
			body.destroy();
		}
		body = new Group();
		add( body );
		int w = Math.min( 224, WndRaidHistory.availableWidth() );
		int innerW = w - 2 * PAD;
		RenderedTextBlock title = label( body, msg( result == null ? "raid" : "raid_search_title" ),
				10, TITLE_COLOR, PAD, PAD, innerW );
		title.setPos( (w - title.width()) / 2, PAD );
		int top = (int)Math.ceil( title.bottom() ) + 4;
		String myName = RaidProfile.name();
		if (RaidProfile.valid( myName )){
			RenderedTextBlock identity = label( body, msg( "camp_home_name", myName ),
					7, TITLE_COLOR, PAD + 4, top + 2, innerW - 8 );
			float pillH = identity.height() + 4;
			ColorBlock pillBg = new ColorBlock( Math.max( 1, innerW - 2 ), Math.max( 1, pillH - 2 ), 0xFF231B13 );
			pillBg.x = PAD + 1; pillBg.y = top + 1;
			body.addToBack( pillBg );
			ColorBlock pillBorder = new ColorBlock( innerW, pillH, 0x99C9A24A );
			pillBorder.x = PAD; pillBorder.y = top;
			body.addToBack( pillBorder );
			identity.setPos( (w - identity.width()) / 2, top + 2 );
			top = (int)Math.ceil( top + pillH ) + 4;
		} else {
			top += 2;
		}
		String statusText = result == null ? msg( "raid_search_intro" )
				: msg( "raid_search_quota",
				Math.min( result.attacksLeft, HomeData.raidAttacksLeft( System.currentTimeMillis() ) ), result.freeLeft );
		RenderedTextBlock status = label( body, statusText, 7, 0xE6D7BB, PAD, top, innerW );
		top = (int)Math.ceil( status.bottom() ) + 5;
		if (refreshMessage != null){
			RenderedTextBlock notice = label( body, msg( refreshMessage ), 7, TITLE_COLOR, PAD, top, innerW );
			top = (int)Math.ceil( notice.bottom() ) + 4;
		}

		Component rows = new Component();
		ArrayList<ColorBlock> cards = new ArrayList<>();
		float rowY = 0;
		if (result != null){
			for (HomeSnapshot candidate : result.candidates){
				int cardW = innerW - 4;
				boolean bot = BotHomeCatalog.isBot( candidate.owner );
				RenderedTextBlock name = label( rows,
						bot ? candidate.displayName() + " [" + msg( "bot_tag" ) + "]" : candidate.displayName(),
						8, bot ? 0xC7B8E6 : WHITE, 6, rowY + 4, cardW - 12 );
				RenderedTextBlock stats = label( rows,
						msg( "raid_candidate_stats", candidate.campLevel, candidate.power ),
						6, 0xD4BA8D, 6, name.bottom() + 3, cardW - 12 );
				float cardH = Math.max( 29, stats.bottom() + 5 - rowY );
				ColorBlock card = new ColorBlock( cardW, cardH, 0xFF5A4632 );
				card.y = rowY;
				ColorBlock cardFill = new ColorBlock( Math.max( 1, cardW - 2 ), Math.max( 1, cardH - 2 ), 0xFF2B221A );
				cardFill.x = 1;
				cardFill.y = rowY + 1;
				cards.add( card );
				rows.addToBack( cardFill );
				rows.addToBack( card );
				rowY += cardH + 4;
			}
			if (cards.isEmpty()){
				rowY = label( rows, msg( "raid_search_empty" ), 7, 0xB4ADA4, 3, 3, innerW - 6 ).bottom() + 4;
			}
		}

		boolean stacked = w < 178;
		int footerH = stacked ? 2 * BUTTON_H + GAP : BUTTON_H;
		int h = Math.min( WndRaidHistory.availableHeight(), top + (int)Math.ceil( rowY ) + footerH + 2 * PAD );
		resize( w, h );
		int footerY = h - PAD - footerH;
		if (result != null){
			rows.setSize( innerW, rowY );
			ScrollPane pane = new ScrollPane( rows ) {
				@Override protected void onTap( float x, float y, float startX, float startY ) {
					if (busy || Math.hypot( x - startX, y - startY ) > 8) return;
					for (int i = 0; i < cards.size(); i++){
						ColorBlock card = cards.get( i );
						if (card.overlapsPoint( x, y ) && card.overlapsPoint( startX, startY )){
							HomeSnapshot target = result.candidates.get( i );
							active = false;
							listener.onPick( WndRaidSearch.this, target );
							return;
						}
					}
				}
			};
			body.add( pane );
			pane.setRect( PAD, top, innerW, footerY - PAD - top );
		} else {
			rows.destroy();
		}

		int secondaryW = stacked ? (innerW - GAP) / 2 : (innerW - 2 * GAP) / 4;
		int primaryW = stacked ? innerW : innerW - 2 * (secondaryW + GAP);
		boolean free = result == null || result.freeLeft > 0 || !RaidNet.online();
		boolean updateRequired = UPDATE_REQUIRED.equals( refreshMessage );
		String action = busy ? msg( "raid_search_busy" ) : result == null || updateRequired ? msg( "raid_search_begin" )
				: free ? msg( "raid_search_refresh_free" ) : msg( "raid_search_refresh", result.price );
		RedButton search = button( action, PAD, footerY, primaryW, () -> listener.onSearch( this, result != null ) );
		search.enable( !busy && !updateRequired && (free || HomeData.amount( "gold" ) >= result.price) );
		int secondaryY = stacked ? footerY + BUTTON_H + GAP : footerY;
		int historyX = stacked ? PAD : PAD + primaryW + GAP;
		button( msg( "raid_history" ), historyX, secondaryY, secondaryW, this::openHistory );
		int closeX = historyX + secondaryW + GAP;
		button( msg( "raid_close" ), closeX, secondaryY, w - PAD - closeX, this::hide );
	}

	private void openHistory() {
		if (parent == null) return;
		active = false;
		parent.add( new WndRaidHistory( () -> {
			active = true;
			if (layoutPending) layout();
		} ) );
	}

	private RedButton button( String text, int x, int y, int w, Runnable action ) {
		RedButton button = new RedButton( text, 7 ) {
			@Override protected void onClick() { action.run(); }
		};
		button.multiline = true;
		button.setRect( x, y, w, BUTTON_H );
		body.add( button );
		return button;
	}
}
