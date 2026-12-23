/*
 * Shattered Pixel Dungeon
 * Copyright (C) 2014-2026 Evan Debenham
 *
 * 最终演出·「终局？」血字
 *
 * 屏幕空间 Group（uiCamera）：
 *  - 全屏 PointerArea 拦截输入（约 2.9 秒），避免演出期间误触移动；
 *  - 半透明黑色压暗层；
 *  - 暗红文字 + 深色偏移阴影 + 文字底缘持续下落的血滴粒子。
 */

package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.levels.HallsBossLevel;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.gltextures.TextureCache;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.PointerArea;
import com.watabou.noosa.SkinnedBlock;
import com.watabou.noosa.particles.Emitter;
import com.watabou.noosa.particles.PixelParticle;
import com.watabou.utils.Random;

public class FinaleQuestionBanner extends Group {

	private static final float FADE_IN  = 0.40f;
	private static final float FADE_OUT = 0.45f;

	private final float screenW;
	private final float screenH;
	private final float hold;

	private final SkinnedBlock shade;
	private final RenderedTextBlock shadow;
	private final RenderedTextBlock text;
	private final Emitter drip;
	private PointerArea blocker;

	private float t = 0f;

	public FinaleQuestionBanner(float screenW, float screenH) {
		this(screenW, screenH, Messages.get(HallsBossLevel.class, "finale_question"),
				0xB01818, 2.00f, true);
	}

	/**
	 * 通用全屏文字横幅：30层占位BOSS的「我还没做好」也复用本类（无血滴）。
	 */
	public FinaleQuestionBanner(float screenW, float screenH, String message, int color,
								float hold, boolean bloodDrip) {
		super();
		camera = PixelScene.uiCamera;

		this.screenW = screenW;
		this.screenH = screenH;
		this.hold = hold;

		//输入拦截：演出期间点击不落到角色/场景
		blocker = new PointerArea(0, 0, screenW, screenH) {
			@Override
			protected void onClick(com.watabou.input.PointerEvent event) {
				//no-op：吃掉本次点击
			}
		};
		blocker.camera = PixelScene.uiCamera;
		add(blocker);

		//压暗背景，保证文字可读
		shade = new SkinnedBlock(screenW, screenH, TextureCache.createSolid(0x8C000000));
		shade.alpha(0f);
		add(shade);

		shadow = PixelScene.renderTextBlock(message, 24);
		shadow.hardlight(0x2A0000);
		add(shadow);

		text = PixelScene.renderTextBlock(message, 24);
		text.hardlight(color);
		add(text);

		float cx = screenW / 2f;
		float cy = screenH * 0.46f;
		float textX = cx - text.width() / 2f;
		float textY = cy - text.height() / 2f;
		shadow.setPos(textX + 1f, textY + 1f);
		PixelScene.align(shadow);
		text.setPos(textX, textY);
		PixelScene.align(text);

		shadow.alpha(0f);
		text.alpha(0f);

		if (bloodDrip) {
			//血滴：从文字底缘持续下落
			drip = new Emitter();
			drip.pos(textX, textY + text.height() - 1f, text.width(), 0);
			drip.pour(Drip.FACTORY, 0.075f);
			drip.autoKill = false;
			add(drip);
		} else {
			drip = null;
		}
	}

	@Override
	public void update() {
		super.update();

		t += Game.elapsed;

		if (t < FADE_IN) {
			float p = t / FADE_IN;
			shade.alpha(p);
			shadow.alpha(p * 0.8f);
			text.alpha(p);
		} else if (t < FADE_IN + hold) {
			shade.alpha(1f);
			shadow.alpha(0.8f);
			//轻微脉动，像血在字里流动
			text.alpha(0.86f + 0.14f * (float) Math.abs(Math.sin((t - FADE_IN) * 3.2f)));
		} else if (t < FADE_IN + hold + FADE_OUT) {
			float p = (t - FADE_IN - hold) / FADE_OUT;
			shade.alpha(1f - p);
			shadow.alpha(0.8f * (1f - p));
			text.alpha(1f - p);
		} else {
			//先关闭输入拦截再销毁：避免极端情况下拦截层多存活一帧，玩家点按钮无响应。
			if (blocker != null) blocker.active = false;
			if (drip != null) {
				drip.on = false;
			}
			killAndErase();
		}
	}

	/** 血滴：小尺寸、暗红、加速度下落、快速淡出。 */
	public static class Drip extends PixelParticle {

		public static final Emitter.Factory FACTORY = new Emitter.Factory() {
			@Override
			public void emit(Emitter emitter, int index, float x, float y) {
				((Drip) emitter.recycle(Drip.class)).reset(x, y);
			}
		};

		public Drip() {
			super();
			color(0xA81010);
			lifespan = 1.05f;
			acc.set(0, 130);
		}

		public void reset(float x, float y) {
			revive();
			this.x = x;
			this.y = y;
			left = lifespan;
			size = 1 + Random.Int(2);
			speed.set(Random.Float(-4, 4), Random.Float(8, 22));
		}

		@Override
		public void update() {
			super.update();
			float p = left / lifespan;
			am = p > 0.85f ? (1 - p) * 6.6f : 1f;
		}
	}
}
