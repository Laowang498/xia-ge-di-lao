/*
 * 骑士·巨大化「压扁」踏地裂痕特效。
 *
 * 用户反馈修正：
 *  - 旧版把纹理左上角放在格中心，整片裂纹向右下偏移，看起来不在自身脚下；
 *  - 旧版固定 3×3 纹理再用 scale 放大，半径 2/3 时裂纹尺寸与伤害范围对不上。
 * 现改为按实际半径生成纹理（(2r+1)×(2r+1) 格），以英雄所在格中心对齐；
 * 三帧裂纹由中心向外扩散到压扁范围，配合同一时刻结算的伤害。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

import java.util.HashMap;

public class GroundCrackFx extends MovieClip {

	/** 每格 16px。 */
	private static final int TILE = DungeonTilemap.SIZE;
	private static final int FPS = 10;
	private static final int FRAMES = 3;

	private static final HashMap<Integer, SmartTexture> sheets = new HashMap<>();
	private static final HashMap<Integer, TextureFilm> films = new HashMap<>();
	private static final HashMap<Integer, Animation> animations = new HashMap<>();

	private static int texSize( int radius ) {
		return (radius * 2 + 1) * TILE;
	}

	private GroundCrackFx( int radius, SmartTexture oriel ) {
		super( oriel == null ? sheet( radius ) : oriel );
		int size = texSize( radius );
		if (oriel != null) {
			play(new Animation(FPS, false).frames(new TextureFilm(oriel, size, size), 0, 1, 2), true);
			origin.set(size / 2f, size / 2f);
			return;
		}

		TextureFilm film = films.get( radius );
		if (film == null) {
			film = new TextureFilm( texture, size, size );
			films.put( radius, film );
		}
		Animation anim = animations.get( radius );
		if (anim == null) {
			anim = new Animation( FPS, false ).frames( film, 0, 1, 2 );
			animations.put( radius, anim );
		}
		play( anim, true );
		origin.set( size / 2f, size / 2f );
	}

	private static SmartTexture sheet( int radius ) {
		SmartTexture cached = sheets.get( radius );
		if (cached != null) return cached;

		int size = texSize( radius );
		int cx = size / 2;
		int cy = size / 2;
		float maxLen = radius * TILE + TILE / 2f;

		Pixmap pixmap = new Pixmap( size * FRAMES, size, Pixmap.Format.RGBA8888 );

		// 裂纹方向/长度在生成时固定，三帧共用，仅长度与透明度递增
		int cracks = 12;
		double[] ang = new double[cracks];
		float[] len = new float[cracks];
		float[] wobble = new float[cracks];
		Random.pushGenerator( 0x5EEDC0DEL + radius );
		try {
			for (int c = 0; c < cracks; c++) {
				ang[c] = c * Math.PI * 2 / cracks + (Random.Float() - 0.5f) * 0.55f;
				len[c] = maxLen * (0.55f + Random.Float() * 0.40f);
				wobble[c] = (Random.Float() - 0.5f) * 0.45f;
			}
		} finally {
			Random.popGenerator();
		}

		for (int f = 0; f < FRAMES; f++) {
			float grown = (f + 1) / (float) FRAMES;
			float alpha = f == 0 ? 0.90f : (f == 1 ? 0.68f : 0.42f);

			pixmap.setColor( 0.12f, 0.08f, 0.05f, alpha );
			for (int c = 0; c < cracks; c++) {
				int steps = Math.round( len[c] * grown );
				for (float d = 2f; d <= steps; d += 0.8f) {
					int x = Math.round( cx + (float) Math.cos( ang[c] + wobble[c] ) * d );
					int y = Math.round( cy + (float) Math.sin( ang[c] + wobble[c] ) * d * 0.85f );
					if (x < 0 || x >= size || y < 0 || y >= size) continue;
					pixmap.drawPixel( f * size + x, y );
				}
			}

			// 第 1 帧额外扬尘（中心附近浅土色）
			if (f == 0) {
				pixmap.setColor( 0.72f, 0.62f, 0.46f, 0.60f );
				for (int i = 0; i < 26; i++) {
					int x = cx + (Random.Int( TILE * 2 ) - TILE );
					int y = cy + (Random.Int( TILE * 2 ) - TILE );
					if (x < 0 || x >= size || y < 0 || y >= size) continue;
					pixmap.drawPixel( f * size + x, y );
				}
			}
		}

		cached = new SmartTexture( pixmap );
		sheets.put( radius, cached );
		return cached;
	}

	@Override
	public void update() {
		super.update();
		if (finished) {
			killAndErase();
		}
	}

	/** 在指定格中心播放一次裂地特效；radius 为伤害半径（1 = 3×3）。 */
	public static void show( int cell, int radius ) {
		if (Dungeon.level == null) return;
		Group parent = (Dungeon.hero != null && Dungeon.hero.sprite != null) ? Dungeon.hero.sprite.parent : null;
		if (parent == null) return;

		int r = Math.max( 1, radius );
		float size = texSize( r );
		PointF c = DungeonTilemap.raisedTileCenterToWorld( cell );

		GroundCrackFx fx = new GroundCrackFx(r,
				r <= 3 && com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightOrielFx.enabled(Dungeon.hero.sprite)
				? com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightOrielFx.art("crack" + r) : null);
		// 纹理以自身格中心对齐（旧版把左上角放在中心，导致裂纹整体右下偏移）
		fx.x = c.x - size / 2f;
		fx.y = c.y - size / 2f;
		parent.add( fx );
	}
}
