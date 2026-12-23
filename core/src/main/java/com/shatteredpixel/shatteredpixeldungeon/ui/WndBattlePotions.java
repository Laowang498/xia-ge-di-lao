package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeBattlePotion;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeBuilding;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomePotionBrewing;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite;

import java.util.List;
import java.util.function.Consumer;

import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.label;
import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.msg;

public final class WndBattlePotions extends Window {
	private static final HomeBattlePotion[] POTIONS = HomeBattlePotion.values();
	private final RenderedTextBlock heading, queue;
	private final RenderedTextBlock[] counts = new RenderedTextBlock[POTIONS.length];
	private final RedButton[] actions = new RedButton[POTIONS.length];
	private final RedButton[] minus = new RedButton[POTIONS.length];
	private final HomeBuilding room;
	private final int[] loadout;
	private final Runnable onClose;
	private final Runnable onChange;
	private final Consumer<HomeBattlePotion> onAim;

	public static WndBattlePotions brew( HomeBuilding room, Runnable details, Runnable refresh ){
		return new WndBattlePotions( room, null, details, refresh, null, null );
	}

	public static WndBattlePotions configure( int[] loadout, Runnable refresh ){
		return new WndBattlePotions( null, loadout, null, refresh, null, null );
	}

	public static WndBattlePotions bag( int[] loadout, Consumer<HomeBattlePotion> aim, Runnable close ){
		return new WndBattlePotions( null, loadout, null, null, aim, close );
	}

	private WndBattlePotions( HomeBuilding room, int[] loadout, Runnable details, Runnable onChange,
			Consumer<HomeBattlePotion> onAim, Runnable onClose ){
		this.room = room;
		this.loadout = loadout;
		this.onAim = onAim;
		this.onClose = onClose;
		this.onChange = onChange;
		int w = Math.min( 178, WndRaidHistory.availableWidth() );
		int row = Math.min( 29, Math.max( 20, (WndRaidHistory.availableHeight() - 69) / POTIONS.length ) );
		int y = 17;
		heading = label( this, "", 8, TITLE_COLOR, 2, 2, w - 4 );
		for (HomeBattlePotion potion : POTIONS){
			int i = potion.ordinal();
			ItemSprite icon = new ItemSprite( potion.icon );
			icon.x = 2;
			icon.y = y + 1;
			add( icon );
			RedButton info = new RedButton( potion.title(), 6 ) {
				@Override protected void onClick(){
					if (onAim != null && loadout[i] > 0) act( potion );
					else {
						String description = msg( "battle_potion_" + potion.key + "_desc" );
						if (room != null){
							long now = System.currentTimeMillis();
							HomePotionBrewing brewing = HomeData.battlePotions();
							long seconds = brewing.brewDuration( potion, now ) / 1000;
							description = msg( "battle_potion_recipe", brewing.brewCost( potion, now ),
									seconds / 60, seconds % 60 ) + "\n\n" + description;
						}
						WndBattlePotions.this.parent.add( new com.shatteredpixel.shatteredpixeldungeon.windows.WndMessage( description ) );
					}
				}
			};
			int controls = room != null ? 38 : onAim != null ? 27 : 36;
			info.setRect( 19, y, w - 21 - controls, row - 4 );
			add( info );
			counts[i] = label( this, "", 6, WHITE, w - controls, y + 1, controls );
			actions[i] = new RedButton( room != null ? msg( "battle_potion_brew" ) : onAim != null ? msg( "select" ) : "+", 6 ) {
				@Override protected void onClick(){ act( potion ); }
			};
			actions[i].setRect( w - (room != null ? 30 : 17), y + 9, room != null ? 29 : 16, row - 10 );
			add( actions[i] );
			if (room == null && onAim == null){
				minus[i] = new RedButton( "-", 7 ) {
					@Override protected void onClick(){
						if (loadout[i] > 0) loadout[i]--;
						refresh();
						onChange.run();
					}
				};
				minus[i].setRect( w - 34, y + 9, 16, row - 10 );
				add( minus[i] );
			}
			y += row;
		}
		queue = room == null ? null : label( this, "", 6, WHITE, 2, y, w - 4 );
		if (room != null) y += 32;
		RedButton close = new RedButton( msg( "raid_cancel" ), 7 ) {
			@Override protected void onClick(){ hide(); }
		};
		close.setRect( 1, y, details == null ? w - 2 : (w - 3) / 2, 20 );
		add( close );
		if (details != null){
			RedButton building = new RedButton( msg( "battle_potion_building" ), 7 ) {
				@Override protected void onClick(){ hide(); details.run(); }
			};
			building.setRect( close.right() + 1, y, w - close.right() - 2, 20 );
			add( building );
		}
		resize( w, y + 21 );
		refresh();
	}

	private void act( HomeBattlePotion potion ){
		if (room != null){
			HomeData.battlePotions().enqueue( room, potion, System.currentTimeMillis() );
			onChange.run();
		} else if (onAim != null){
			if (loadout[potion.ordinal()] <= 0) return;
			hide();
			onAim.accept( potion );
			return;
		} else if (total( loadout ) < HomePotionBrewing.carryLimit()
				&& loadout[potion.ordinal()] < HomeData.battlePotions().stock( potion )){
			loadout[potion.ordinal()]++;
			onChange.run();
		}
		refresh();
	}

	public static int total( int[] counts ){
		int total = 0;
		for (int count : counts) total += count;
		return total;
	}

	private void refresh(){
		HomePotionBrewing brewing = HomeData.battlePotions();
		heading.text( room != null ? msg( "b_battle_potion_room" ) : onAim != null
				? msg( "battle_potion_bag" ) : msg( "battle_potion_loadout", total( loadout ), HomePotionBrewing.carryLimit() ) );
		for (HomeBattlePotion potion : POTIONS){
			int i = potion.ordinal();
			if (room != null){
				counts[i].text( brewing.stock( potion ) + " / " + brewing.brewCost( potion, System.currentTimeMillis() ) );
				actions[i].enable( brewing.canBrew( room, potion ) );
			} else if (onAim != null){
				counts[i].text( Integer.toString( loadout[i] ) );
				actions[i].enable( loadout[i] > 0 );
			} else {
				counts[i].text( loadout[i] + " / " + brewing.stock( potion ) );
				actions[i].enable( loadout[i] < brewing.stock( potion ) && total( loadout ) < HomePotionBrewing.carryLimit() );
				minus[i].enable( loadout[i] > 0 );
			}
		}
		if (queue != null){
			List<HomePotionBrewing.Order> orders = brewing.orders();
			long now = System.currentTimeMillis();
			StringBuilder timers = new StringBuilder();
			for (HomePotionBrewing.Order order : orders){
				if (order.completesAt() == 0) continue;
				long seconds = Math.max( 0, (order.completesAt() - now + 999) / 1000 );
				if (timers.length() > 0) timers.append( "  " );
				timers.append( order.potion.title() ).append( ' ' ).append( seconds / 60 ).append( ':' );
				if (seconds % 60 < 10) timers.append( '0' );
				timers.append( seconds % 60 );
			}
			queue.text( msg( "battle_potion_queue", orders.size(), HomePotionBrewing.capacity( room.level ),
					HomePotionBrewing.lines( room.level ) ) + "\n" + timers );
		}
	}

	@Override public synchronized void update(){
		super.update();
		if (room != null) refresh();
	}

	@Override public void hide(){
		super.hide();
		if (onClose != null) onClose.run();
	}
}
