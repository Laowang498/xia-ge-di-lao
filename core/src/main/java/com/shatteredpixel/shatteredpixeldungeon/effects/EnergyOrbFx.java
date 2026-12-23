/*
 * 虾哥地牢 · 死亡弹幕「蓄爆」能量球特效。
 * 纯代码绘制（Halo 渐变圆），随累计实际伤害变大；不依赖任何外部美术资源。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Halo;
import com.watabou.utils.PointF;

public class EnergyOrbFx extends Halo {

	private final CharSprite target;

	public EnergyOrbFx( CharSprite sprite ){
		super( 4f, 0xCC88FF, 0.45f );
		target = sprite;
		am = -0.15f;
		aa = +0.15f;
	}

	/** 按累计伤害更新球体大小与亮度（4~18 像素半径）。 */
	public void setDamage( float damage ){
		float d = Math.max( 0f, damage );
		radius( 4f + Math.min( 14f, d * 0.15f ) );
		alpha( Math.min( 0.85f, 0.35f + d * 0.004f ) );
	}

	@Override
	public void update(){
		super.update();
		if (target != null && target.parent != null){
			PointF p = target.center();
			point( p.x, p.y );
		} else {
			killAndErase();
		}
	}

	/** 引爆/结束时立即移除。 */
	public void putOut(){
		killAndErase();
	}
}
