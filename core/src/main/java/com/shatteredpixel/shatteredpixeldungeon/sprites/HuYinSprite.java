package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HuYin;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.RectF;

public class HuYinSprite extends MobSprite {

	private static final int FRAME_WIDTH = 112;
	private static final int FRAME_HEIGHT = 80;
	private static final int COLUMNS = 7;

	private final Animation[] idles;
	private final Animation[] moves;
	private final Animation[] attacks;
	private final Animation[] deaths;
	private final Animation[] transitions;
	private int phase;

	public HuYinSprite() {
		this(1);
	}

	public HuYinSprite(int phase) {
		perspectiveRaise = 2 / 16f;
		texture(Assets.Sprites.HU_YIN);
		TextureFilm frames = new TextureFilm(texture, FRAME_WIDTH, FRAME_HEIGHT);

		idles = new Animation[]{
				animation(frames, 8, true, 0, 7),
				animation(frames, 5, true, 5, 2),
				new Animation(1, true).frames(frames, 9 * COLUMNS + 3)
		};
		moves = new Animation[]{
				animation(frames, 9, true, 1, 7),
				animation(frames, 9, true, 6, 4),
				animation(frames, 12, true, 10, 6)
		};
		attacks = new Animation[]{
				animation(frames, 11, false, 2, 7),
				animation(frames, 11, false, 7, 5),
				animation(frames, 11, false, 11, 6)
		};
		deaths = new Animation[]{
				animation(frames, 5, false, 3, 2),
				animation(frames, 5, false, 8, 2),
				new Animation(9, false).frames(frames,
						66, 65, 64, 63,         // Demon to wrath
						33, 32, 31, 30, 29, 28, // Wrath to mercy
						21, 22)                // Mercy kneels
		};
		transitions = new Animation[]{
				animation(frames, 9, false, 4, 6),
				animation(frames, 8, false, 9, 4)
		};
		setPhase(phase);
		idle();
	}

	private static Animation animation(TextureFilm frames, int fps, boolean loop, int row, int count) {
		RectF[] cells = new RectF[count];
		for (int i = 0; i < count; i++) cells[i] = frames.get(row * COLUMNS + i);
		return new Animation(fps, loop).frames(cells);
	}

	private void setPhase(int newPhase) {
		phase = newPhase;
		idle = idles[phase - 1];
		run = moves[phase - 1];
		attack = attacks[phase - 1];
		zap = attack.clone();
		die = deaths[phase - 1];
	}

	public Image portrait() {
		Image portrait = new Image(this);
		SpriteFit.fit(portrait, 24f);
		return portrait;
	}

	@Override
	public void link(Char ch) {
		super.link(ch);
		renderShadow = false;
	}

	@Override
	public void update() {
		updatePhase();
		super.update();
	}

	@Override
	public synchronized void die() {
		if (ch instanceof HuYin) die = deaths[((HuYin) ch).phase() - 1];
		super.die();
	}

	private synchronized void updatePhase() {
		if (!(ch instanceof HuYin) || !ch.isAlive() || isMoving) return;
		if (curAnim != idle && curAnim != run && !finished) return;
		int currentPhase = ((HuYin) ch).phase();
		if (phase != currentPhase) {
			boolean changedOnePhase = currentPhase == phase + 1;
			setPhase(currentPhase);
			play(changedOnePhase ? transitions[currentPhase - 2] : idle);
		}
	}

	@Override
	public synchronized void onComplete(Animation anim) {
		if (anim == transitions[0] || anim == transitions[1]) {
			idle();
		} else {
			super.onComplete(anim);
			if (anim == attack) updatePhase();
		}
	}
}
