/*
 * Shattered Pixel Dungeon (Chinese mod)
 *
 * 最终BOSS「克苏鲁」三阶段「终结斩」全屏光刃（纯程序化，不新增美术资源）。
 *
 * 表现口径（2026-10-27 玩家口径）：
 *  - 终结斩结算瞬间，整个屏幕斜切数道白光/紫光巨刃；
 *  - 每道刃由「细刃 + 宽光晕」两层组成，出现快、收束快（约 0.7s）；
 *  - 挂在 GameScene 的世界特效层，覆盖当前镜头可视范围。
 *
 * 纯表现：不占用格子、不影响任何结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.SmartTexture;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.PointF;

public class CthulhuTerminalBladeFx extends Group {

	private static final float DURATION = 0.7f;

	/** 1×1 纯白贴图：所有光刃都用它按尺寸/颜色拉伸绘制。 */
	private static SmartTexture WHITE;

	private static final int[] COLORS = {
			0xFFFFFF, 0xE8D8FF, 0xFFFFFF, 0xB98CFF, 0xFFFFFF, 0xFFB0C8
	};
	private static final float[] ANGLES = {
			-64f, -21f, 22f, 63f, -42f, 44f
	};
	private static final float[] OFFSETS = {
			-0.18f, 0.12f, -0.10f, 0.20f, 0.05f, -0.22f
	};

	private Blade[] blades;
	private float elapsed = 0f;

	private static class Blade {
		Image core;
		Image glow;
		float delay;
		float baseAlpha;
		float coreThickness;
		float glowThickness;
	}

	private CthulhuTerminalBladeFx() {
		super();

		float cx, cy, span;
		Camera cam = Camera.main;
		if (cam != null && cam.zoom > 0f) {
			//Camera.width/height 是屏幕像素，除以 zoom 才是世界坐标里的可视尺寸
			float viewW = cam.width / cam.zoom;
			float viewH = cam.height / cam.zoom;
			cx = cam.scroll.x + viewW / 2f;
			cy = cam.scroll.y + viewH / 2f;
			span = (float)Math.sqrt( viewW * viewW + viewH * viewH ) * 1.25f;
		} else if (Dungeon.hero != null) {
			PointF c = DungeonTilemap.raisedTileCenterToWorld( Dungeon.hero.pos );
			cx = c.x;
			cy = c.y;
			span = DungeonTilemap.SIZE * 26f;
		} else {
			blades = new Blade[0];
			return;
		}

		blades = new Blade[COLORS.length];
		for (int i = 0; i < COLORS.length; i++) {
			Blade b = new Blade();
			b.delay = i * 0.045f;
			b.baseAlpha = 0.92f;

			float length = span * (0.92f + (i % 3) * 0.10f);
			float thickness = 3.2f + (i % 3) * 1.6f;
			float angle = ANGLES[i];
			float ox = (float)Math.cos( Math.toRadians( angle + 90f ) ) * span * OFFSETS[i];
			float oy = (float)Math.sin( Math.toRadians( angle + 90f ) ) * span * OFFSETS[i];

			b.glow = blade( COLORS[i], length, thickness * 3.4f,
					cx + ox, cy + oy, angle );
			b.glow.alpha( 0f );
			add( b.glow );

			b.core = blade( COLORS[i], length, thickness,
					cx + ox, cy + oy, angle );
			b.core.alpha( 0f );
			add( b.core );

			b.coreThickness = thickness;
			b.glowThickness = thickness * 3.4f;
			blades[i] = b;
		}
	}

	private static Image blade( int color, float length, float thickness,
			float cx, float cy, float angle ) {
		//注意：Image 的 width/height 改了不会重建顶点（只有 frame()/copy() 会），
		//1×1 贴图必须用 scale 拉伸，否则会以 1px 渲染、肉眼完全看不到。
		Image img = new Image( white() );
		img.origin.set( 0.5f, 0.5f );
		img.x = cx - 0.5f;
		img.y = cy - 0.5f;
		img.scale.set( length, thickness );
		img.angle = angle;
		img.hardlight( color );
		return img;
	}

	private static SmartTexture white() {
		if (WHITE == null) {
			Pixmap pixmap = new Pixmap( 1, 1, Pixmap.Format.RGBA8888 );
			pixmap.setColor( 1f, 1f, 1f, 1f );
			pixmap.fill();
			WHITE = new SmartTexture( pixmap );
		}
		return WHITE;
	}

	@Override
	public void update() {
		super.update();
		elapsed += com.watabou.noosa.Game.elapsed;
		if (elapsed >= DURATION) {
			killAndErase();
			return;
		}

		for (Blade b : blades) {
			float t = elapsed - b.delay;
			if (t < 0f) {
				b.core.alpha( 0f );
				b.glow.alpha( 0f );
				continue;
			}
			//出现阶段（0.06s 内厚度拉满）→ 保持 → 收束
			float grow = Math.min( 1f, t / 0.06f );
			float fade = t <= 0.28f ? 1f : Math.max( 0f, 1f - (t - 0.28f) / 0.30f );

			b.core.scale.y = b.coreThickness * (0.25f + 0.75f * grow);
			b.core.alpha( b.baseAlpha * fade );
			b.glow.scale.y = b.glowThickness * (0.20f + 0.80f * grow);
			b.glow.alpha( 0.35f * fade );
		}
	}

	/** 在终结斩结算瞬间调用一次。 */
	public static void show() {
		//GameScene.effect 只收 Visual；本类是 Group，挂到角色层（与 BloodSlashFx 同口径）
		Group parent = (Dungeon.hero != null && Dungeon.hero.sprite != null)
				? Dungeon.hero.sprite.parent
				: null;
		if (parent == null) return;
		parent.add( new CthulhuTerminalBladeFx() );
	}
}
