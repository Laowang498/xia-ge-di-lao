/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 盘龙决「青龙穿云」特效（2026-11-11，视觉沿用已审定的 GIF 方案A）。
 * 与 GroundCrackFx 同先例：运行时 Pixmap 生成像素风序列帧（不新增美术素材文件）：
 *  - showCoil(cell)：起手蓄势，青龙在英雄周身盘绕一闪；
 *  - showDash(from,to)：青龙沿「起点→落点」路径穿行
 *    （渐细龙身 + 背鳍 + 腹线亮斑 + 金角金须 + 提速残影），整条按路径方向旋转
 *    （noosa Visual.angle 绕 origin，本地 (10, h/2) 对齐起点格中心）；
 *  - showImpact(cell)：以敌人为中心的白核爆闪 + 冲击环 + 交叉斩痕 + 龙鳞碎屑
 *    （两段穿身各播放一次，与伤害结算同步）。
 * 纯表现：不参与任何数值结算，不序列化（读档后不再重绘，技能逻辑照常）。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

import java.util.HashMap;

public class PanlongDragonFx extends MovieClip {

	private static final int TILE = DungeonTilemap.SIZE;   //16px/格

	//调色板（与 GIF 方案A 同源：青绿龙身 + 金色角须 + 白核爆闪）
	private static final int[] CORE  = {200, 255, 240};
	private static final int[] MID   = {70, 232, 196};
	private static final int[] DEEP  = {18, 120, 100};
	private static final int[] FIN   = {150, 255, 225};
	private static final int[] GOLD  = {255, 210, 80};
	private static final int[] WHITE = {255, 255, 255};

	//帧规格（2026-11-11 用户反馈「动画太快看不清」大幅放慢）：
	//穿身 8 帧@8fps（1.0s）；爆闪 6 帧@7fps（0.86s）；盘绕 6 帧@8fps（0.75s）。
	//设置里的「动画加速」开启时帧率 ×2（时长减半），每次播放时构造（设置切换即时生效）。
	private static final int DASH_FRAMES   = 8;
	private static final int DASH_FPS     = 8;
	private static final int IMPACT_FRAMES = 6;
	private static final int IMPACT_FPS    = 7;
	private static final int COIL_FRAMES   = 6;
	private static final int COIL_FPS      = 8;
	private static final int FX_SIZE       = 48;          //爆闪/盘绕画布（3×3 格）

	//穿身画布宽度随路径像素长度缓存（相邻/斜向/长柄距离不同）
	private static final HashMap<Integer, SmartTexture> dashTex   = new HashMap<>();
	private static final HashMap<Integer, TextureFilm>  dashFilms = new HashMap<>();

	private static SmartTexture impactTex;
	private static TextureFilm impactFilm;
	private static SmartTexture coilTex;
	private static TextureFilm coilFilm;

	private PanlongDragonFx( SmartTexture tex, TextureFilm film, Animation anim, int w, int h ) {
		super( tex );
		play( anim, true );
		origin.set( w / 2f, h / 2f );   //show 方法会按需覆写（穿身以起点为旋转轴）
	}

	@Override
	public void update() {
		super.update();
		if (finished) {
			killAndErase();
		}
	}

	// ---------------- 入口 ----------------

