/*
 * 水晶先锋精灵：32×32 帧，横向 18 帧图集（576×32 RGBA）。
 * 帧段与水晶先锋候选贴图保持一致：待机 0,1,0,2；移动 3~6；
 * 攻击/射线 7~9；钻地 10~11；出土 12~13；死亡 14~15；
 * 水晶反射防御 16（持续期间保持）；水晶反射解除 17 → 0，播完回待机。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CrystalVanguard;
import com.watabou.noosa.TextureFilm;

public class CrystalVanguardSprite extends MobSprite {

	private Animation burrow;
	private Animation emerge;
	private Animation reflect;
	private Animation reflectEnd;

	/** 当前是否停在反射防御姿势（只在状态切换时重播动画）。 */
	private boolean reflecting = false;

	public CrystalVanguardSprite() {
		super();

		texture( Assets.Sprites.CRYSTAL_VANGUARD );

		TextureFilm frames = new TextureFilm( texture, 32, 32 );

		idle = new Animation( 5, true );
		idle.frames( frames, 0, 1, 0, 2 );

		run = new Animation( 12, true );
		run.frames( frames, 3, 4, 5, 6 );

		attack = new Animation( 12, false );
		attack.frames( frames, 7, 8, 9 );
		zap = attack.clone();

		burrow = new Animation( 10, false );
		burrow.frames( frames, 10, 11 );

		emerge = new Animation( 10, false );
		emerge.frames( frames, 12, 13 );

		die = new Animation( 10, false );
		die.frames( frames, 14, 15 );

		//整身结晶防御：单帧定格（looped 才能一直保持在第 16 帧）
		reflect = new Animation( 5, true );
		reflect.frames( frames, 16 );

		//晶壳展开：17 过渡到待机帧 0，播完回待机
		reflectEnd = new Animation( 10, false );
		reflectEnd.frames( frames, 17, 0 );

		play( idle );
	}

	public void playBurrow() {
		play( burrow );
	}

	public void playEmerge() {
		play( emerge );
	}

	@Override
	public void update() {
		if (ch instanceof CrystalVanguard) {
			CrystalVanguard boss = (CrystalVanguard) ch;
			if (boss.isBurrowed()) {
				visible = false;
			}
			syncReflectPose( boss.isReflecting() );
		}
		super.update();
	}

	/** 反射状态切换：进入时切到防御帧 16，解除时播 17→0 再回待机。 */
	private void syncReflectPose( boolean on ) {
		if (on == reflecting) return;
		reflecting = on;
		if (on) {
			play( reflect );
		} else if (curAnim == reflect) {
			play( reflectEnd );
		}
	}

	@Override
	public void onComplete( Animation anim ) {
		if (anim == reflectEnd) {
			idle();
		}
		super.onComplete( anim );
	}

	@Override
	public int blood() {
		return 0xFFA8E0FC;
	}
}
