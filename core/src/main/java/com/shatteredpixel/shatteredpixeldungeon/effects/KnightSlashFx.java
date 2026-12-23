/*
 * 骑士·横斩刀光。
 *
 * 用户参考图：一条细长的白色刀光，水平从左向右划过（贯穿 3 格），
 * 而不是此前的一团发光/三道竖着叠加的弧线。
 *
 * 运行时用 Pixmap 生成 6 帧 96×24 图集：
 *  - 刀身为一条近乎水平、越往右越微微上挑的细线；
 *  - 头部亮、尾部逐渐透明，形成刀锋掠过的拖尾；
 *  - 帧间头部位置右移 = 从左到右闪过的动画。
 * 纯表现，不参与数值结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class KnightSlashFx extends MovieClip {

	private static final int FW = 96;
	private static final int FH = 24;
	private static final int FPS = 26;
	private static final int FRAMES = 6;

	private static SmartTexture sheet;
	private static TextureFilm film;
	private static Animation anim;

	public KnightSlashFx() {
		this(null);
	}

	private KnightSlashFx(SmartTexture oriel) {
		super(oriel == null ? sheet() : oriel);
		if (oriel != null) {
			play(new Animation(FPS, false).frames(new TextureFilm(oriel, FW, FH), 0, 1, 2, 3, 4, 5), true);
			return;
		}
		if (film == null) {
			film = new TextureFilm( texture, FW, FH );
			anim = new Animation( FPS, false ).frames( film, 0, 1, 2, 3, 4, 5 );
		}
		play( anim, true );
	}

	/** 刀身纵坐标：整体水平，末端微微上挑（参考图右端上勾）。 */
	private static int bladeY( float u ) {
		return Math.round( 14f - 3.2f * u + 2.4f * (float) Math.sin( Math.PI * u ) );
	}

	private static SmartTexture sheet() {
		if (sheet == null) {
			Pixmap pixmap = new Pixmap( FW * FRAMES, FH, Pixmap.Format.RGBA8888 );

			for (int f = 0; f < FRAMES; f++) {
				float progress = (f + 1) / (float) FRAMES;
				int head = 8 + Math.round( (FW - 16) * progress );
				//最后一帧整体淡出
				float fade = (f == FRAMES - 1) ? 0.45f : 1f;

				for (int x = 0; x <= head; x++) {
					float u = x / (float) (FW - 1);
					int y = bladeY( u );
					//离刀头越远越透明，最长拖尾约 70px
					float a = Math.max( 0.12f, 1f - (head - x) / 70f ) * fade;
					if (y >= 0 && y < FH) {
						pixmap.setColor( 1f, 1f, 1f, a );
						pixmap.drawPixel( f * FW + x, y );
					}
					//刀身上缘加一层更淡的像素，像素风下看起来略有厚度
					if (y - 1 >= 0) {
						pixmap.setColor( 1f, 1f, 1f, a * 0.35f );
						pixmap.drawPixel( f * FW + x, y - 1 );
					}
				}

				//刀头 3px 高光
				pixmap.setColor( 1f, 1f, 1f, fade );
				for (int k = 0; k < 3; k++) {
					int x = head - k;
					if (x < 0) continue;
					float u = x / (float) (FW - 1);
					int y = bladeY( u );
					if (y >= 0 && y < FH) pixmap.drawPixel( f * FW + x, y );
					if (y - 1 >= 0) pixmap.drawPixel( f * FW + x, y - 1 );
				}
			}

			sheet = new SmartTexture( pixmap );
		}
		return sheet;
	}

	@Override
	public void update() {
		super.update();
		if (finished) {
			killAndErase();
		}
	}

	/** 在目标格播放一次白色横斩刀光（从左向右划过，贯穿 3 格）。 */
	public static void show( Char ch ) {
		if (ch == null || Dungeon.level == null) return;
		Group parent = (ch.sprite != null && ch.sprite.parent != null)
				? ch.sprite.parent
				: (Dungeon.hero != null && Dungeon.hero.sprite != null ? Dungeon.hero.sprite.parent : null);
		if (parent == null) return;

		PointF c = DungeonTilemap.raisedTileCenterToWorld( ch.pos );
		KnightSlashFx fx = new KnightSlashFx(
				com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightOrielFx.enabled(
						Dungeon.hero == null ? null : Dungeon.hero.sprite)
				? com.shatteredpixel.shatteredpixeldungeon.actors.knight.KnightOrielFx.art("slash") : null);
		fx.x = c.x - FW / 2f;
		fx.y = c.y - FH / 2f + 1f;
		parent.add( fx );
	}
}
