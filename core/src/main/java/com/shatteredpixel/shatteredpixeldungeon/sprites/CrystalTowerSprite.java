/*
 * 虾哥地牢 · 机关师：破碎水晶塔精灵。
 *
 * tower_crystal.png 480×460/帧；3 个等级各 1 帧静态塔身（塔身静止，蓄力/激光走独立特效，
 * 与参考工程及家园场景口径一致）。2026-11-24 起正式接入 CrystalTower。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.actors.engineer.Tower;
import com.watabou.utils.PointF;

public class CrystalTowerSprite extends ElfTowerSprite {

	/** 各等级水晶尖端在帧内的归一化坐标（与家园场景 HomeBuildingArt.CRYSTAL_TIP 同源实测值）。 */
	private static final float[] TIP_FX = {0.4875f, 0.5021f, 0.5021f};
	private static final float[] TIP_FY = {0.0435f, 0.0326f, 0.0565f};

	public CrystalTowerSprite(){
		super( "sprites/elfdefense/tower_crystal.png", 480, 460, 0, 1f );
	}

	/** 激光起点 = 当前等级水晶尖端的世界坐标（ElfTowerSprite 缩放后本体从 (x,y) 起绘）。 */
	public PointF laserTip(){
		int idx = Math.max( 0, Math.min( 2, levelOf( ch ) - 1 ) );
		float s = Math.max( 0.0001f, scale.x );
		return new PointF( x + width * s * TIP_FX[idx], y + height * s * TIP_FY[idx] );
	}
}
