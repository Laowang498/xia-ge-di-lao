package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattlePotion;
import com.shatteredpixel.shatteredpixeldungeon.home.HomePotionBrewing;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitArt;
import com.shatteredpixel.shatteredpixeldungeon.home.raid.RaidRoster;
import com.watabou.input.PointerEvent;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.ui.Component;
import com.watabou.utils.PointF;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.BiConsumer;

import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.label;
import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.msg;

public class WndRaidConfig extends Window {

	private static final int COLS = 5;
	private static final int PAD = 4;
	private static final int GAP = 2;
	private static final float HOLD_SECONDS = 0.32f;
	private static final float MOVE_THRESHOLD = 4;
	private final RaidRoster roster;
	private final int popCap;
	private final List<HomeTroop> visibleTroops;
	private final int cell, pitch, gridX, fieldTop, stockTop, stockHeight;
	private final Component stock = new Component();
	private final ScrollPane inventory = new ScrollPane( stock );
	private final ArrayList<StockCell> entries = new ArrayList<>();
	private final RedButton confirm;
	private final RedButton potions;
	private final int[] potionLoadout = new int[HomeBattlePotion.values().length];
	private final RenderedTextBlock hint;
	private Group fieldItems, stockItems;
	private PointerEvent pressed;
	private int sourceSlot = -1;
	private StockCell sourceStock;
	private float held;
	private boolean scrolling;
	private Image ghost;
	private PointF origin, last;

	public WndRaidConfig( List<HomeData.TroopUnit> owned, List<HomeTroop> visibleTroops, int popCap,
			Consumer<List<HomeData.TroopUnit>> onConfirm, Runnable onCancel ) {
		this( owned, visibleTroops, popCap, (units, loadout) -> onConfirm.accept( units ), onCancel );
	}

	public WndRaidConfig( List<HomeData.TroopUnit> owned, List<HomeTroop> visibleTroops, int popCap,
			BiConsumer<List<HomeData.TroopUnit>, int[]> onConfirm, Runnable onCancel ) {
		this.visibleTroops = visibleTroops;
		this.popCap = popCap;
		roster = new RaidRoster( owned, popCap );
		int w = Math.min( 204, WndRaidHistory.availableWidth() );
		int h = Math.min( 234, WndRaidHistory.availableHeight() );
		resize( w, h );
		int usable = w - 2 * PAD;
		int widthCell = (usable - (COLS - 1) * GAP) / COLS;
		cell = Math.min( Math.min( 28, widthCell ), Math.max( 13, (h - 85) / 3 ) );
		pitch = cell + GAP;
		gridX = (w - (COLS * pitch - GAP)) / 2;
		RenderedTextBlock title = label( this, msg( "raid_config_title" ), 9, TITLE_COLOR, PAD, PAD, usable );
		title.setPos( (w - title.width()) / 2f, PAD );
		hint = label( this, msg( "raid_config_hint", 0, popCap ), 6, WHITE, PAD, title.bottom() + 3, usable );
		fieldTop = (int)Math.ceil( hint.bottom() ) + 4;
		RenderedTextBlock stockTitle = label( this, msg( Game.platform.isDesktop()
				? "raid_config_reserve" : "raid_config_reserve_touch" ), 7, TITLE_COLOR,
				PAD, fieldTop + 2 * pitch + 5, usable );
		stockTop = (int)Math.ceil( stockTitle.bottom() ) + 3;
		int footer = h - PAD - 21;
		stockHeight = Math.max( 12, footer - stockTop - PAD );
		inventory.scrollLocked = true;
		add( inventory );
		int buttonW = (usable - 2 * GAP) / 3;
		confirm = new RedButton( msg( "raid_config_confirm" ), 7 ) {
			@Override protected void onClick() {
				List<HomeData.TroopUnit> units = roster.selected();
				if (units.isEmpty()) return;
				hide();
				onConfirm.accept( units, potionLoadout.clone() );
			}
		};
		confirm.setRect( PAD, footer, buttonW, 21 );
		add( confirm );
		potions = new RedButton( "", 6 ) {
			@Override protected void onClick(){
				WndRaidConfig.this.parent.add( WndBattlePotions.configure( potionLoadout, WndRaidConfig.this::refreshPotionLabel ) );
			}
		};
		potions.setRect( PAD + buttonW + GAP, footer, buttonW, 21 );
		add( potions );
		refreshPotionLabel();
		RedButton cancel = new RedButton( msg( "raid_cancel" ), 7 ) {
			@Override protected void onClick() { onBackPressed(); }
		};
		cancel.setRect( PAD + 2 * (buttonW + GAP), footer, usable - 2 * (buttonW + GAP), 21 );
		add( cancel );
		this.onCancel = onCancel;
		refresh();
		// One hit area owns both the tap and drag paths. The clipped pane still handles mouse wheel events.
		add( new PointerArea( PAD, fieldTop, usable, stockTop + stockHeight - fieldTop ) {
			@Override protected void onPointerDown( PointerEvent event ) {
				if (pressed == null && event == curEvent) beginGesture( event );
			}
			@Override protected void onDrag( PointerEvent event ) { moveGesture( event ); }
			@Override protected void onPointerUp( PointerEvent event ) {
				if (event == pressed) finishGesture( event );
			}
		} );
	}

