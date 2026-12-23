package com.shatteredpixel.shatteredpixeldungeon.home;

import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.HomeScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSpriteSheet;

public enum HomeBattlePotion {
	FROST( "frost", 2, 1, 130, 15, 1f, ItemSpriteSheet.POTION_AZURE, 0x81DBFF ),
	HEALING( "healing", 2, 1, 80, 20, 1f, ItemSpriteSheet.POTION_CRIMSON, 0x80EF99 ),
	SIGHT( "sight", 2, 2, 60, 15, 1f, ItemSpriteSheet.POTION_SILVER, 0xFFDD85 ),
	DISRUPTION( "disruption", 3, 3, 165, 60, 1.5f, ItemSpriteSheet.POTION_TURQUOISE, 0xF6DB63 );

	public final String key;
	public final int campLevel, roomLevel, energy, icon, color;
	public final long durationMs;
	public final float fallSeconds;

	// Potion upgrades can supply level-specific costs and effects here when that system is added.
	HomeBattlePotion( String key, int campLevel, int roomLevel, int energy, int minutes,
			float fallSeconds, int icon, int color ){
		this.key = key;
		this.campLevel = campLevel;
		this.roomLevel = roomLevel;
		this.energy = energy;
		this.durationMs = minutes * 60_000L;
		this.fallSeconds = fallSeconds;
		this.icon = icon;
		this.color = color;
	}

	public String title(){ return Messages.get( HomeScene.class, "battle_potion_" + key ); }

	public int brewCost( boolean researched ){ return researched ? (energy * 95 + 99) / 100 : energy; }

	public long brewDuration( boolean researched ){ return researched ? durationMs * 9 / 10 : durationMs; }

	public static HomeBattlePotion byKey( String key ){
		for (HomeBattlePotion potion : values()) if (potion.key.equals( key )) return potion;
		return null;
	}

	public boolean covers( int dx, int dy ){
		if (this == SIGHT) return dx * dx + dy * dy <= 4;
		if (this == DISRUPTION) return dx == 0 && dy == 0;
		return Math.abs( dx ) <= 1 && Math.abs( dy ) <= 1;
	}
}
