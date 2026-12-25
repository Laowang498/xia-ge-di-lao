package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;

/**
 * 第五阶段 BOSS「龙泉驿巨龙」精灵（90×90px，6 列 × 7 行 = 42 帧）。
 * 帧序：
 *   Row 0 (0-5):   idle（呼吸待机）
 *   Row 1 (6-11):  run（重步移动）
 *   Row 2 (12-17): attack / breath（吐息/攻击：蓄力→喷射→收招）
 *   Row 3 (18-23): fly（振翅飞行：升降重心与翼膜循环）
 *   Row 4 (24-29): die（倒地消散）
 *   Row 5 (30-35): roar（血脉/开场怒吼）
 *   Row 6 (36-41): slam（震地双爪拍击）
 */
public class LongquanyiDragonSprite extends MobSprite {

	public static final int FRAME_W = 90;
	public static final int FRAME_H = 90;
	private static final int COLS = 6;

	public Animation fly;
	public Animation roar;
	public Animation slam;

	public LongquanyiDragonSprite() {
		super();

		perspectiveRaise = 2 / 16f;
		texture(Assets.Sprites.LONGQUANYI_DRAGON);

		TextureFilm frames = new TextureFilm(texture, FRAME_W, FRAME_H);

		idle = new Animation(7, true);
		idle.frames(frames, 0, 1, 2, 3, 4, 5);

		run = new Animation(9, true);
		run.frames(frames, 6, 7, 8, 9, 10, 11);

		attack = new Animation(10, false);
		attack.frames(frames, 12, 13, 14, 15, 16, 17);

		zap = attack.clone();

		fly = new Animation(9, true);
		fly.frames(frames, 18, 19, 20, 21, 22, 23);

		die = new Animation(8, false);
		die.frames(frames, 24, 25, 26, 27, 28, 29);

		roar = new Animation(9, false);
		roar.frames(frames, 30, 31, 32, 33, 34, 35);

		slam = new Animation(9, false);
		slam.frames(frames, 36, 37, 38, 39, 40, 41);

		scale.set(0.75f, 0.75f);
		origin.set(FRAME_W * 0.5f, FRAME_H - 6f);
		play(idle);
	}

	@Override
	public void link(Char ch) {
		super.link(ch);
		renderShadow = false; // 阴影已绘制在帧内
	}

	public Image portrait() {
		Image portrait = new Image(this);
		portrait.origin.set(0, 0);
		SpriteFit.fit(portrait, 24f);
		return portrait;
	}

	@Override
	public int blood() {
		return 0xFF3DA67E;
	}

	public void playFlyAnim() {
		play(fly);
	}

	public void playRoarAnim() {
		play(roar);
	}

	public void playSlamAnim() {
		play(slam);
	}

	public void playBreathAnim() {
		play(attack);
	}

	public void playIdleAnim() {
		play(idle);
	}

	@Override
	public void onComplete(Animation anim) {
		if (anim == roar || anim == slam || anim == attack) {
			if (ch != null && ch.flying) {
				play(fly);
			} else {
				play(idle);
			}
			return;
		}
		super.onComplete(anim);
	}
}
