package com.shatteredpixel.shatteredpixeldungeon.sprites;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;

/**
 * 红色水晶的单帧精灵（interfaces/dungeon_chess_crystal.png，16×16）。
 */
public class DungeonChessCrystalSprite extends MobSprite {

    public DungeonChessCrystalSprite() {
        super();

        texture(Assets.Interfaces.DUNGEON_CHESS_CRYSTAL);
        TextureFilm frames = new TextureFilm(texture, 16, 16);

        idle = new MovieClip.Animation(1, true);
        idle.frames(frames, 0);
        run = idle;
        attack = idle;
        die = idle;

        play(idle);
    }
}