	/** 青龙沿 fromCell→toCell 穿行（不依赖位移动画节奏，独立播放并自行消散）。 */
	public static void showDash( int fromCell, int toCell ) {
		Group parent = fxParent();
		if (parent == null) return;

		PointF a = DungeonTilemap.tileCenterToWorld( fromCell );
		PointF b = DungeonTilemap.tileCenterToWorld( toCell );
		float dx = b.x - a.x, dy = b.y - a.y;
		int len = Math.round( (float) Math.sqrt( dx * dx + dy * dy ) );
		int w = Math.max( TILE, len ) + 20;   //首尾各留 10px 余量（尾残影/鼻尖）
		int h = 40;

		SmartTexture tex = dashTex.get( w );
		TextureFilm film;
		if (tex == null) {
			tex = new SmartTexture( buildDashSheet( w, h ) );
			film = new TextureFilm( tex, w, h );
			dashTex.put( w, tex );
			dashFilms.put( w, film );
		} else {
			film = dashFilms.get( w );
		}

		//动画每次播放时构造：接入「动画加速」设置（开启时帧率 ×2，时长减半）
		PanlongDragonFx fx = new PanlongDragonFx( tex, film,
				buildAnim( DASH_FPS, film, DASH_FRAMES ), w, h );
		//本地 (10, h/2) 对齐起点格中心；龙身沿 +X 绘制，整体旋转到路径方向
		fx.origin.set( 10, h / 2f );
		fx.x = a.x - 10;
		fx.y = a.y - h / 2f;
		fx.angle = (float) ( Math.atan2( dy, dx ) * 180.0 / Math.PI );
		parent.add( fx );
	}

	/** 以敌人为中心的命中爆闪（白核 + 冲击环 + 交叉斩痕 + 龙鳞碎屑）。 */
	public static void showImpact( int cell ) {
		Group parent = fxParent();
		if (parent == null) return;

		if (impactTex == null) {
			impactTex = new SmartTexture( buildImpactSheet() );
			impactFilm = new TextureFilm( impactTex, FX_SIZE, FX_SIZE );
		}

		PanlongDragonFx fx = new PanlongDragonFx( impactTex, impactFilm,
				buildAnim( IMPACT_FPS, impactFilm, IMPACT_FRAMES ), FX_SIZE, FX_SIZE );
		PointF c = DungeonTilemap.tileCenterToWorld( cell );
		fx.x = c.x - FX_SIZE / 2f;
		fx.y = c.y - FX_SIZE / 2f;
		parent.add( fx );
	}

	/** 起手蓄势：青龙在英雄周身盘绕一闪（约 0.17s）。 */
	public static void showCoil( int cell ) {
		Group parent = fxParent();
		if (parent == null) return;

		if (coilTex == null) {
			coilTex = new SmartTexture( buildCoilSheet() );
			coilFilm = new TextureFilm( coilTex, FX_SIZE, FX_SIZE );
		}

		PanlongDragonFx fx = new PanlongDragonFx( coilTex, coilFilm,
				buildAnim( COIL_FPS, coilFilm, COIL_FRAMES ), FX_SIZE, FX_SIZE );
		PointF c = DungeonTilemap.tileCenterToWorld( cell );
		fx.x = c.x - FX_SIZE / 2f;
		fx.y = c.y - FX_SIZE / 2f;
		parent.add( fx );
	}

	/** 构造动画（含「动画加速」帧率 ×2），每次播放新建，保证设置切换即时生效。 */
	private static Animation buildAnim( int baseFPS, TextureFilm film, int frameCount ) {
		int fps = SPDSettings.snowfieldAnimSpeed() ? baseFPS * 2 : baseFPS;
		Object[] idx = new Object[frameCount];
		for (int i = 0; i < frameCount; i++) idx[i] = i;
		return new Animation( fps, false ).frames( film, idx );
	}

	private static Group fxParent() {
		if (Dungeon.level == null) return null;
		if (Dungeon.hero == null || Dungeon.hero.sprite == null) return null;
		return Dungeon.hero.sprite.parent;
	}

	// ---------------- 纹理生成 ----------------