	private void refreshPotionLabel(){
		potions.text( msg( "battle_potion_loadout", WndBattlePotions.total( potionLoadout ), HomePotionBrewing.carryLimit() ) );
	}

	private final Runnable onCancel;

	@Override public void onBackPressed() {
		hide();
		if (onCancel != null) onCancel.run();
	}

	@Override public synchronized void update() {
		super.update();
		if (pressed != null && !scrolling && ghost == null && !Game.platform.isDesktop()){
			held += Game.elapsed;
			if (held >= HOLD_SECONDS) beginDrag( last );
		}
	}

	private void refresh() {
		float scrollY = stock.camera.scroll.y;
		if (fieldItems != null){ remove( fieldItems ); fieldItems.destroy(); }
		if (stockItems != null){ stock.remove( stockItems ); stockItems.destroy(); }
		fieldItems = new Group();
		stockItems = new Group();
		add( fieldItems );
		stock.add( stockItems );
		List<HomeData.TroopUnit> selected = roster.selected();
		for (int i = 0; i < RaidRoster.SLOT_COUNT; i++){
			List<HomeData.TroopUnit> units = roster.slot( i );
			paintCell( fieldItems, gridX + i % COLS * pitch, fieldTop + i / COLS * pitch,
					units.isEmpty() ? null : units.get( 0 ).troop, units );
		}
		entries.clear();
		for (HomeTroop troop : visibleTroops){
			List<HomeData.TroopUnit> reserve = roster.reserve( troop, selected );
			if (reserve.isEmpty()) entries.add( new StockCell( troop, reserve ) );
			for (int i = 0; i < reserve.size(); i += RaidRoster.STACK_LIMIT){
				entries.add( new StockCell( troop, reserve.subList( i, Math.min( i + RaidRoster.STACK_LIMIT, reserve.size() ) ) ) );
			}
		}
		int paneW = width - 2 * PAD;
		int x = gridX - PAD;
		for (int i = 0; i < entries.size(); i++){
			StockCell entry = entries.get( i );
			paintCell( stockItems, x + i % COLS * pitch, i / COLS * pitch, entry.troop, entry.units );
		}
		stock.setSize( paneW, Math.max( 1, (entries.size() + COLS - 1) / COLS * pitch ) );
		inventory.setRect( PAD, stockTop, paneW, stockHeight );
		inventory.scrollTo( 0, scrollY );
		hint.text( msg( "raid_config_hint", RaidRoster.population( selected ), popCap ) );
		confirm.enable( !selected.isEmpty() );
	}

	private void paintCell( Group layer, int x, int y, HomeTroop troop, List<HomeData.TroopUnit> units ) {
		ColorBlock box = new ColorBlock( cell, cell, units.isEmpty() ? 0xFF302821 : 0xFF55402C );
		box.x = x;
		box.y = y;
		layer.add( box );
		if (troop == null) return;
		Image icon = icon( troop );
		icon.x = x + (cell - icon.width()) / 2;
		icon.y = y + (cell - icon.height()) / 2;
		if (units.isEmpty()) icon.alpha( 0.40f );
		layer.add( icon );
		int sum = 0;
		for (HomeData.TroopUnit unit : units) sum += unit.level;
		if (sum > 0) label( layer, msg( "raid_config_level_sum", sum ), 5, TITLE_COLOR, x + 1, y + 1, cell - 2 );
		RenderedTextBlock count = label( layer, Integer.toString( units.size() ), 6, WHITE, x, y, cell );
		count.setPos( x + cell - count.width() - 1, y + cell - count.height() - 1 );
	}

