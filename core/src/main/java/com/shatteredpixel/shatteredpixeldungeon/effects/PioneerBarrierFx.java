/*
 * 虾哥地牢 · 变怪物挑战「开拓者机器人·立体屏蔽场」圆形光幕表现。
 *
 * 2026-11-16 玩家口径：屏蔽场改为半径3的圆形领域，不再使用方格范围标记。
 * 视觉由三部分组成（纯代码生成，不新增图集资源）：
 *  - 半透明青色圆形填充（Halo 径向渐变）
 *  - 程序化生成的环形描边贴图 + 断续旋转刻度环
 *  - 沿圆周缓慢巡游的 8 个能量节点
 * 生命周期由 MobFormSkillFuncs.PioneerShieldField 管理，领域结束时淡出。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.badlogic.gdx.graphics.Pixmap;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Halo;
import com.watabou.noosa.Image;

public class PioneerBarrierFx extends Group {

	/** 贴图边长（奇数，圆心在正中）。 */
	private static final int TEX_SIZE = 129;
	private static final float TEX_CENTER = TEX_SIZE / 2f;
	/** 显示半径：3.5 格 × 16px = 56px（半径3圆形的外缘）。 */
	private static final float RADIUS = 56f;
	/** 129px 贴图缩放到 112px 显示。 */
	private static final float TEX_SCALE = (RADIUS * 2f) / TEX_SIZE;

	private static final float FADE_IN = 0.28f;
	private static final float FADE_OUT = 0.30f;
	private static final int NODES = 8;

	private static final Object RING_KEY = "pioneer_barrier_ring";
	private static final Object DASH_KEY = "pioneer_barrier_dash";

	private final Image ring;
	private final Image dash;
	private final Halo fill;
	private final Halo[] nodes = new Halo[NODES];
	private final float cx;
	private final float cy;

	private float elapsed;
	private boolean closing;
	private float closeTime;

	public static PioneerBarrierFx show( int centerCell ){
		if (Dungeon.level == null || centerCell < 0){
			return null;
		}
		ensureTextures();
		PioneerBarrierFx fx = new PioneerBarrierFx( centerCell );
		GameScene.floorEffect( fx );
		return fx;
	}

	private PioneerBarrierFx( int centerCell ){
		int w = Dungeon.level.width();
		cx = (centerCell % w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;
		cy = (centerCell / w) * DungeonTilemap.SIZE + DungeonTilemap.SIZE / 2f;

		fill = new Halo( RADIUS, 0x4FC8FF, 0.20f );
		fill.point( cx, cy );
		add( fill );

		ring = new Image( RING_KEY );
		ring.scale.set( TEX_SCALE );
		ring.origin.set( TEX_CENTER, TEX_CENTER );
		ring.x = cx - TEX_CENTER * TEX_SCALE;
		ring.y = cy - TEX_CENTER * TEX_SCALE;
		ring.hardlight( 0x7FE9FF );
		add( ring );

		dash = new Image( DASH_KEY );
		dash.scale.set( TEX_SCALE );
		dash.origin.set( TEX_CENTER, TEX_CENTER );
		dash.x = cx - TEX_CENTER * TEX_SCALE;
		dash.y = cy - TEX_CENTER * TEX_SCALE;
		dash.hardlight( 0xCFF8FF );
		add( dash );

		for (int i = 0; i < NODES; i++){
			nodes[i] = new Halo( 2.6f, 0xDFFBFF, 0.9f );
			add( nodes[i] );
		}
	}

	@Override
	public void update(){
		super.update();

		elapsed += Game.elapsed;
		float fadeIn = Math.min( 1f, elapsed / FADE_IN );

		if (closing){
			closeTime += Game.elapsed;
		}
		float fadeOut = closing ? Math.max( 0f, 1f - closeTime / FADE_OUT ) : 1f;
		if (closing && closeTime >= FADE_OUT){
			killAndErase();
			return;
		}
		float k = fadeIn * fadeOut;

		float pulse = 0.82f + 0.18f * (float)Math.sin( elapsed * 4.6f );
		fill.alpha( 0.20f * k );
		ring.alpha( 0.90f * k * pulse );
		ring.angle -= 10f * Game.elapsed;

		dash.alpha( 0.75f * k * (0.72f + 0.28f * (float)Math.sin( elapsed * 3.2f )) );
		dash.angle += 26f * Game.elapsed;

		double orbit = elapsed * 0.9;
		for (int i = 0; i < NODES; i++){
			double a = orbit + i * Math.PI * 2 / NODES;
			float nx = cx + (float)Math.cos( a ) * (RADIUS - 6f);
			float ny = cy + (float)Math.sin( a ) * (RADIUS - 6f);
			nodes[i].point( nx, ny );
			nodes[i].alpha( 0.60f * k * (0.55f + 0.45f * (float)Math.sin( elapsed * 5.2f + i )) );
		}
	}

	/** 领域结束：先淡出再销毁，避免光幕瞬间消失。 */
	public void putOut(){
		if (!closing){
			closing = true;
			closeTime = 0f;
		}
	}

	private static void ensureTextures(){
		if (!TextureCache.contains( RING_KEY )){
			Pixmap pm = TextureCache.create( RING_KEY, TEX_SIZE, TEX_SIZE ).bitmap;
			pm.setColor( 0x00000000 );
			pm.fill();
			pm.setColor( 0xFFFFFF44 );
			pm.drawCircle( (int)TEX_CENTER, (int)TEX_CENTER, (int)(RADIUS - 2f) );
			pm.setColor( 0xFFFFFFB0 );
			pm.drawCircle( (int)TEX_CENTER, (int)TEX_CENTER, (int)(RADIUS - 1f) );
			pm.setColor( 0xFFFFFFFF );
			pm.drawCircle( (int)TEX_CENTER, (int)TEX_CENTER, (int)RADIUS );
		}
		if (!TextureCache.contains( DASH_KEY )){
			Pixmap pm = TextureCache.create( DASH_KEY, TEX_SIZE, TEX_SIZE ).bitmap;
			pm.setColor( 0x00000000 );
			pm.fill();

			int dashes = 10;
			int steps = 7;
			float fillRatio = 0.52f;
			for (int d = 0; d < dashes; d++){
				float a0 = (float)(d * Math.PI * 2 / dashes);
				float a1 = a0 + (float)(Math.PI * 2 / dashes * fillRatio);
				for (int r = (int)RADIUS - 2; r <= (int)RADIUS + 1; r++){
					pm.setColor( r == (int)RADIUS ? 0xFFFFFFCC : 0xFFFFFF55 );
					int px = -1;
					int py = -1;
					for (int s = 0; s <= steps; s++){
						float a = a0 + (a1 - a0) * s / steps;
						int tx = (int)TEX_CENTER + Math.round( (float)Math.cos( a ) * r );
						int ty = (int)TEX_CENTER + Math.round( (float)Math.sin( a ) * r );
						if (px >= 0){
							pm.drawLine( px, py, tx, ty );
						}
						px = tx;
						py = ty;
					}
				}
			}
		}
	}
}