	/** 穿身序列帧：8 帧，龙头 12→w-12 推进，龙尾拖后渐次展开。 */
	private static Pixmap buildDashSheet( int w, int h ) {
		Pixmap pm = new Pixmap( w * DASH_FRAMES, h, Pixmap.Format.RGBA8888 );
		int midY = h / 2;
		for (int f = 0; f < DASH_FRAMES; f++) {
			int ox = f * w;
			float p = f / (float) (DASH_FRAMES - 1);
			float e = smooth( p );
			int hx = Math.round( lerp( 12, w - 12, e ) );                 //龙头推进
			float tailT = Math.max( 0f, Math.min( 1f, (p - 0.18f) / 0.82f ) );
			int tx = Math.round( hx - (6 + 20 * tailT) );                //龙尾拖后
			int fade = f == 0 ? 200 : (f == DASH_FRAMES - 1 ? 120 : 255);

			//提速残影（尾后三条白色细线）
			if (f >= 2 && f < DASH_FRAMES - 1) {
				hline( pm, ox + tx - 9, ox + tx - 3, midY - 6, WHITE, 110 );
				hline( pm, ox + tx - 9, ox + tx - 3, midY, WHITE, 140 );
				hline( pm, ox + tx - 9, ox + tx - 3, midY + 6, WHITE, 110 );
			}

			//龙身：从尾到头渐粗渐亮，带轻微上拱（sin 拱起约 3px）
			final int NB = 12;
			for (int i = 0; i <= NB; i++) {
				float t = i / (float) NB;
				int x = Math.round( lerp( tx, hx - 2, t ) );
				int y = midY - Math.round( (float) Math.sin( t * Math.PI ) * 3 );
				int r = 1 + Math.round( 2 * t );
				int[] col = lerpC( MID, CORE, t * 0.8f );
				fillCircle( pm, ox + x, y, r, col, fade );
				if (i % 2 == 0) put( pm, ox + x, y + 1, CORE, fade );            //腹线亮斑
				if (i % 3 == 0 && i > 0 && i < NB) {                             //背鳍
					put( pm, ox + x, y - r - 1, FIN, fade );
					put( pm, ox + x, y - r - 2, FIN, fade * 9 / 10 );
				}
			}

			//龙头（侧视，朝 +X；与上拱末端衔接）
			int hy = midY - 3;
			fillCircle( pm, ox + hx, hy, 5, DEEP, fade * 4 / 5 );               //深青描边底
			fillCircle( pm, ox + hx, hy, 4, MID, fade );
			fillRect( pm, ox + hx + 3, hy - 1, 5, 3, MID, fade );               //吻部
			for (int k = 4; k <= 7; k++) put( pm, ox + hx + k, hy, CORE, fade );//吻腹亮线
			put( pm, ox + hx + 8, hy, WHITE, fade );                            //鼻尖亮点
			//金色双角（后掠上扬，尖端亮白）
			int[][] horns = { {-1, -4}, {-2, -6}, {-3, -7}, {2, -4}, {2, -6}, {1, -7} };
			for (int[] d : horns) put( pm, ox + hx + d[0], hy + d[1], GOLD, fade );
			put( pm, ox + hx - 3, hy - 7, WHITE, fade );
			put( pm, ox + hx + 1, hy - 7, WHITE, fade );
			//双眼（白 + 深瞳）
			put( pm, ox + hx + 2, hy - 2, WHITE, fade );
			put( pm, ox + hx + 3, hy - 2, DEEP, fade );
			put( pm, ox + hx + 2, hy + 2, WHITE, fade );
			put( pm, ox + hx + 3, hy + 2, DEEP, fade );
			//金色双须（前甩后波浪摆，上下镜像）
			int[][] whisker = { {7, -2}, {8, -3}, {8, -4}, {7, -5} };
			int[] wAlpha = { fade, fade * 3 / 4, fade / 2, fade * 2 / 5 };
			for (int k = 0; k < whisker.length; k++) {
				put( pm, ox + hx + whisker[k][0], hy + whisker[k][1], GOLD, wAlpha[k] );
				put( pm, ox + hx + whisker[k][0], hy - whisker[k][1], GOLD, wAlpha[k] );
			}
			//末帧：龙头光晕残留
			if (f == DASH_FRAMES - 1) fillCircle( pm, ox + hx, hy, 8, CORE, 40 );
		}
		return pm;
	}

