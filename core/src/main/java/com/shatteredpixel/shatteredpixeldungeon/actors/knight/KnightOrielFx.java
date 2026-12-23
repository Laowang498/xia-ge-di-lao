package com.shatteredpixel.shatteredpixeldungeon.actors.knight;

import com.badlogic.gdx.Gdx;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Talent;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.HeroSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

/** Optional cosmetic layers. The original caller still owns all timing of gameplay callbacks. */
public final class KnightOrielFx extends MovieClip {
	private final CharSprite anchor;
	private final boolean guard;

	public static boolean enabled(CharSprite sprite) {
		return sprite instanceof HeroSprite && ((HeroSprite)sprite).isKnightModel()
				&& HeroSkin.isKnightOriel();
	}

	public static SmartTexture art(String name) {
		String path = "effects/skins/knight_oriel/" + name + ".png";
		return Gdx.files != null && Gdx.files.internal(path).exists() ? TextureCache.get(path) : null;
	}

	private KnightOrielFx(SmartTexture tex, int w, int h, int frames, int fps,
			CharSprite anchor, boolean guard) {
		super(tex);
		this.anchor = anchor;
		this.guard = guard;
		origin.set(w / 2f, h / 2f);
		TextureFilm film = new TextureFilm(tex, w, h);
		com.watabou.utils.RectF[] strip = new com.watabou.utils.RectF[frames];
		for (int i = 0; i < frames; i++) strip[i] = film.get(i);
		play(new Animation(fps, false).frames(strip));
		if (anchor != null) follow();
	}

	private void follow() {
		PointF p = guard ? anchor.center() : ((HeroSprite)anchor).auraCenter();
		scale.set(anchor.scale.x);
		flipHorizontal = guard && anchor.flipHorizontal;
		float forward = flipHorizontal ? -1 : 1;
		x = p.x - width / 2f + (guard ? 16f * forward * scale.x : 0f);
		y = p.y - height / 2f;
		visible = anchor.visible;
	}

	@Override
	public void update() {
		if (anchor != null) {
			if (anchor.parent != parent || (anchor.ch == null || !anchor.ch.isAlive()) || !enabled(anchor)) {
				killAndErase();
				return;
			}
			follow();
		}
		super.update();
		if (finished) killAndErase();
	}

	@Override
	protected synchronized void updateAnimation() {
		if (guard && !finished && SPDSettings.snowfieldAnimSpeed()) frameTimer += Game.elapsed;
		super.updateAnimation();
	}

	public static boolean spiritFlare(CharSprite sprite) {
		SmartTexture tex = enabled(sprite) && sprite.parent != null ? art("spirit_flare") : null;
		if (tex == null) return false;
		sprite.parent.add(new KnightOrielFx(tex, 56, 56, 12, 24, sprite, false));
		return true;
	}

	public static void guard(Hero hero) {
		if (!hero.hasTalent(Talent.K_SHIELD) || !enabled(hero.sprite) || hero.sprite.parent == null) return;
		SmartTexture tex = art("guard");
		if (tex != null) hero.sprite.parent.add(new KnightOrielFx(tex, 38, 38, 6, 14, hero.sprite, true));
	}

	public static boolean chargeDust(CharSprite sprite, int cell) {
		SmartTexture tex = enabled(sprite) && sprite.parent != null ? art("dust") : null;
		if (tex == null) return false;
		PointF p = DungeonTilemap.raisedTileCenterToWorld(cell);
		puff(sprite.parent, tex, p.x, p.y + 5);
		return true;
	}

	/** Spawn while the original Pushing owns movement; each dust puff stays where it was emitted. */
	public static boolean chargeTrail(CharSprite sprite) {
		SmartTexture tex = enabled(sprite) && sprite.parent != null ? art("dust") : null;
		if (tex == null) return false;
		sprite.parent.add(new com.watabou.noosa.Gizmo() {
			private float timer = 0f;
			private int count = 0;
			@Override
			public void update() {
				if (parent != sprite.parent || !enabled(sprite)) { killAndErase(); return; }
				timer += Game.elapsed;
				if (timer >= 0.15f) { killAndErase(); return; }
				if ((int)(timer / .03f) >= count) {
					count++;
					PointF p = sprite.center();
					puff(parent, tex, p.x - (sprite.flipHorizontal ? -7 : 7),
							p.y + sprite.height() / 2f - 4);
				}
			}
		});
		return true;
	}

	private static void puff(Group group, SmartTexture tex, float x, float y) {
		KnightOrielFx fx = new KnightOrielFx(tex, 30, 20, 8, 26, null, false);
		fx.x = x - 15; fx.y = y - 10;
		group.add(fx); // Do not insert ahead of the group iterator while a dash is updating.
	}
}

