/*
 * 末影人精灵（EndermanSprite）：
 * 贴图 enderman.png：204x20，帧格 12x20 → 17 帧
 *   0~1 idle / 2~5 run / 6~9 attack / 10~13 die / 14~16 teleport（虚空溶解→重聚）
 * 传送动画为一次性播放，播完自动回到 idle（见 onComplete 覆写）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

public class EndermanSprite extends MobSprite {

	/** 传送动画（帧 14~16）。 */
	private final Animation teleportAnim;

	public EndermanSprite() {
		super();

		texture( Assets.Sprites.ENDERMAN );

		TextureFilm frames = hdFilm(12, 20, 2);

		idle = new Animation( 2, true );
		idle.frames( frames, 0, 1 );

		run = new Animation( 8, true );
		run.frames( frames, 2, 3, 4, 5 );

		attack = new Animation( 14, false );
		attack.frames( frames, 6, 7, 8, 9 );

		die = new Animation( 10, false );
		die.frames( frames, 10, 11, 12, 13 );

		teleportAnim = new Animation( 9, false );
		teleportAnim.frames( frames, 14, 15, 16 );

		play( idle );
	}

	/** 播放一次性传送动画。 */
	public void playTeleport() {
		play( teleportAnim );
	}

	@Override
	public synchronized void onComplete( Animation anim ) {
		super.onComplete( anim );
		if (anim == teleportAnim) {
			play( idle );
		}
	}

	@Override
	public int blood() {
		return 0xFF6A2E9E;	//末影紫血
	}
}
