/*
 * 虾哥地牢 · 死亡弹幕「散射魔弹」纯视觉特效。
 *
 * 弹道：从法师身边随机/轮换的 8 个方向之一向外飞出一段距离，
 * 然后锁定目标当前位置进行追踪；若目标死亡/移除/切场景，则沿最后已知位置飞完并淡出。
 *
 * 注意：这是纯视觉层，伤害在 BarrageState 发射时已结算；
 * 因此目标丢失不会影响伤害，也不会产生空指针。
 */

package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.Halo;
import com.watabou.utils.PointF;
import com.watabou.utils.Random;

public class ScatterMissileFx extends Halo {

	/** 向外飞出的时长（真实秒）。 */
	private static final float OUT_TIME = 0.16f;
	/** 锁定目标后的追踪时长（真实秒）。 */
	private static final float HOME_TIME = 0.26f;
	/** 向外飞出的距离（像素）。 */
	private static final float OUT_DIST = 46f;

	private final CharSprite source;
	private final Char target;
	private final PointF start;
	private final PointF outPos;
	private final PointF lastTargetPos;

	private float elapsed = 0f;

	/** 生成一枚散射魔弹（纯视觉）。 */
	public static void spawn( Hero hero, Char target, int dirIndex ){
		if (hero == null || hero.sprite == null || hero.sprite.parent == null) return;
		GameScene.effect( new ScatterMissileFx( hero.sprite, target, dirIndex ) );
	}

	private ScatterMissileFx( CharSprite source, Char target, int dirIndex ){
		super( 5f, 0xCC88FF, 0.85f );

		this.source = source;
		this.target = target;
		this.start = source != null ? source.center() : new PointF();

		//8 方向之一，附加少量角度扰动，避免完全机械
		float angle = (float)(Math.PI * 2f * (dirIndex % 8) / 8f) + Random.Float( -0.14f, 0.14f );
		this.outPos = new PointF(
				start.x + (float)Math.cos( angle ) * OUT_DIST,
				start.y + (float)Math.sin( angle ) * OUT_DIST * 0.72f );

		PointF dest = start;
		CharSprite ts = target != null ? target.sprite : null;
		if (ts != null && ts.parent != null){
			dest = ts.center();
		}
		this.lastTargetPos = new PointF( dest );

		point( start.x, start.y );
		am = -0.22f;
		aa = +0.22f;
	}

	@Override
	public void update(){
		super.update();

		elapsed += Game.elapsed;

		//目标可能已死亡/被移除/换场景：只沿最后已知位置飞，绝不访问失效 sprite
		PointF dest = lastTargetPos;
		if (target != null && target.isAlive() && target.sprite != null && target.sprite.parent != null){
			dest = target.sprite.center();
			lastTargetPos.set( dest.x, dest.y );
		}

		float x;
		float y;
		if (elapsed < OUT_TIME){
			//向外散开：先快后慢
			float t = Math.max( 0f, elapsed / OUT_TIME );
			float ease = 1f - (1f - t) * (1f - t);
			x = start.x + (outPos.x - start.x) * ease;
			y = start.y + (outPos.y - start.y) * ease;
			radius( 5f + 2f * t );
			alpha( 0.85f );
		} else {
			//锁定目标：先慢后快
			float t = Math.min( 1f, (elapsed - OUT_TIME) / HOME_TIME );
			float ease = t * t;
			x = outPos.x + (dest.x - outPos.x) * ease;
			y = outPos.y + (dest.y - outPos.y) * ease;
			radius( 7f - 3f * t );
			alpha( 0.9f - 0.35f * t );
		}

		point( x, y );

		if (elapsed >= OUT_TIME + HOME_TIME){
			killAndErase();
		}
	}
}
