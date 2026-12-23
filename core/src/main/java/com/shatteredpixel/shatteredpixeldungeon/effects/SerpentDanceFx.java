package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.Game;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.utils.RectF;

public class SerpentDanceFx extends MovieClip {

	private static final int WIDTH = 64;
	private static final int HEIGHT = 56;
	private static final int FRAMES = 23;
	private static final int FRONT_OFFSET = 25;
	private static final int PIVOT_X = 32;
	private static final int PIVOT_Y = 43;

	private SerpentDanceFx(String asset, int frameOffset, float x, float y) {
		super(asset);
		TextureFilm frames = new TextureFilm(texture, WIDTH, HEIGHT);
		//注意：不能把 int[] 直接传给 Animation.frames(TextureFilm, Object...)，
		//可变参数会把整个 int[] 当成一个对象，导致 film.get(int[]) 返回 null，play() 空指针。
		RectF fallback = frames.get(0);
		if (fallback == null) {
			//贴图缺失或尺寸不足一帧：直接拒绝创建，绝不能把 null 帧交给 MovieClip.play
			throw new IllegalStateException("serpent dance texture has no frames: " + asset);
		}
		RectF[] sequence = new RectF[FRAMES];
		for (int i = 0; i < FRAMES; i++) {
			RectF frame = frames.get(frameOffset + i);
			sequence[i] = frame != null ? frame : fallback;
		}
		this.x = x - PIVOT_X;
		this.y = y - PIVOT_Y;
		play(new Animation(30, false).frames(sequence));
	}

	public static void show(Hero hero, boolean golden) {
		if (Game.instance == null || !(Game.scene() instanceof GameScene) || hero.sprite == null || hero.sprite.parent == null) return;
		try {
			float x = hero.sprite.x + hero.sprite.width() / 2;
			float y = hero.sprite.y + hero.sprite.height();
			String asset = golden ? Assets.Sprites.GOLDEN_SERPENT_DANCE : Assets.Sprites.SERPENT_DANCE;
			//先全部创建成功再挂场景，避免资源异常时只挂上半套特效
			SerpentDanceFx floor = new SerpentDanceFx(asset, 0, x, y);
			SerpentDanceFx front = new SerpentDanceFx(asset, FRONT_OFFSET, x, y);
			GameScene.floorEffect(floor);
			GameScene.effect(front);
		} catch (Throwable t) {
			//纯表现特效异常不允许拖垮渲染线程（2026-12-08 蛇舞 NPE 崩溃）：跳过本次特效即可
			com.watabou.utils.DeviceCompat.log("SerpentDanceFx", "effect skipped: " + t);
		}
	}

	@Override
	public void update() {
		super.update();
		if (finished) killAndErase();
	}
}
