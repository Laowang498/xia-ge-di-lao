package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.watabou.noosa.Camera;
import com.watabou.noosa.TextureFilm;

/** 原生48像素，1/3显示保留原精灵16像素的世界坐标、阴影、点击区域和脚底锚点。 */
public abstract class FlowerVisitorSprite extends MobSprite {

	public static final class Herbalist extends FlowerVisitorSprite {
		public Herbalist() { super(Assets.Sprites.FLOWER_HERBALIST); }
	}

	public static final class Falconer extends FlowerVisitorSprite {
		public Falconer() { super(Assets.Sprites.FLOWER_FALCONER); }
	}

	public static final class Archivist extends FlowerVisitorSprite {
		public Archivist() { super(Assets.Sprites.FLOWER_ARCHIVIST); }
	}

	private final Animation talk;
	private final Animation flourish;
	private Greeting greeting;

	private FlowerVisitorSprite(String path) {
		texture(path);
		TextureFilm atlas = new TextureFilm(texture, 48, 48);
		scale.set(1f / 3f);
		idle = clip(atlas, 0, 8, 0.20f, true);
		run = clip(atlas, 8, 8, 0.10f, true);
		talk = clip(atlas, 16, 8, 0.15f, false);
		flourish = clip(atlas, 24, 16, 0.12f, false);
		// 仅作友方单位通用路径的安全回退，和问候演出区分，不能误触战斗回调。
		attack = clip(atlas, 16, 3, 0.10f, false);
		operate = clip(atlas, 16, 3, 0.10f, false);
		die = clip(atlas, 6, 1, 0.10f, false);
		play(idle);
	}

	private static Animation clip(TextureFilm atlas, int first, int count, float delay, boolean loop) {
		Object[] indices = new Object[count];
		for (int i = 0; i < count; i++) indices[i] = first + i;
		Animation animation = new Animation(1, loop).frames(atlas, indices);
		animation.delay = delay;
		return animation;
	}

	/** 只从渲染线程发起，不消耗回合；换位或死亡可以打断演出。 */
	public synchronized void greet(int heroCell, String message) {
		if (ch == null || !visible) return;
		if (curAnim == idle) {
			turnTo(ch.pos, heroCell);
			play(talk);
		}
		// 同一套飘字、颜色和原句。仅调整本条文本的缩放及落点，避免近镜头或竖屏切字。
		Camera view = Camera.main;
		float cx = x + width() / 2f;
		if (view == null || cx < view.scroll.x || cx > view.scroll.x + view.width
				|| y + height() < view.scroll.y || y > view.scroll.y + view.height) return;
		if (greeting == null) {
			greeting = new Greeting();
			GameScene.effect(greeting);
		}
		greeting.showAt(cx, y, message);
	}

	// 只复用本来客的一条文字；缩放或旋屏时实时收窄，避免影响公用伤害飘字池。
	private static final class Greeting extends FloatingText {
		private float center;
		private int viewport;

		void showAt(float cx, float top, String message) {
			center = cx;
			reset(cx, top, message, 0xAEF0A0, FloatingText.NO_ICON, false);
			viewport = -1;
			fit(top - 1);
		}

		@Override
		public void update() {
			super.update();
			if (alive) fit(top() + height());
		}

		private void fit(float bottom) {
			Camera view = Camera.main;
			if (view == null) return;
			if (viewport != view.width) {
				viewport = view.width;
				float limit = Math.max(1f, viewport - 8f);
				zoom(1f / PixelScene.defaultZoom);
				if (width() > limit) zoom(limit / width() / PixelScene.defaultZoom);
			}
			float edge = view.scroll.x;
			if (center < edge || center > edge + viewport) {
				kill();
				return;
			}
			float left = Math.max(edge + 4, Math.min(center - width()/2f, edge + viewport - 4 - width()));
			setPos(PixelScene.align(view, left), Math.max(view.scroll.y + 6, bottom - height()));
		}
	}

	@Override
	public synchronized void onComplete(Animation animation) {
		if (animation == talk) play(flourish);
		else if (animation == flourish || (animation == run && !isMoving)) idle();
		else super.onComplete(animation);
	}
}
