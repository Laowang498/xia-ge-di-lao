package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidHistory;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PlatformSupport;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.List;

public class WndRaidHistory extends Window {

	private static final int MARGIN = 4;
	private static final int GAP = 6;
	private static final int FOOTER_H = 22;
	private static final int DEFENSE_COLOR = 0xFF9D82;
	private static final int ATTACK_COLOR = 0xA9DF98;
	private final Runnable onClose;
	private boolean openingHistory;

	public WndRaidHistory() {
		this( null, null, null );
	}

	/** A non-null received list shows the new reports before returning to the home. */
	public WndRaidHistory( List<RaidHistory.Entry> received, Runnable showHistory ) {
		this( received, showHistory, null );
	}

	public WndRaidHistory( Runnable onClose ) {
		this( null, null, onClose );
	}

	public WndRaidHistory( List<RaidHistory.Entry> received, Runnable showHistory, Runnable onClose ) {
		this.onClose = onClose;
		boolean inbox = received != null;
		boolean sideBySide = !inbox && Game.width > Game.height;
		int w = Math.min( sideBySide ? 300 : 200, availableWidth() );
		int h = Math.min( 244, availableHeight() );
		resize( w, h );

		RenderedTextBlock title = label( this, msg( inbox ? "raid_inbox_title" : "raid_history" ),
				10, TITLE_COLOR, MARGIN, MARGIN, w - 2 * MARGIN );
		title.setPos( (w - title.width()) / 2, MARGIN );
		int top = (int)Math.ceil( title.bottom() ) + GAP;
		int bottom = h - FOOTER_H - 2 * MARGIN;
		int contentW = w - 2 * MARGIN;
		if (inbox){
			addList( received, true, true, MARGIN, top, contentW, bottom - top );
		} else if (sideBySide){
			int columnW = (contentW - GAP) / 2;
			addList( RaidHistory.defenses(), true, false, MARGIN, top, columnW, bottom - top );
			addList( RaidHistory.attacks(), false, false, MARGIN + columnW + GAP, top,
					contentW - columnW - GAP, bottom - top );
		} else {
			int sectionH = (bottom - top - GAP) / 2;
			addList( RaidHistory.defenses(), true, false, MARGIN, top, contentW, sectionH );
			int attackTop = top + sectionH + GAP;
			addList( RaidHistory.attacks(), false, false, MARGIN, attackTop, contentW, bottom - attackTop );
		}

		int footerY = h - FOOTER_H - MARGIN;
		RedButton close = new RedButton( msg( "raid_close" ), 8 ) {
			@Override protected void onClick() { hide(); }
		};
		int closeW = showHistory == null ? contentW : (contentW - GAP) / 2;
		close.setRect( w - MARGIN - closeW, footerY, closeW, FOOTER_H );
		add( close );
		if (showHistory != null){
			RedButton history = new RedButton( msg( "raid_history" ), 8 ) {
				@Override protected void onClick() {
					openingHistory = true;
					hide();
					showHistory.run();
				}
			};
			history.setRect( MARGIN, footerY, contentW - GAP - closeW, FOOTER_H );
			add( history );
		}
	}

	@Override
	public void hide() {
		super.hide();
		if (onClose != null && !openingHistory) onClose.run();
	}

	private void addList( List<RaidHistory.Entry> entries, boolean defense, boolean inbox,
			int x, int y, int w, int h ) {
		int color = defense ? DEFENSE_COLOR : ATTACK_COLOR;
		if (!inbox){
			RenderedTextBlock heading = label( this, msg( defense ? "raid_history_defense" : "raid_history_attack" ),
					8, color, x, y, w );
			int listY = (int)Math.ceil( heading.bottom() ) + 3;
			h -= listY - y;
			y = listY;
		}

		Component rows = new Component();
		ArrayList<ColorBlock> cards = new ArrayList<>();
		int cardW = w - 4;
		float pos = 0;
		for (RaidHistory.Entry entry : entries){
			float start = pos;
			RenderedTextBlock opponent = label( rows, WndRaidResult.opponent( entry, defense ),
					8, color, 4, pos + 4, cardW - 8 );
			RenderedTextBlock when = label( rows, WndRaidResult.date( entry ),
					6, 0xB4ADA4, 4, opponent.bottom() + 2, cardW - 8 );
			String summary = defense
					? msg( "raid_summary_defense", entry.buildings.size(), entry.ownDeaths.size() )
					: msg( "raid_summary_attack", entry.stars, entry.buildings.size(), WndRaidResult.casualtyCount( entry.enemyDeaths ) );
			RenderedTextBlock stats = label( rows, summary, 6, WHITE, 4, when.bottom() + 4, cardW - 8 );
			pos = stats.bottom() + 4;
			if (inbox){
				RenderedTextBlock loss = label( rows, msg( "raid_detail_resources_lost", WndRaidResult.resources( entry, true ) ),
						6, DEFENSE_COLOR, 4, pos, cardW - 8 );
				String enemy = msg( "raid_summary_enemy", WndRaidResult.casualtyCount( entry.enemyDeaths ) );
				pos = label( rows, enemy, 6, WHITE, 4, loss.bottom() + 2, cardW - 8 ).bottom() + 4;
			}
			ColorBlock card = new ColorBlock( cardW, Math.max( 34, pos - start ), 0xFF372E27 );
			card.y = start;
			rows.addToBack( card );
			cards.add( card );
			pos = card.y + card.height() + 3;
		}
		if (entries.isEmpty()){
			pos = label( rows, msg( defense ? "raid_history_empty_defense" : "raid_history_empty_attack" ),
					7, 0xB4ADA4, 4, 4, cardW - 8 ).bottom() + 4;
		}
		rows.setSize( w, Math.max( pos, 1 ) );
		ScrollPane pane = new ScrollPane( rows ) {
			@Override protected void onTap( float x, float y, float startX, float startY ) {
				if (Math.hypot( x - startX, y - startY ) > 8) return;
				for (int i = 0; i < cards.size(); i++){
					ColorBlock card = cards.get( i );
					if (card.overlapsPoint( x, y ) && card.overlapsPoint( startX, startY )){
						if (WndRaidHistory.this.parent != null){
							WndRaidHistory.this.active = false;
							WndRaidHistory.this.parent.add( new WndRaidResult( entries.get( i ), defense,
									() -> WndRaidHistory.this.active = true, false ) );
						}
						return;
					}
				}
			}
		};
		add( pane );
		pane.setRect( x, y, w, h );
	}

	static int availableWidth() {
		RectF safe = Game.platform.getSafeInsets( PlatformSupport.INSET_BLK );
		return (int)Math.min( PixelScene.uiCamera.width,
				(Game.width - safe.left - safe.right) / PixelScene.defaultZoom ) - 18;
	}

	static int availableHeight() {
		RectF safe = Game.platform.getSafeInsets( PlatformSupport.INSET_ALL );
		return (int)Math.min( PixelScene.uiCamera.height,
				(Game.height - 2 * Math.max( safe.top, safe.bottom )) / PixelScene.defaultZoom ) - 16;
	}

	static RenderedTextBlock label( Group parent, String value, int size, int color, float x, float y, int w ) {
		RenderedTextBlock text = PixelScene.renderTextBlock( size );
		text.setHightlighting( false );
		text.text( value, w );
		text.hardlight( color );
		text.setPos( x, y );
		parent.add( text );
		return text;
	}

	static String msg( String key, Object... args ) {
		return Messages.get( HomeScene.class, key, args );
	}
}