	/** 命中爆闪序列帧：白核闪 → 冲击环 → 双斩痕 → 龙鳞碎屑 + 金火花。 */
	private static Pixmap buildImpactSheet() {
		int size = FX_SIZE;
		Pixmap pm = new Pixmap( size * IMPACT_FRAMES, size, Pixmap.Format.RGBA8888 );
		int c = size / 2;
		for (int f = 0; f < IMPACT_FRAMES; f++) {
			int ox = f * size;
			float t = f / (float) (IMPACT_FRAMES - 1);
			float e = smooth( t );
			float fade = 1f - t;

			//白核闪（前 35% 帧内收缩消失）
			if (t < 0.35f) {
				int r = Math.round( 6 * (1 - t / 0.35f) ) + 2;
				fillCircle( pm, ox + c, c, r, WHITE, Math.round( 200 * fade ) );
				fillCircle( pm, ox + c, c, Math.max( 1, r - 2 ), WHITE, Math.round( 230 * fade ) );
			}
			//冲击环（|d-R|<=1 的细环带）
			int R = 5 + Math.round( 13 * e );
			int ringA = Math.round( 170 * fade );
			int band = 2 * R + 1;
			for (int y = c - 22; y <= c + 22; y++) {
				for (int x = c - 22; x <= c + 22; x++) {
					int d2 = (x - c) * (x - c) + (y - c) * (y - c);
					if (d2 <= R * R + band && d2 >= R * R - band) {
						put( pm, ox + x, y, CORE, ringA );
					}
				}
			}
			//双斩痕（两条交叉白线，随帧拉长）
			int L = Math.round( 12 * (0.5f + 0.9f * e) );
			int al = Math.round( 230 * fade );
			thinLine( pm, ox + c - L, c - L, ox + c + L * 4 / 5, c + L * 4 / 5, WHITE, al );
			thinLine( pm, ox + c + L, c - L / 2, ox + c - L * 4 / 5, c + L / 5, WHITE, al );
			//龙鳞碎屑（4 枚青鳞向外飞散）
			for (int k = 0; k < 4; k++) {
				double ang = k * Math.PI / 2 + Math.PI / 4;
				int d = 8 + Math.round( 10 * e );
				int sx = c + Math.round( (float) Math.cos( ang ) * d );
				int sy = c + Math.round( (float) Math.sin( ang ) * d * 0.8f );
				fillCircle( pm, ox + sx, sy, 2, MID, Math.round( 190 * fade ) );
				put( pm, ox + sx, sy - 3, FIN, Math.round( 150 * fade ) );      //鳞尖亮点
			}
			//两粒金色火花（环带边缘）
			put( pm, ox + c + Math.round( R * 0.9f ), c - R, GOLD, Math.round( 200 * fade ) );
			put( pm, ox + c - R, c + Math.round( R * 0.9f ), GOLD, Math.round( 200 * fade ) );
		}
		return pm;
	}

