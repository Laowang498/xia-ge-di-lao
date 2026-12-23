/*
 * 虾哥地牢 —— 剑仙「踏空斩」三段剑光特效。
 *
 * 参考用户手绘示意（黑色=目标，白色=剑光，非逐像素照搬）：
 *   第 1 段：左下 → 右上（↗）
 *   第 2 段：左上 → 右下（↘）
 *   第 3 段：两刀交叉成「✕」收尾
 *
 * 运行时用 Pixmap 生成 3 套 10 帧 48×48 图集（纯白刀身 + 拖尾 + 刀头高光），
 * 由 StepSlashDamage 每结算一段伤害时播放对应段。纯表现，不参与数值结算、
 * 不阻塞回合。贴图懒生成，整个进程只计算一次。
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

public class StepSlashFx extends MovieClip {

	private static final int FW = 48;
	private static final int FH = 48;
	/** 总帧数：前 6 帧刀头掠过，后 4 帧整体淡出 */
	private static final int FRAMES = 10;
	private static final int SWEEP = 6;
	private static final int FPS = 30;
	/** 拖尾长度（占整条刀光的比例） */
	private static final float TRAIL = 0.60f;
	private static final int STEPS = 300;

	/** 淡出帧亮度 */
	private static final float[] FADE = {0.85f, 0.60f, 0.35f, 0.15f};

	/** 两段刀光路径：{尾端, 控制点, 刀头}，控制点让刀身略弯 */
	private static final float[][] PATH_UP = {{6, 42}, {26.1f, 26.1f}, {42, 6}};
	private static final float[][] PATH_DOWN = {{6, 6}, {21.9f, 26.1f}, {42, 42}};

	private static final SmartTexture[] sheets = new SmartTexture[3];
	private static final TextureFilm[] films = new TextureFilm[3];
	private static final Animation[] anims = new Animation[3];

	public StepSlashFx( int stage ) {
		super( sheet( stage ) );
		if (anims[stage] == null) {
			films[stage] = new TextureFilm( texture, FW, FH );
			anims[stage] = new Animation( FPS, false );
			anims[stage].frames( films[stage], 0, 1, 2, 3, 4, 5, 6, 7, 8, 9 );
		}
		play( anims[stage], true );
	}

	@Override
	public void update() {
		super.update();
		if (finished) {
			killAndErase();
		}
	}

	/** 第 stage 段（0/1=单刀，2=交叉）图集。 */
	private static SmartTexture sheet( int stage ) {
		if (sheets[stage] != null) return sheets[stage];

		Pixmap pixmap = new Pixmap( FW * FRAMES, FH, Pixmap.Format.RGBA8888 );
		float[] buf = new float[FW * FH];

		for (int f = 0; f < FRAMES; f++) {
			java.util.Arrays.fill( buf, 0f );
			float fade = f >= SWEEP ? FADE[f - SWEEP] : 1f;

			if (stage == 0 || stage == 1) {
				float[][] path = stage == 0 ? PATH_UP : PATH_DOWN;
				float head = f < SWEEP ? 0.18f + 0.82f * (f + 1) / SWEEP : 1f;
				stroke( buf, path, head, f < SWEEP ? Math.max( 0f, head - TRAIL ) : 0f, fade );
			} else {
				float head1 = f < SWEEP ? 0.18f + 0.82f * (f + 1) / SWEEP : 1f;
				stroke( buf, PATH_UP, head1, f < SWEEP ? Math.max( 0f, head1 - TRAIL ) : 0f, fade );
				//第二刀晚一帧起手，交叉更清楚
				int f2 = f - 1;
				if (f2 >= 0) {
					float head2 = f2 < SWEEP ? 0.18f + 0.82f * (f2 + 1) / SWEEP : 1f;
					stroke( buf, PATH_DOWN, head2, f2 < SWEEP ? Math.max( 0f, head2 - TRAIL ) : 0f, fade );
				}
			}

			for (int y = 0; y < FH; y++) {
				for (int x = 0; x < FW; x++) {
					float a = buf[y * FW + x];
					if (a <= 0.02f) continue;
					pixmap.setColor( 1f, 1f, 1f, Math.min( 1f, a ) );
					pixmap.drawPixel( f * FW + x, y );
				}
			}
		}

		sheets[stage] = new SmartTexture( pixmap );
		return sheets[stage];
	}

	/** 画一条刀光：刀头最亮，向尾端逐渐透明；中心 1px + 两侧淡光晕。 */
	private static void stroke( float[] buf, float[][] path, float tHead, float tTail, float mul ) {
		float ax = path[0][0], ay = path[0][1];
		float cx = path[1][0], cy = path[1][1];
		float bx = path[2][0], by = path[2][1];

		for (int i = 0; i <= STEPS; i++) {
			float t = tTail + (tHead - tTail) * i / (float) STEPS;
			float u = 1f - t;
			float x = u * u * ax + 2f * u * t * cx + t * t * bx;
			float y = u * u * ay + 2f * u * t * cy + t * t * by;

			float gx = 2f * u * (cx - ax) + 2f * t * (bx - cx);
			float gy = 2f * u * (cy - ay) + 2f * t * (by - cy);
			float len = (float) Math.sqrt( gx * gx + gy * gy );
			if (len <= 0f) continue;
			float nx = -gy / len, ny = gx / len;

			float taper = Math.max( 0.12f, 1f - (tHead - t) / TRAIL );
			float a = mul * taper;

			put( buf, x, y, a );
			put( buf, x + nx, y + ny, a * 0.62f );
			put( buf, x - nx, y - ny, a * 0.62f );
			put( buf, x + 2f * nx, y + 2f * ny, a * 0.18f );
			put( buf, x - 2f * nx, y - 2f * ny, a * 0.18f );
		}

		//刀头 3×3 十字高光
		float u = 1f - tHead;
		float hx = u * u * ax + 2f * u * tHead * cx + tHead * tHead * bx;
		float hy = u * u * ay + 2f * u * tHead * cy + tHead * tHead * by;
		put( buf, hx, hy, mul );
		put( buf, hx + 1f, hy, mul * 0.9f );
		put( buf, hx - 1f, hy, mul * 0.9f );
		put( buf, hx, hy + 1f, mul * 0.9f );
		put( buf, hx, hy - 1f, mul * 0.9f );
	}

	private static void put( float[] buf, float x, float y, float a ) {
		int px = Math.round( x );
		int py = Math.round( y );
		if (px < 0 || py < 0 || px >= FW || py >= FH) return;
		int i = py * FW + px;
		if (a > buf[i]) buf[i] = Math.min( 1f, a );
	}

	/** 在目标所在格播放第 stage 段（1~3）剑光。 */
	public static void show( Char ch, int stage ) {
		if (ch == null || Dungeon.level == null) return;
		Group parent = (ch.sprite != null && ch.sprite.parent != null)
				? ch.sprite.parent
				: (Dungeon.hero != null && Dungeon.hero.sprite != null ? Dungeon.hero.sprite.parent : null);
		if (parent == null) return;

		PointF c = DungeonTilemap.raisedTileCenterToWorld( ch.pos );
		StepSlashFx fx = new StepSlashFx( Math.max( 0, Math.min( 2, stage - 1 ) ) );
		fx.x = c.x - FW / 2f;
		fx.y = c.y - FH / 2f;
		parent.add( fx );
	}

	/** 刀光贴图里那条斜线的实际方向（左下 → 右上，屏幕上 -45°）与长度 */
	private static final float BASE_ANGLE = -45f;
	private static final float BASE_LEN = 50.9f;

	/**
	 * 穿心斩（2026-10-31）：从起始格一路斩到落点的一道刀光。
	 * 复用第 1 段刀光贴图，按路径方向旋转、按两点距离沿刀身方向拉伸。
	 */
	public static void showLine( int fromCell, int toCell ) {
		if (Dungeon.level == null) return;
		Group parent = (Dungeon.hero != null && Dungeon.hero.sprite != null)
				? Dungeon.hero.sprite.parent : null;
		if (parent == null) return;

		PointF a = DungeonTilemap.raisedTileCenterToWorld( fromCell );
		PointF b = DungeonTilemap.raisedTileCenterToWorld( toCell );
		float dx = b.x - a.x, dy = b.y - a.y;
		float dist = (float)Math.sqrt( dx * dx + dy * dy );
		if (dist <= 0f) return;

		StepSlashFx fx = new StepSlashFx( 0 );
		fx.originToCenter();
		fx.x = (a.x + b.x) / 2f - FW / 2f;
		fx.y = (a.y + b.y) / 2f - FH / 2f;
		fx.angle = (float)Math.toDegrees( Math.atan2( dy, dx ) ) - BASE_ANGLE;
		//等比缩放：刀身的对角线方向就是基础朝向，缩放后仍贴合起点→落点
		fx.scale.set( dist / BASE_LEN, dist / BASE_LEN );
		parent.add( fx );
	}
}
