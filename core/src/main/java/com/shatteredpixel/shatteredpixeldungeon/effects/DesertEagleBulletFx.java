/*
 * 虾哥地牢 · 沙漠之鹰子弹弹道（2026-11-02）
 *
 * 三种视觉：
 *  - NORMAL：6×2 黄色长方体（普通弹，充能 0 时）
 *  - FROST ：用户提供的 12_iceball 10 帧（84×9，原样像素）
 *  - FIRE  ：用户提供的 11_fireball 10 帧（68×9，原样像素）
 *
 * 原图亮头在左侧、尾焰向右，因此横向朝目标旋转时按“头部朝左”处理：
 * 目标在右 → 水平镜像 + 角度 = 航向；目标在左 → 不镜像 + 角度 = 航向 - 180°。
 * 飞行速度 240px/s，抵达即自毁；纯视觉，不参与伤害结算。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.PointF;

public class DesertEagleBulletFx extends MovieClip {

	public static final int NORMAL = 0;
	public static final int FROST  = 1;
	public static final int FIRE   = 2;

	private static final float SPEED = 220f;
	/** 冰/火原图 84×9 / 68×9，渲染时缩到约 0.3 倍（约 1.5 格长），普通黄弹保持原尺寸 */
	private static final float ELEMENT_SCALE = 0.30f;

	private static TextureFilm normalFilm;
	private static TextureFilm frostFilm;
	private static TextureFilm fireFilm;

	private static Animation normalAnim;
	private static Animation frostAnim;
	private static Animation fireAnim;

	private int kind;
	private Animation anim;
	private PointF start;
	private PointF delta;
	private float duration;
	private float startTime;
	/** 子弹抵达目标时触发的回调（伤害结算在视觉命中时才发生） */
	private com.watabou.utils.Callback onArrive;

	public DesertEagleBulletFx(int kind) {
		super(textureFor(kind));
		this.kind = kind;
		originToCenter();

		if (kind == NORMAL) {
			if (normalFilm == null) {
				normalFilm = new TextureFilm(texture, 6, 2);
				normalAnim = new Animation(1, false).frames(normalFilm, 0);
			}
			anim = normalAnim;
			play(anim, true);
		} else if (kind == FROST) {
			if (frostFilm == null) {
				frostFilm = new TextureFilm(texture, 84, 9);
				frostAnim = new Animation(24, false).frames(frostFilm, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
			}
			anim = frostAnim;
			play(anim, true);
			scale.set(ELEMENT_SCALE, ELEMENT_SCALE);
		} else {
			if (fireFilm == null) {
				fireFilm = new TextureFilm(texture, 68, 9);
				fireAnim = new Animation(24, false).frames(fireFilm, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9);
			}
			anim = fireAnim;
			play(anim, true);
			scale.set(ELEMENT_SCALE, ELEMENT_SCALE);
		}
	}

	private static String textureFor(int kind) {
		if (kind == FROST) return Assets.Effects.ICE_BULLET;
		if (kind == FIRE)  return Assets.Effects.FIRE_BULLET;
		return Assets.Effects.NORMAL_BULLET;
	}

	public void reset(PointF from, PointF to) {
		reset(from, to, null);
	}

	public void reset(PointF from, PointF to, com.watabou.utils.Callback onArrive) {
		revive();
		visible = true;
		alpha(1f);
		play(anim, true);
		this.onArrive = onArrive;

		start = from.clone();
		delta = PointF.diff(to, from);
		duration = Math.max(0.12f, (float)Math.sqrt(delta.x * delta.x + delta.y * delta.y) / SPEED);
		//注意：Game.elapsed 是“每帧增量”，不是累计时间；必须用 Game.timeTotal
		startTime = Game.timeTotal;

		float heading = (float)Math.toDegrees(Math.atan2(delta.y, delta.x));
		if (delta.x >= 0f) {
			// 原图头朝左 → 镜像后头朝右，再按航向旋转
			flipHorizontal = true;
			angle = heading;
		} else {
			// 保持头朝左，旋转到航向
			flipHorizontal = false;
			angle = heading - 180f;
		}

		//watabou Image 的缩放以 (x,y) 左上角为基准、旋转以 origin 为轴：
		//origin 必须设为「缩放后半宽/半高」，定位也用同一基准，视觉中心才正好落在轨迹点上。
		//此前用未缩放 width/2 做原点与定位，冰/火弹缩放 0.3 后中心偏移近 30px 且随航向旋转（BUG 13）
		origin.set(width() * scale.x / 2f, height() * scale.y / 2f);
		x = from.x - width() * scale.x / 2f;
		y = from.y - height() * scale.y / 2f;
	}

	@Override
	public void update() {
		super.update();

		if (start == null) {
			return;
		}
		float p = (Game.timeTotal - startTime) / duration;
		if (p >= 1f) {
			killAndErase();
			if (onArrive != null) {
				com.watabou.utils.Callback cb = onArrive;
				onArrive = null; //只触发一次，防重复结算
				cb.call();
			}
			return;
		}
		x = start.x + delta.x * p - width() * scale.x / 2f;
		y = start.y + delta.y * p - height() * scale.y / 2f;
	}
}