	/** 起手盘绕序列帧：青龙绕英雄盘旋（约 290° 弧），3 帧内随旋转淡出。 */
	private static Pixmap buildCoilSheet() {
		int size = FX_SIZE;
		Pixmap pm = new Pixmap( size * COIL_FRAMES, size, Pixmap.Format.RGBA8888 );
		int c = size / 2;
		for (int f = 0; f < COIL_FRAMES; f++) {
			int ox = f * size;
			int fade = 255 - f * 35;                 //6 帧由满到淡出
			double startA = -Math.PI / 2 + f * 0.3;  //每帧旋转 0.3 rad，6 帧共约 1.5 rad
			double sweep = Math.PI * 1.6;
			final int NB = 13;
			double headA = startA;
			for (int i = 0; i <= NB; i++) {
				double t = i / (double) NB;
				double ang = startA + sweep * t;
				headA = ang;
				int rr = 10;
				int x = c + Math.round( (float) Math.cos( ang ) * rr );
				int y = c + Math.round( (float) Math.sin( ang ) * rr );
				int r = 1 + Math.round( 2 * (float) t );              //尾细头粗
				int[] col = lerpC( MID, CORE, (float) t * 0.8f );
				fillCircle( pm, ox + x, y, r, col, fade );
				if (i % 3 == 0 && i > 0 && i < NB) {                 //向外背鳍
					int fx = Math.round( (float) Math.cos( ang ) * (rr + 3) );
					int fy = Math.round( (float) Math.sin( ang ) * (rr + 3) );
					put( pm, ox + c + fx, c + fy, FIN, fade );
				}
			}
			//龙头（盘绕末端，吻部外甩）
			int hx = c + Math.round( (float) Math.cos( headA ) * 10 );
			int hy = c + Math.round( (float) Math.sin( headA ) * 10 );
			fillCircle( pm, ox + hx, hy, 3, MID, fade );
			put( pm, ox + hx + 2, hy, MID, fade );
			put( pm, ox + hx + 3, hy, MID, fade );                     //吻部
			put( pm, ox + hx + 4, hy, WHITE, fade );                    //鼻尖
			put( pm, ox + hx, hy - 4, GOLD, fade );                    //金角
			put( pm, ox + hx + 1, hy - 5, GOLD, fade );
			put( pm, ox + hx + 1, hy - 1, WHITE, fade );               //眼
		}
		return pm;
	}

	// ---------------- 像素绘制工具（全部带越界裁剪） ----------------

	private static void put( Pixmap pm, int x, int y, int[] c, int a ) {
		if (a <= 0) return;
		if (x < 0 || y < 0 || x >= pm.getWidth() || y >= pm.getHeight()) return;
		pm.setColor( c[0] / 255f, c[1] / 255f, c[2] / 255f, a / 255f );
		pm.drawPixel( x, y );
	}

	private static void fillCircle( Pixmap pm, int x, int y, int r, int[] c, int a ) {
		if (a <= 0) return;
		pm.setColor( c[0] / 255f, c[1] / 255f, c[2] / 255f, a / 255f );
		for (int dy = -r; dy <= r; dy++) {
			for (int dx = -r; dx <= r; dx++) {
				if (dx * dx + dy * dy <= r * r) {
					int px = x + dx, py = y + dy;
					if (px >= 0 && py >= 0 && px < pm.getWidth() && py < pm.getHeight()) {
						pm.drawPixel( px, py );
					}
				}
			}
		}
	}

	private static void fillRect( Pixmap pm, int x, int y, int w, int h, int[] c, int a ) {
		for (int yy = y; yy < y + h; yy++) {
			for (int xx = x; xx < x + w; xx++) {
				put( pm, xx, yy, c, a );
			}
		}
	}

	private static void hline( Pixmap pm, int x1, int x2, int y, int[] c, int a ) {
		if (x1 > x2) { int tmp = x1; x1 = x2; x2 = tmp; }
		for (int x = x1; x <= x2; x++) put( pm, x, y, c, a );
	}

	private static void thinLine( Pixmap pm, int x1, int y1, int x2, int y2, int[] c, int a ) {
		int n = Math.max( Math.abs( x2 - x1 ), Math.abs( y2 - y1 ) );
		if (n == 0) { put( pm, x1, y1, c, a ); return; }
		for (int i = 0; i <= n; i++) {
			put( pm, x1 + (x2 - x1) * i / n, y1 + (y2 - y1) * i / n, c, a );
		}
	}

	private static float lerp( float a, float b, float t ) {
		return a + (b - a) * t;
	}

	private static int[] lerpC( int[] c1, int[] c2, float t ) {
		return new int[]{
				(int) lerp( c1[0], c2[0], t ),
				(int) lerp( c1[1], c2[1], t ),
				(int) lerp( c1[2], c2[2], t )};
	}

	private static float smooth( float t ) {
		return t * t * (3 - 2 * t);
	}
}
