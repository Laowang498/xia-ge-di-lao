/*
 * 骑士装甲主动技的持续光环表现：
 *  - 圣骑士之英灵：金色光晕包裹自身；
 *  - 圣光之盾：炫彩（色相循环）的圆形护盾光晕包裹自身。
 * 纯视觉，跟随英雄精灵，随 Buff 附着/移除创建/销毁。
 */

package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class KnightAuraFx extends Group {

	private static final int RING_SIZE = 48;
	private static SmartTexture ringTexture;

	private final CharSprite target;
	private final Halo outer;
	private final Halo inner;
	private final boolean rainbow;
	private Image ring;
	private Image orielRing;
	private Image[] stars;
	private float time = 0f;

	public static KnightAuraFx attach( CharSprite sprite, boolean rainbow ) {
		if (sprite == null || sprite.parent == null) return null;
		KnightAuraFx fx = new KnightAuraFx( sprite, rainbow );
		sprite.parent.addToBack( fx );
		return fx;
	}

	private KnightAuraFx( CharSprite sprite, boolean rainbow ) {
		super();
		this.target = sprite;
		this.rainbow = rainbow;

		float r = baseRadius();
		outer = new Halo( r, rainbow ? 0xFFFFFF : 0xFFE24A, rainbow ? 0.45f : 0.40f );
		outer.am = rainbow ? 0.16f : 0.22f;
		add( outer );

		inner = new Halo( Math.max( 6f, r - 4f ), rainbow ? 0xFFFFFF : 0xFFF2A8, 0.32f );
		inner.am = 0.10f;
		add( inner );

		if (rainbow) {
			ring = new Image( ringTexture() );
			ring.origin.set( RING_SIZE / 2f, RING_SIZE / 2f );
			add( ring );
		}
	}

	private float baseRadius() {
		if (target instanceof HeroSprite) {
			return ((HeroSprite) target).auraRadius();
		}
		float s = Math.max( 0.5f, target.scale.x );
		return (float) Math.sqrt( target.width() * (float) target.width()
				+ target.height() * (float) target.height() ) / 2f * s + 6f;
	}

	/** 骑士美术本体偏左下（右侧是长剑），光环必须跟身体中心而不是整帧中心。 */
	private PointF auraCenter() {
		if (target instanceof HeroSprite) {
			return ((HeroSprite) target).auraCenter();
		}
		return target.center();
	}

	@Override
	public void update() {
		super.update();

		if (target.parent == null) {
			killAndErase();
			return;
		}
		if (!target.visible) {
			visible = false;
			return;
		}
		visible = true;

		time += Game.elapsed;
		PointF c = auraCenter();
		outer.point( c.x, c.y );
		inner.point( c.x, c.y );

		float r = baseRadius();
		outer.radius( r );
		inner.radius( Math.max( 5f, r - 4f ) );

		float pulse = 0.86f + 0.14f * (float) Math.sin( time * 3.2f );
		outer.alpha( (rainbow ? 0.45f : 0.42f) * pulse );
		inner.alpha( 0.26f * pulse );

		if (rainbow) {
			float hue = (time * 0.16f) % 1f;
			outer.hardlight( hsv( hue ) );
			inner.hardlight( hsv( (hue + 0.5f) % 1f ) );

			//炫彩圆环：跟随体型缩放、缓慢旋转、亮度轻微起伏
			boolean oriel = KnightOrielFx.enabled(target);
			updateOrielRing(c, r, oriel);
			if (ring != null) {
				ring.visible = orielRing == null || !oriel;
				float k = r / 22f;
				ring.scale.set( k, k );
				ring.x = c.x - RING_SIZE / 2f;
				ring.y = c.y - RING_SIZE / 2f;
				ring.angle = time * 14f;
				ring.alpha( 0.68f + 0.16f * (float) Math.sin( time * 2.4f ) );
			}
		}
	}

	private void updateOrielRing(PointF c, float r, boolean show) {
		if (orielRing == null && show) {
			SmartTexture tex = KnightOrielFx.art("holy"), star = KnightOrielFx.art("star");
			if (tex == null || star == null) return;
			orielRing = new Image(tex);
			orielRing.origin.set(24, 24);
			add(orielRing);
			stars = new Image[4];
			for (int i = 0; i < stars.length; i++) {
				stars[i] = new Image(star);
				stars[i].origin.set(4.5f, 4.5f);
				add(stars[i]);
			}
		}
		if (orielRing == null) return;
		orielRing.visible = show;
		orielRing.x = c.x - 24;
		orielRing.y = c.y - 24;
		orielRing.scale.set(r / 22f);
		orielRing.angle = time * 14f;
		for (int i = 0; i < stars.length; i++) {
			Image star = stars[i];
			star.visible = show;
			float a = (float)Math.toRadians(orielRing.angle + i * 90f);
			star.x = c.x + r * 24f/19f * (float)Math.cos(a) - 4.5f;
			star.y = c.y + r * 24f/19f * (float)Math.sin(a) - 4.5f;
			star.scale.set(r / 19f);
		}
	}

	/** 一次性生成 48×48 的彩虹圆环纹理（按角度取色相，环形半透明）。 */
	private static SmartTexture ringTexture() {
		if (ringTexture != null) return ringTexture;

		Pixmap pixmap = new Pixmap( RING_SIZE, RING_SIZE, Pixmap.Format.RGBA8888 );
		float cx = RING_SIZE / 2f, cy = RING_SIZE / 2f;
		for (int y = 0; y < RING_SIZE; y++) {
			for (int x = 0; x < RING_SIZE; x++) {
				float dx = x + 0.5f - cx;
				float dy = y + 0.5f - cy;
				float rr = (float) Math.sqrt( dx * dx + dy * dy );
				if (rr < 17.5f || rr > 22.5f) continue;

				float band = 1f - Math.abs( rr - 20f ) / 2.5f;
				float hue = (float) (Math.atan2( dy, dx ) / (Math.PI * 2) + 0.5f);
				int alpha = Math.round( 255 * (0.30f + 0.55f * band) );
				pixmap.setColor( (hsv( hue ) << 8) | alpha );
				pixmap.drawPixel( x, y );
			}
		}
		ringTexture = new SmartTexture( pixmap );
		return ringTexture;
	}

	/** HSV → 0xRRGGBB（s=0.8, v=1），用于炫彩护盾的色相循环。 */
	private static int hsv( float h ) {
		float hh = (h % 1f) * 6f;
		int i = (int) Math.floor( hh );
		float f = hh - i;
		float s = 0.8f, v = 1f;
		float p = v * (1f - s);
		float q = v * (1f - s * f);
		float t = v * (1f - s * (1f - f));
		float r, g, b;
		switch (i % 6) {
			case 0: r = v; g = t; b = p; break;
			case 1: r = q; g = v; b = p; break;
			case 2: r = p; g = v; b = t; break;
			case 3: r = p; g = q; b = v; break;
			case 4: r = t; g = p; b = v; break;
			default: r = v; g = p; b = q; break;
		}
		return ((int) (r * 255) << 16) | ((int) (g * 255) << 8) | (int) (b * 255);
	}
}