	private Image icon( HomeTroop troop ) {
		HomeUnitArt art = HomeUnitArt.forTroop( troop );
		Image image = new Image( art.texture );
		image.frame( art.film().get( art.idle[0] ) );
		image.scale.set( (cell - 5f) / Math.max( image.width(), image.height() ) );
		return image;
	}

	private void beginGesture( PointerEvent event ) {
		pressed = event;
		origin = last = position( event );
		held = 0;
		scrolling = false;
		sourceSlot = cellAt( origin.x, origin.y - fieldTop, RaidRoster.SLOT_COUNT );
		if (inInventory( origin )){
			int index = cellAt( origin.x, origin.y - stockTop + stock.camera.scroll.y, entries.size() );
			if (index >= 0) sourceStock = entries.get( index );
		}
	}

	private void moveGesture( PointerEvent event ) {
		if (pressed != event) return;
		PointF pos = position( event );
		if (!scrolling && ghost == null && PointF.distance( pos, origin ) > MOVE_THRESHOLD){
			if (Game.platform.isDesktop()) beginDrag( pos );
			scrolling = ghost == null;
		}
		if (scrolling && inInventory( origin )) inventory.scrollTo( 0, stock.camera.scroll.y + last.y - pos.y );
		if (ghost != null) moveGhost( pos );
		last = pos;
	}

	private void beginDrag( PointF pos ) {
		List<HomeData.TroopUnit> units = sourceSlot >= 0 ? roster.slot( sourceSlot )
				: sourceStock == null ? null : sourceStock.units;
		if (units == null || units.isEmpty()) return;
		ghost = icon( units.get( 0 ).troop );
		ghost.alpha( 0.8f );
		add( ghost );
		moveGhost( pos );
	}

	private void moveGhost( PointF pos ) {
		ghost.x = pos.x - ghost.width() / 2;
		ghost.y = pos.y - ghost.height() / 2;
	}

	private void finishGesture( PointerEvent event ) {
		PointF end = position( event );
		boolean changed = false;
		if (event.type != PointerEvent.Type.CANCEL && !scrolling){
			if (ghost != null){
				int target = cellAt( end.x, end.y - fieldTop, RaidRoster.SLOT_COUNT );
				if (sourceStock != null && target >= 0) changed = roster.add( sourceStock.units, target );
				else if (sourceSlot >= 0 && inInventory( end )){
					roster.remove( sourceSlot, true );
					changed = true;
				}
			} else if (PointF.distance( end, origin ) <= MOVE_THRESHOLD){
				if (sourceStock != null) changed = roster.addOne( sourceStock.units );
				else if (sourceSlot >= 0 && !roster.slot( sourceSlot ).isEmpty()){
					roster.remove( sourceSlot, false );
					changed = true;
				}
			}
		}
		if (ghost != null){ remove( ghost ); ghost.destroy(); ghost = null; }
		pressed = null;
		sourceSlot = -1;
		sourceStock = null;
		if (changed) refresh();
	}

	private boolean inInventory( PointF p ) {
		return p.x >= PAD && p.x < width - PAD && p.y >= stockTop && p.y < stockTop + stockHeight;
	}

	private int cellAt( float x, float y, int size ) {
		float dx = x - gridX;
		if (dx < 0 || y < 0 || dx >= COLS * pitch || dx % pitch >= cell || y % pitch >= cell) return -1;
		int index = (int)(y / pitch) * COLS + (int)(dx / pitch);
		return index < size ? index : -1;
	}

	private PointF position( PointerEvent event ) {
		return camera().screenToCamera( (int)event.current.x, (int)event.current.y );
	}

	private static final class StockCell {
		final HomeTroop troop;
		final List<HomeData.TroopUnit> units;

		StockCell( HomeTroop troop, List<HomeData.TroopUnit> units ) {
			this.troop = troop;
			this.units = units;
		}
	}
}
