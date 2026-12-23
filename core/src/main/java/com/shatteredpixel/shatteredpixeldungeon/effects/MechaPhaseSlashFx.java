/*
 * 机甲驾驶员·相位斩专属刀光（2026-11-27）。
 *
 * 用户反馈机甲相位斩没有特效：骑士横斩 KnightSlashFx 为白色细刀光，
 * 与机甲的紫色能量风格不符，此处绘制机甲专属的紫白双色能量斩击：
 *  - 运行时用 Pixmap 生成 8 帧 112×32 图集；
 *  - 前半段白色高能刀锋 + 后半段紫色能量拖尾，帧间头部右移 = 从左到右掠过；
 *  - 每帧额外绘制少量竖向能量碎屑，制造"相位切割"的科技感；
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
import com.watabou.utils.Random;

public class MechaPhaseSlashFx extends MovieClip {

	private static final int FW = 112;
	private static final int FH = 32;
	private static final int FPS = 30;
	private static final int FRAMES = 8;

	private static SmartTexture sheet;
	private static TextureFilm film;
	private static Animation anim;

	public MechaPhaseSlashFx() {
		super( sheet() );
		if (film == null) {
			film = new TextureFilm( texture, FW, FH );
			anim = new Animation( FPS, false ).frames( film, 0, 1, 2, 3, 4, 5, 6, 7 );
		}
		play( anim, true );
	}

	/** 刀身纵坐标：整体近水平，末端上挑。 */
	private static int bladeY( float u ) {
		return Math.round( 16f - 4.5f * u + 3f * (float) Math.sin( Math.PI * u ) );
	}

	private static SmartTexture sheet() {
		if (sheet == null) {
			Pixmap pixmap = new Pixmap( FW * FRAMES, FH, Pixmap.Format.RGBA8888 );

			for (int f = 0; f < FRAMES; f++) {
				float progress = (f + 1) / (float) FRAMES;
				int head = 8 + Math.round( (FW - 20) * progress );
				float fade = (f >= FRAMES - 2) ? 0.5f : 1f;

				for (int x = 0; x <= head; x++) {
					float u = x / (float) (FW - 1);
					int y = bladeY( u );
					if (y < 0 || y >= FH) continue;
					//拖尾透明度：离刀头越远越淡（拖尾更长，约 90px）
					float a = Math.max( 0.10f, 1f - (head - x) / 90f ) * fade;

					//紫色能量下衬（宽 3px 的柔光层）
					pixmap.setColor( 0.62f, 0.38f, 1f, a * 0.5f );
					for (int k = 1; k <= 2; k++) {
						if (y + k < FH) pixmap.drawPixel( f * FW + x, y + k );
					}

					//白色核心刀锋
					pixmap.setColor( 1f, 1f, 1f, a );
					pixmap.drawPixel( f * FW + x, y );
					pixmap.setColor( 0.85f, 0.75f, 1f, a * 0.7f );
					if (y - 1 >= 0) pixmap.drawPixel( f * FW + x, y - 1 );
				}

				//刀头高亮（3px 白 + 外圈紫）
				for (int k = 0; k < 3; k++) {
					int x = head - k;
					if (x < 0) continue;
					float u = x / (float) (FW - 1);
					int y = bladeY( u );
					if (y >= 0 && y < FH) {
						pixmap.setColor( 1f, 1f, 1f, fade );
						pixmap.drawPixel( f * FW + x, y );
						if (y - 1 >= 0) {
							pixmap.setColor( 0.75f, 0.55f, 1f, fade );
							pixmap.drawPixel( f * FW + x, y - 1 );
						}
					}
				}

				//能量碎屑：刀头附近随机竖向短划，营造相位切割感
				int sparks = 3 + Random.Int( 3 );
				for (int s = 0; s < sparks; s++) {
					int sx = Math.max( 0, head - Random.Int( 30 ) );
					float u = sx / (float) (FW - 1);
					int sy = bladeY( u ) + Random.Int( -3, 4 );
					if (sy < 0 || sy >= FH) continue;
					pixmap.setColor( 0.8f, 0.6f, 1f, fade * 0.85f );
					pixmap.drawPixel( f * FW + sx, sy );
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

	/** 在目标格播放一次机甲相位斩刀光（横贯约 7 格宽，覆盖 1×3 斩击区）。 */
	public static void show( Char ch ) {
		if (ch == null || Dungeon.level == null) return;
		Group parent = (ch.sprite != null && ch.sprite.parent != null)
				? ch.sprite.parent
				: (Dungeon.hero != null && Dungeon.hero.sprite != null ? Dungeon.hero.sprite.parent : null);
		if (parent == null) return;

		PointF c = DungeonTilemap.raisedTileCenterToWorld( ch.pos );
		MechaPhaseSlashFx fx = new MechaPhaseSlashFx();
		fx.x = c.x - FW / 2f;
		fx.y = c.y - FH / 2f + 1f;
		parent.add( fx );
	}
}
