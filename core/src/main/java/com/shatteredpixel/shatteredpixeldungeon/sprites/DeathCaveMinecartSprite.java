package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.TextureFilm;

/** 下载素材中的 18×18 矿车 4 帧。 */
public class DeathCaveMinecartSprite extends MobSprite {
    public DeathCaveMinecartSprite() {
        texture(Assets.Sprites.DEATH_CAVE_MINECART);
        TextureFilm frames = new TextureFilm(texture, 18, 18);
        idle = new Animation(6, true);
        idle.frames(frames, 0, 1, 2, 3);
        run = idle.clone();
        attack = idle.clone();
        die = new Animation(15, false);
        die.frames(frames, 3, 2, 1, 0);
        play(idle);
    }
}
