package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.home.HomeData;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeFlySplit;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeStatus;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeTroop;
import com.shatteredpixel.shatteredpixeldungeon.home.HomeUnitArt;
import com.watabou.noosa.ColorBlock;
import com.watabou.noosa.Image;
import com.watabou.noosa.ui.Component;

import java.util.function.DoubleSupplier;
import java.util.function.IntSupplier;

import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.label;
import static com.shatteredpixel.shatteredpixeldungeon.ui.WndRaidHistory.msg;

/** Live unit information for the home map and for either side of a raid. */
public final class WndHomeUnitInfo extends Window {

	private static final int MARGIN = 5;
	private static final int CHIP_WIDTH = 22;
	private static final int CHIP_HEIGHT = 12;
	private static final HomeStatus.Type[] TYPES = HomeStatus.Type.values();

	private final HomeStatus status;
	private final DoubleSupplier health, maxHealth;
	private final IntSupplier shield, ammo;
	private final IntSupplier temporaryHealth;
	private final RenderedTextBlock temporaryHealthText;
	private int shownTemporaryHealth = -1;
	private final int ammoMax;
	private final RenderedTextBlock ammoText;
	private int shownAmmo = -1;
	private final Component body = new Component();
	private final RenderedTextBlock hpText, shieldText, empty;
	private final ColorBlock fill;
	private final Image[] icons = new Image[TYPES.length];
	private final RenderedTextBlock[] times = new RenderedTextBlock[TYPES.length];
	private final int textWidth, columns;
	private final float effectY;
	private final Runnable onClose;
	private int shownHealth = -1, shownMax = -1, shownShield = -1;
	private final int[] shownSeconds = new int[TYPES.length];
	private boolean closed;

	public WndHomeUnitInfo( HomeTroop troop, int level, String side, HomeData.TroopUnit rosterUnit,
			DoubleSupplier health, DoubleSupplier maxHealth, IntSupplier shield, HomeStatus status, Runnable onClose ){
		this( troop, level, side, rosterUnit, health, maxHealth, shield, status,
				() -> troop.maxAmmo( level ), false, onClose );
	}

	public WndHomeUnitInfo( HomeTroop troop, int level, String side, HomeData.TroopUnit rosterUnit,
			DoubleSupplier health, DoubleSupplier maxHealth, IntSupplier shield, HomeStatus status,
			IntSupplier ammo, boolean flyCopy, Runnable onClose ){
		this( troop, level, side, rosterUnit, health, maxHealth, shield, status, ammo, flyCopy, null, onClose );
	}

