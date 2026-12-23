package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;

public class QinggangCutFx extends MovieClip {

	private QinggangCutFx(Char target) {
		super(Assets.Sprites.QINGGANG_CUT);
		TextureFilm frames = new TextureFilm(texture, 48, 48);
		x = target.sprite.x + target.sprite.width() / 2 - 24;
		y = target.sprite.y + target.sprite.height() - 37;
		play(new Animation(30, false).frames(frames, 0, 1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12));
	}

	public static void show(Char target) {
		if (target.sprite != null && target.sprite.parent != null && target.sprite.visible) {
			GameScene.effect(new QinggangCutFx(target));
		}
	}

	@Override
	public void update() {
		super.update();
		if (finished) killAndErase();
	}
}
