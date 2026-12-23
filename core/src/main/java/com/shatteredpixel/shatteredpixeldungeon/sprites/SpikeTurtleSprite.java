/*
 * 繁花/战火世界（17~19层）新基础怪：刺龟精灵。
 * 贴图 spike_turtle.png 为两排（16×16 帧格）：
 *   上排帧0-15  = 苏醒态（0-3待机 / 4-7移动 / 8-11咬击 / 12-15死亡·翻壳）
 *   下排帧16-31 = 缩壳沉睡态（16-19待机呼吸 / 20-23挪动 / 24-27受击 / 28-31翻壳）
 * 沉睡（缩壳）时切换为下排帧集，苏醒后切回上排（照 ShieldedGuardSprite 的帧段切换范式）。
 */

package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.SpikeTurtle;
import com.watabou.noosa.TextureFilm;

public class SpikeTurtleSprite extends MobSprite {

	//沉睡（缩壳）段起始帧号（下排 = 16）
	public static final int SLEEP_OFFSET = 16;

	private boolean sleeping = false;

	public SpikeTurtleSprite() {
		super();

		texture( Assets.Sprites.SPIKE_TURTLE );

		buildAnimations( false );

		play( idle );
	}

	/** 按 c 偏移重建四态动画：c = 0 苏醒态；c = 16 缩壳沉睡态 */
	private void buildAnimations( boolean sleepRow ) {
		int c = sleepRow ? SLEEP_OFFSET : 0;

		TextureFilm frames = new TextureFilm( texture, 16, 16 );

		idle = new Animation( 3, true );
		idle.frames( frames, 0+c, 1+c, 2+c, 3+c );

		run = new Animation( 12, true );
		run.frames( frames, 4+c, 5+c, 6+c, 7+c );

		attack = new Animation( 10, false );
		attack.frames( frames, 8+c, 9+c, 10+c, 11+c );

		die = new Animation( 10, false );
		die.frames( frames, 12+c, 13+c, 14+c, 15+c );
	}

	@Override
	public void link( Char ch ) {
		super.link( ch );
		if (ch instanceof SpikeTurtle) {
			sleeping = ((SpikeTurtle) ch).isShelled();
			buildAnimations( sleeping );
		}
	}

	@Override
	public void update() {
		//沉睡/苏醒切换外观（状态变化时重建帧集并回到待机）
		//注意：攻击/死亡等"非循环动画"播放期间绝不能换帧集——play(idle) 会把正在播的动画
		//换成循环 idle，该动画的 onComplete 永不触发 → 引擎等不到本回合的结束回调
		//（ch.onAttackComplete → next()）→ current 一直非空 → 整局卡死。
		//因此非循环动画未播完时，本帧先不切，等它播完（onComplete 里已 idle()）再切。
		if (ch instanceof SpikeTurtle) {
			boolean s = ((SpikeTurtle) ch).isShelled();
			boolean animBusy = curAnim != null && !curAnim.looped && !finished;
			if (s != sleeping && !animBusy) {
				sleeping = s;
				buildAnimations( sleeping );
				play( idle );
			}
		}
		super.update();
	}
}