	public WndHomeUnitInfo( HomeTroop troop, int level, String side, HomeData.TroopUnit rosterUnit,
			DoubleSupplier health, DoubleSupplier maxHealth, IntSupplier shield, HomeStatus status,
			IntSupplier ammo, boolean flyCopy, IntSupplier temporaryHealth, Runnable onClose ){
		this.status = status;
		this.health = health;
		this.maxHealth = maxHealth;
		this.shield = shield;
		this.ammo = ammo;
		this.temporaryHealth = temporaryHealth;
		this.ammoMax = troop.maxAmmo( level );
		this.onClose = onClose;

		int w = Math.min( 192, WndRaidHistory.availableWidth() );
		int innerW = w - MARGIN * 2;
		textWidth = innerW - 8;
		columns = Math.max( 1, textWidth / CHIP_WIDTH );

		HomeUnitArt art = HomeUnitArt.forTroop( troop );
		Image portrait = new Image( art.texture );
		portrait.frame( art.film().get( art.idle[0] ) );
		portrait.scale.set( 21f / Math.max( portrait.width, portrait.height ) );
		add( portrait );
		portrait.x = MARGIN;
		portrait.y = MARGIN;

		float top = label( this, msg( "unit_info_title", msg( "troop_" + troop.key ), level ),
				9, TITLE_COLOR, MARGIN + 25, MARGIN, innerW - 25 ).bottom() + 2;
		top = label( this, side, 7, 0xB4ADA4, MARGIN + 25, top, innerW - 25 ).bottom() + 5;
		top = Math.max( 30, top );

		hpText = label( body, "", 7, WHITE, 0, 0, textWidth );
		ColorBlock bg = new ColorBlock( textWidth, 5, 0xFF242526 );
		bg.y = 10;
		body.add( bg );
		fill = new ColorBlock( 1, 5, 0xFF65C66C );
		fill.y = bg.y;
		body.add( fill );

		effectY = 18;
		empty = label( body, msg( "unit_no_status" ), 6, 0xB4ADA4, 0, effectY, textWidth );
		for (int i = 0; i < TYPES.length; i++){
			icons[i] = new BuffIcon( TYPES[i].icon, false );
			body.add( icons[i] );
			times[i] = label( body, "", 6, WHITE, 0, effectY, CHIP_WIDTH - 8 );
		}

		float y = effectY + CHIP_HEIGHT * ((TYPES.length + columns - 1) / columns);
		shieldText = label( body, "", 7, 0x87C9FF, 0, y, textWidth );
		y += 11;
		temporaryHealthText = temporaryHealth == null ? null : label( body, "", 7, 0xEDD084, 0, y, textWidth );
		if (temporaryHealthText != null) y += 11;
		if (ammoMax > 0){
			ammoText = label( body, "", 7, WHITE, 0, y, textWidth );
			y += 11;
		} else {
			ammoText = null;
		}
		if (rosterUnit != null){
			String xp = level >= HomeData.MAX_TROOP_LEVEL ? msg( "unit_info_xp_max" )
					: msg( "unit_info_xp", rosterUnit.xp, HomeData.xpToNext( level ) );
			y = label( body, xp, 7, 0x7BE07B, 0, y, textWidth ).bottom() + 4;
		}
		int min = troop.effMinDamage( level ), max = troop.effMaxDamage( level );
		if (flyCopy){
			min = HomeFlySplit.attackDamage( min );
			max = HomeFlySplit.attackDamage( max );
		}
		y = label( body, msg( "unit_info_damage", min + "-" + max ),
				7, WHITE, 0, y, textWidth ).bottom() + 2;
		String attackSpeed = troop == HomeTroop.ARCHER
				? msg( "unit_info_atkspd_range", HomeTroop.ARCHER_INTERVAL_MIN, HomeTroop.ARCHER_INTERVAL_MAX )
				: msg( "unit_info_atkspd", Math.round( 10f / troop.attackInterval ) / 10f );
		y = label( body, attackSpeed, 7, WHITE, 0, y, textWidth ).bottom() + 2;
		y = label( body, msg( "unit_info_speed", Math.round( troop.effSpeedPx( level ) * 100f / 16 ) / 100f ),
				7, WHITE, 0, y, textWidth ).bottom() + 5;
		y = label( body, msg( flyCopy ? "troop_fly_copy_desc" : "troop_" + troop.key + "_desc" ),
				7, 0xD7CBB8, 0, y, textWidth ).bottom() + 3;
		body.setSize( innerW, y );

		int h = Math.min( WndRaidHistory.availableHeight(), (int)Math.ceil( top + y ) + 32 );
		resize( w, h );
		ScrollPane pane = new ScrollPane( body );
		add( pane );
		pane.setRect( MARGIN, top, innerW, Math.max( 1, h - 31 - top ) );
		RedButton close = new RedButton( msg( "info_close" ), 8 ){
			@Override protected void onClick(){ hide(); }
		};
		close.setRect( MARGIN, h - 26, innerW, 21 );
		add( close );
		refresh();
	}

	@Override
	public void update(){
		super.update();
		refresh();
	}

	private void refresh(){
		double max = Math.max( 1, maxHealth.getAsDouble() );
		double hp = Math.max( 0, health.getAsDouble() );
		int current = (int)Math.ceil( hp ), total = (int)Math.ceil( max );
		if (current != shownHealth || total != shownMax){
			shownHealth = current;
			shownMax = total;
			hpText.text( msg( "unit_hp_live", current, total ), textWidth );
		}
		fill.scale.x = (float)(textWidth * Math.min( 1, hp / max ));
		int amount = shield.getAsInt();
		if (amount != shownShield){
			shownShield = amount;
			shieldText.visible = amount > 0;
			if (amount > 0) shieldText.text( msg( "unit_shield_live", amount ), textWidth );
		}
		if (temporaryHealthText != null && shownTemporaryHealth != temporaryHealth.getAsInt()){
			shownTemporaryHealth = temporaryHealth.getAsInt();
			temporaryHealthText.text( msg( "unit_temporary_hp", shownTemporaryHealth ), textWidth );
		}
		if (ammoText != null && shownAmmo != ammo.getAsInt()){
			shownAmmo = ammo.getAsInt();
			ammoText.text( msg( "unit_info_spears", shownAmmo, ammoMax ), textWidth );
		}
		int slot = 0;
		for (int i = 0; i < TYPES.length; i++){
			int seconds = (int)Math.ceil( status.remaining( TYPES[i] ) );
			icons[i].visible = times[i].visible = seconds > 0;
			if (seconds == 0) continue;
			float x = (slot % columns) * CHIP_WIDTH;
			float y = effectY + (slot / columns) * CHIP_HEIGHT;
			icons[i].x = x;
			icons[i].y = y + 1;
			times[i].setPos( x + 8, y );
			if (shownSeconds[i] != seconds){
				shownSeconds[i] = seconds;
				times[i].text( msg( "unit_status_seconds", seconds ) );
			}
			slot++;
		}
		empty.visible = slot == 0;
	}

	@Override
	public void hide(){
		if (closed) return;
		closed = true;
		super.hide();
		if (onClose != null) onClose.run();
	}
}
