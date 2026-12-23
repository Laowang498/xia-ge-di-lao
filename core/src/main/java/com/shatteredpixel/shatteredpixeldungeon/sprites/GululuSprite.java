package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

/** 咕璐璐：审核图集第6排的小型清洁机器人，帧 16x32（idle4 + walk8）。 */
public class GululuSprite extends MobSprite {

    public GululuSprite() {
        super();
        texture(Assets.Sprites.DEATH_CAVE_GULULU);
        TextureFilm frames = new TextureFilm(texture, 16, 32);

        idle = new Animation(4, true);
        idle.frames(frames, 0, 1, 2, 3);

        run = new Animation(8, true);
        run.frames(frames, 4, 5, 6, 7, 8, 9, 10, 11);

        attack = new Animation(8, false);
        attack.frames(frames, 0, 1, 2, 3);

        die = new Animation(10, false);
        die.frames(frames, 0, 1, 2, 3);

        play(idle);
    }

    @Override
    public int blood() {
        return 0xFF56C7A5;
    }
}
