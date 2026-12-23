/*
 * 虾哥地牢 · 机关师：冰炮塔炮弹演出（参考精灵保卫战冰炮塔）。
 *
 * 三段式：冰锥从炮口升空（渐隐）→ 短暂间隔后从锁定落点正上方坠下 →
 * 落点冰爆（爆炸 + 霜环扩散）。爆炸瞬间执行 onLand 回调（伤害结算），
 * 与 TowerProjectileFx 同口径：只负责表现，回调迟到不影响回合结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

public class IceCannonFx extends Group {

	/** 冰锥升空时长。 */
	private static final float RISE_T = 0.30f;
	/** 升空结束到开始坠落的间隔（对应参考工程的飞行时间，压缩适配回合节奏）。 */
	private static final float GAP_T = 0.10f;
	/** 冰锥坠落时长（参考工程 ICE_CANNON_FALL = 0.12s）。 */
	private static final float FALL_T = 0.15f;
	/** 落点爆炸展示时长。 */
	private static final float BOOM_T = 0.30f;

	private final PointF towerTop;
	private final PointF land;
	private final Callback onLand;

	private final float landTime;
	private float time = 0f;

	private Image cone;
	private Image boom;
	private Image frost;
	private boolean landed = false;

	public IceCannonFx( PointF towerTop, PointF land, Callback onLand ){
		this.towerTop = towerTop;
		this.land = land;
		this.onLand = onLand;
		this.landTime = RISE_T + GAP_T + FALL_T;

		//冰锥弹体（fx_ice_cone.png 32x64，锥尖朝上；坠落时旋转 180°，与参考工程一致）
		cone = new Image( "sprites/elfdefense/fx_ice_cone.png" );
		float s = DungeonTilemap.SIZE * 0.75f / cone.height;
		cone.scale.set( s, s );
		//2026-11-24 修复落点偏移：缩放图必须把 origin 设在未缩放贴图中心，
		//否则旋转/缩放围绕 (0,0)，冰锥会整体偏到落点左上方空中（参考工程 centerAt 注释同款坑）
		cone.origin.set( cone.width / 2f, cone.height / 2f );
		add( cone );
	}

	@Override
	public void update(){
		super.update();
		time += Game.elapsed;

		if (!landed){
			updateCone();
			if (time >= landTime){
				landed = true;
				if (cone != null){
					cone.killAndErase();
					cone = null;
				}
				if (onLand != null){
					onLand.call();
				}
				spawnExplosion();
			}
		} else {
			updateExplosion();
		}

		if (time >= landTime + BOOM_T){
			killAndErase();
		}
	}

	private void updateCone(){
		if (cone == null){
			return;
		}
		if (time <= RISE_T){
			//升空：从炮口向上飘 1.5 格并逐渐透明
			float k = time / RISE_T;
			cone.angle = 0f;
			cone.x = towerTop.x - cone.width / 2f;
			cone.y = towerTop.y - DungeonTilemap.SIZE * 1.5f * k - cone.height / 2f;
			cone.alpha( 1f - k * 0.85f );
		} else {
			float k = Math.min( 1f, Math.max( 0f, (time - RISE_T - GAP_T) / FALL_T ) );
			//坠落：从落点正上方 2 格处垂直落下，锥尖朝下（旋转 180°）
			cone.angle = 180f;
			cone.x = land.x - cone.width / 2f;
			cone.y = land.y - DungeonTilemap.SIZE * 2f + DungeonTilemap.SIZE * 1.9f * k - cone.height / 2f;
			cone.alpha( 1f );
		}
	}

	private void spawnExplosion(){
		boom = new Image( "sprites/elfdefense/fx_boom.png" );
		boom.origin.set( boom.width / 2f, boom.height / 2f );
		boom.x = land.x - boom.width / 2f;
		boom.y = land.y - boom.height / 2f;
		boom.hardlight( 0xFF99DDFF );
		add( boom );

		frost = new Image( "sprites/elfdefense/fx_frost.png" );
		frost.origin.set( frost.width / 2f, frost.height / 2f );
		frost.x = land.x - frost.width / 2f;
		frost.y = land.y - frost.height / 2f;
		frost.hardlight( 0xFFBBEEFF );
		add( frost );
	}

	private void updateExplosion(){
		float k = Math.min( 1f, Math.max( 0f, (time - landTime) / BOOM_T ) );
		if (boom != null){
			//爆炸从 0.4 格扩到 1.2 格并淡出
			float s = DungeonTilemap.SIZE * (0.4f + 0.8f * k) / boom.width;
			boom.scale.set( s, s );
			boom.alpha( 1f - k );
		}
		if (frost != null){
			//霜环扩散到约 2.4 格，比爆炸稍慢淡出
			float s = DungeonTilemap.SIZE * (0.8f + 1.6f * k) / frost.width;
			frost.scale.set( s, s );
			frost.alpha( 0.9f - 0.9f * k );
		}
	}
}
