package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Pucci;
import com.watabou.noosa.Game;
import com.watabou.noosa.Image;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.RectF;

/**
 * 第五阶段 BOSS「普奇（72×72）/ 天堂制造（84×84）」双阶段精灵。
 */
public class PucciSprite extends MobSprite {

	private static final int P1_SIZE = 72;
	private static final int P2_SIZE = 84;
	private static final int COLS = 4;

	private Animation ascend;
	private int spritePhase = Pucci.PHASE_1;
	private boolean ascending = false;
	private float ascendElapsed = 0f;
	private float baseYOffset = 0f;
	private boolean stealthHidden = false;

	public PucciSprite() {
		this(Pucci.PHASE_1);
	}

	public PucciSprite(int phase) {
		super();
		if (phase == Pucci.PHASE_2) {
			buildPhase2();
		} else {
			buildPhase1();
		}
	}

	private void buildPhase1() {
		spritePhase = Pucci.PHASE_1;
		perspectiveRaise = 2 / 16f;
		texture(Assets.Sprites.PUCCI);
		TextureFilm frames = new TextureFilm(texture, P1_SIZE, P1_SIZE);

		idle = anim(frames, 6, true, 0, 4);
		run = anim(frames, 10, true, 1, 4);
		attack = anim(frames, 12, false, 2, 4);
		zap = anim(frames, 9, false, 3, 4);
		ascend = anim(frames, 5, false, 4, 4);
		die = anim(frames, 8, false, 4, 4);

		scale.set(0.46f, 0.46f);
		origin.set(P1_SIZE * 0.5f, P1_SIZE - 4f);
		idle();
	}

	private void buildPhase2() {
		spritePhase = Pucci.PHASE_2;
		perspectiveRaise = 2 / 16f;
		texture(Assets.Sprites.MADE_IN_HEAVEN);
		TextureFilm frames = new TextureFilm(texture, P2_SIZE, P2_SIZE);

		idle = anim(frames, 8, true, 0, 4);
		run = anim(frames, 14, true, 1, 4);
		attack = anim(frames, 14, false, 2, 4);
		zap = attack.clone();
		die = anim(frames, 8, false, 3, 4);
		ascend = null;

		scale.set(0.48f, 0.48f);
		origin.set(P2_SIZE * 0.5f, P2_SIZE - 4f);
		idle();
	}

	private static Animation anim(TextureFilm frames, int fps, boolean loop, int row, int count) {
		RectF[] rects = new RectF[count];
		for (int i = 0; i < count; i++) {
			rects[i] = frames.get(row * COLS + i);
		}
		return new Animation(fps, loop).frames(rects);
	}

	public Image portrait() {
		Image portrait = new Image(this);
		portrait.origin.set(0, 0);
		SpriteFit.fit(portrait, 24f);
		return portrait;
	}

	@Override
	public void link(Char ch) {
		super.link(ch);
		renderShadow = false;
		if (ch instanceof Pucci && ((Pucci) ch).phase() == Pucci.PHASE_2 && spritePhase != Pucci.PHASE_2) {
			buildPhase2();
			place(ch.pos);
		}
		if (ch instanceof Pucci && ((Pucci) ch).isStealthed()) {
			stealthHidden = true;
			visible = false;
			alpha(0f);
		}
	}

	/** 一阶段→二阶段演出：飘起空中并逐步转为纯白剪影。 */
	public void playAscend() {
		if (spritePhase != Pucci.PHASE_1) return;
		ascending = true;
		ascendElapsed = 0f;
		baseYOffset = y;
		if (ascend != null) {
			play(ascend, true);
		}
	}

	/** 破茧完成：切换至二阶段「天堂制造」精灵。 */
	public void switchToPhase2() {
		ascending = false;
		resetColor();
		if (spritePhase != Pucci.PHASE_2) {
			buildPhase2();
			if (ch != null) {
				place(ch.pos);
			}
		}
		idle();
	}

	@Override
	public void update() {
		if (ch instanceof Pucci) {
			Pucci p = (Pucci) ch;
			if (p.phase() == Pucci.PHASE_2 && spritePhase != Pucci.PHASE_2) {
				switchToPhase2();
			}
			boolean stealthed = p.isStealthed();
			if (stealthed && !stealthHidden) {
				stealthHidden = true;
				visible = false;
				alpha(0f);
			} else if (!stealthed && stealthHidden) {
				stealthHidden = false;
				visible = true;
				resetColor();
			}
			if (ascending && spritePhase == Pucci.PHASE_1) {
				ascendElapsed += Game.elapsed;
				float k = Math.min(1f, ascendElapsed / 1.1f);
				y = baseYOffset - 18f * k;
				float tint = k;
				brightness(1f + tint * 1.4f);
			}
		}
		super.update();
	}

	@Override
	public synchronized void die() {
		if (ch instanceof Pucci && ((Pucci) ch).phase() == Pucci.PHASE_1) {
			return;
		}
		super.die();
	}

	/** 二阶段角落本体神父精灵（沿用一阶段普奇外形）。 */
	public static class PriestBodySprite extends PucciSprite {
		public PriestBodySprite() {
			super(Pucci.PHASE_1);
		}
	}

	/** 二阶段残血分裂镜像精灵（天堂制造半透明青白残影）。 */
	public static class CloneSprite extends PucciSprite {
		public CloneSprite() {
			super(Pucci.PHASE_2);
			tint(0.55f, 0.90f, 1.0f, 0.45f);
			alpha(0.76f);
		}

		@Override
		public void resetColor() {
			super.resetColor();
			tint(0.55f, 0.90f, 1.0f, 0.45f);
			alpha(0.76f);
		}
	}
}
