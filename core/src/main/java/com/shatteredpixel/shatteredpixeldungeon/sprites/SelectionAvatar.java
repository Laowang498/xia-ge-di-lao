package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroClass;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.HeroSkin;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Image;

import java.io.DataInputStream;
import java.io.IOException;
import java.util.Locale;

/** Selection cards use the whole illustration, independent of the small HUD crop. */
public final class SelectionAvatar extends Image {

	private static final int MAX_EDGE = 1024;
	private static final int MAX_FILE = 5 * 1024 * 1024;
	private Pixmap owned;

	public SelectionAvatar(HeroClass hero) {
		HeroSkin skin = HeroSkin.equippedFor(hero);
		// A missing skin portrait falls back to its actual sprite, not a different costume.
		String id = skin == null ? hero.name().toLowerCase(Locale.ROOT) : skin.id;
		if (loadPortrait(Gdx.files.internal("sprites/selection/" + id + ".png"))) return;
		if (skin != null && fromAtlas(hero, skin)) return;
		if (!fromAtlas(hero, null)) copy(HeroSprite.avatar(hero, 0));
	}

	/** Only standalone, bounded PNGs. Check IHDR before allocating a native Pixmap. */
	private boolean loadPortrait(FileHandle file) {
		if (!file.exists() || file.length() > MAX_FILE) return false;
		Pixmap pix = null;
		try {
			try (DataInputStream in = new DataInputStream(file.read())) {
				if (in.readLong() != 0x89504e470d0a1a0aL || in.readInt() != 13 || in.readInt() != 0x49484452)
					return false;
				int w = in.readInt(), h = in.readInt();
				if (w < 1 || h < 1 || w > MAX_EDGE || h > MAX_EDGE) return false;
			}
			pix = new Pixmap(file);
			texture(pix);
			if (!trim(0, 0, texture.width, texture.height)) return false;
			owned = pix;
			return true;
		} catch (IOException | RuntimeException badPortrait) {
			return false;
		} finally {
			if (pix != null && pix != owned) {
				if (TextureCache.contains(pix)) TextureCache.remove(pix);
				else pix.dispose();
			}
		}
	}

	private boolean fromAtlas(HeroClass hero, HeroSkin skin) {
		String sheet = skin == null ? hero.spritesheet() : skin.sheet;
		if (!Gdx.files.internal(sheet).exists()) return false;
		texture(sheet);
		if (skin != null && skin.basicCell > 0) {
			return trim(0, 0, skin.basicCell, skin.basicCell);
		}
		if (skin != null && skin.isHd()) {
			int size = skin.frameSize, cols = skin.cols;
			int index = skin.shopPreviewFrame;
			return cols > 0 && trim(index % cols * size, index / cols * size, size, size);
		}
		switch (hero) {
			case KNIGHT:
			case ENGINEER:
				// First idle cell; use the complete cell incl. shoulder, tool and cape.
				return trim(21, 0, HeroSprite.KNIGHT_FRAME_WIDTH, HeroSprite.KNIGHT_FRAME_HEIGHT);
			case JIANXIAN:
				return trim(0, 0, HeroSprite.JIANXIAN_FRAME_WIDTH, HeroSprite.JIANXIAN_FRAME_HEIGHT);
			default:
				int cell = hero == HeroClass.ELEMENTAL_ELF ? HeroSprite.ELF_FRAME_WIDTH : 12;
				return trim(0, 90, cell, 15) || trim(0, 0, cell, 15);
		}
	}

	private boolean trim(int x, int y, int w, int h) {
		if (x < 0 || y < 0 || w < 1 || h < 1 || x+w > texture.width || y+h > texture.height) return false;
		int[] box = SpriteFit.artBounds(texture, x, y, w, h);
		if (box == null) return false;
		frame(box[0], box[1], box[2] - box[0] + 1, box[3] - box[1] + 1);
		return true;
	}

	/** Always fit from the source UV dimensions, including after relayout. */
	public void fit(float w, float h) {
		if (width <= 0 || height <= 0 || w <= 0 || h <= 0) return;
		scale.set(Math.min(3f, Math.min(w / width, h / height)));
	}

	@Override
	public void destroy() {
		super.destroy();
		// Only this card's private texture is disposable; sprite atlases belong to the game.
		if (owned != null) {
			TextureCache.remove(owned);
			owned = null;
		}
	}
}
