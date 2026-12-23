package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Group;
import com.watabou.noosa.Game;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.RectF;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** A compact deployment tray that slides out after the last available unit. */
public class WndRaidDeploy extends Group {
	private static final int MARGIN = 4;
	private static final int HEADER = 15;
	private static final int CARD_H = 27;
	private static final int ROW = CARD_H + 2;

	private final ArrayList<Card> cards = new ArrayList<>();
	private final RenderedTextBlock title;
	private final ColorBlock background;
	private final float panelX, panelY, panelW, panelH, columnW;
	private final int columns;
	private ScrollPane list;
	private float slide;
	private boolean closing;

	public WndRaidDeploy( Consumer<HomeTroop> arm, List<HomeTroop> troops, RectF insets ){
		camera = PixelScene.uiCamera;
		float usableW = PixelScene.uiCamera.width - insets.left - insets.right;
		panelW = Math.min( usableW - 8, 360 );
		columns = Math.max( 2, (int)(panelW / 65f) );
		columnW = (panelW - 2 * MARGIN - 3) / columns;
		int rows = (troops.size() + columns - 1) / columns;
		int visibleRows = PixelScene.uiCamera.height - insets.top - insets.bottom < 185 ? 1 : 2;
		float listHeight = Math.min( rows, visibleRows ) * ROW;
		panelH = HEADER + listHeight + MARGIN;
		panelX = insets.left + (usableW - panelW) / 2f;
		panelY = PixelScene.uiCamera.height - insets.bottom - panelH - MARGIN;

		background = new ColorBlock( panelW, panelH, 0xF1211A14 );
		background.x = panelX;
		background.y = panelY;
		add( background );
		title = PixelScene.renderTextBlock( 7 );
		title.hardlight( 0xFFF0B3 );
		title.setPos( panelX + MARGIN, panelY + 3 );
		add( title );

		if (rows == 0) return;
		Component body = new Component();
		for (int i = 0; i < troops.size(); i++){
			Card card = new Card( troops.get( i ), i % columns * columnW, i / columns * ROW, columnW - 2 );
			cards.add( card );
			body.add( card.background );
			body.add( card.name );
			body.add( card.count );
		}
		body.setSize( panelW - 2 * MARGIN, rows * ROW );
		list = new ScrollPane( body ){
			@Override protected void onTap( float x, float y, float startX, float startY ){
				if (closing) return;
				int index = cardAt( x, y );
				if (index < 0 || index != cardAt( startX, startY )) return;
				Card card = cards.get( index );
				if (card.enabled) arm.accept( card.troop );
			}
		};
		add( list );
		list.setRect( panelX + MARGIN, panelY + HEADER, panelW - 2 * MARGIN, listHeight );
	}

	private int cardAt( float x, float y ){
		if (x < 0 || y < 0 || x >= columns * columnW || x % columnW >= columnW - 2 || y % ROW >= CARD_H) return -1;
		int index = (int)(y / ROW) * columns + (int)(x / columnW);
		return index < cards.size() ? index : -1;
	}

	public float top(){ return panelY; }

	public void close( boolean immediate ){
		closing = true;
		if (immediate) visible = false;
	}

	@Override public synchronized void update(){
		super.update();
		if (!closing || !visible) return;
		slide = Math.min( 1f, slide + Game.elapsed / 0.24f );
		float y = panelY + (panelH + 18f) * slide;
		background.y = y;
		title.setPos( panelX + MARGIN, y + 3f );
		if (list != null) list.setPos( panelX + MARGIN, y + HEADER );
		if (slide >= 1f) visible = false;
	}

	public boolean hitTest( float x, float y ){
		return visible && x >= panelX && x < panelX + panelW && y >= panelY && y < panelY + panelH;
	}

	public void refresh( int[] remaining, int popUsed, int popCap, HomeTroop armed ){
		title.text( Messages.get( HomeScene.class, "raid_deploy_title", popUsed, popCap ) );
		for (Card card : cards){
			int count = remaining[card.troop.ordinal()];
			card.enabled = count > 0 && card.troop.popCost <= popCap - popUsed;
			card.background.hardlight( card.troop == armed ? 0x396761 : card.enabled ? 0x5B4B3B : 0x39322B );
			card.name.hardlight( card.enabled ? 0xFFFFFF : 0xA19B91 );
			card.count.text( Integer.toString( count ) );
		}
	}

	private static class Card {
		final HomeTroop troop;
		final ColorBlock background;
		final RenderedTextBlock name, count;
		boolean enabled;

		Card( HomeTroop troop, float x, float y, float width ){
			this.troop = troop;
			background = new ColorBlock( width, CARD_H, 0xFFFFFFFF );
			background.x = x;
			background.y = y;
			name = PixelScene.renderTextBlock( 6 );
			name.text( Messages.get( HomeScene.class, "troop_" + troop.key ), (int)width - 6 );
			name.setPos( x + 3, y + 3 );
			count = PixelScene.renderTextBlock( 6 );
			count.hardlight( 0xFFD99D );
			count.setPos( x + 3, y + CARD_H - 9 );
		}
	}
}
