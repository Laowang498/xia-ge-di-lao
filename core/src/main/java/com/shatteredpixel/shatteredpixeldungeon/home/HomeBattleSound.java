package com.shatteredpixel.shatteredpixeldungeon.home;

import com.watabou.noosa.Camera;
import com.watabou.noosa.audio.Sample;

import java.util.HashMap;
import java.util.Map;

public final class HomeBattleSound {
	private final Map<String, Long> lastPlayed = new HashMap<>();

	public void play( String sound, float x, float y, float volume, float pitch ){
		Camera camera = Camera.main;
		if (camera == null) return;
		float outsideX = Math.max( 0f, Math.max( camera.scroll.x - x, x - camera.scroll.x - camera.width ) );
		float outsideY = Math.max( 0f, Math.max( camera.scroll.y - y, y - camera.scroll.y - camera.height ) );
		float distance = (float)Math.hypot( outsideX, outsideY );
		float viewGain = Math.max( 0.25f, Math.min( 1f, (float)Math.sqrt( camera.width * camera.height ) / 320f ) );
		float gain = viewGain * Math.max( 0f, 1f - distance / 128f );
		if (gain <= 0f) return;
		long now = System.nanoTime();
		Long previous = lastPlayed.get( sound );
		if (previous != null && now - previous < 80_000_000L) return;
		lastPlayed.put( sound, now );
		Sample.INSTANCE.play( sound, volume * gain, pitch );
	}
}
