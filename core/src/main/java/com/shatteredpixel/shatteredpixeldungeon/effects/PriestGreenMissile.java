package com.shatteredpixel.shatteredpixeldungeon.effects;

import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.MovieClip;
import com.watabou.noosa.TextureFilm;
import com.watabou.noosa.Visual;
import com.watabou.noosa.tweeners.PosTweener;
import com.watabou.utils.Callback;
import com.watabou.utils.PointF;

/**
 * 牧师职业专属绿色治疗飞弹（4 帧 16×16 独立像素动画）。
 * 沿起点到目标格中心飞行并按速度方向旋转，命中后执行回调。
 */
public final class PriestGreenMissile extends MovieClip {

    private static final String SHEET = "sprites/chess/priest_green_missile.png";
    private static final int FRAME_SIZE = 16;
    private static final float SPEED = 240f;

    private PriestGreenMissile() {
        super(SHEET);
        TextureFilm film = new TextureFilm(texture, FRAME_SIZE, FRAME_SIZE);
        Animation fly = new Animation(14, true);
        fly.frames(film, 0, 1, 2, 3);
        play(fly);
        origin.set(FRAME_SIZE / 2f, FRAME_SIZE / 2f);
    }

    public static void fire(Group parent, Visual from, int toCell, Callback callback) {
        if (parent == null || from == null) {
            if (callback != null) callback.call();
            return;
        }
        Game.runOnRenderThread(() -> {
            PointF start = from.center();
            PointF end = DungeonTilemap.tileCenterToWorld(toCell);
            PointF delta = PointF.diff(end, start);
            float dist = delta.length();
            float duration = Math.max(0.12f, Math.min(0.6f, dist / SPEED));

            PriestGreenMissile bolt = new PriestGreenMissile();
            bolt.point(new PointF(start.x - FRAME_SIZE / 2f, start.y - FRAME_SIZE / 2f));
            bolt.angle = (float) Math.toDegrees(Math.atan2(delta.y, delta.x));
            parent.add(bolt);

            PointF dstTopLeft = new PointF(end.x - FRAME_SIZE / 2f, end.y - FRAME_SIZE / 2f);
            parent.add(new PosTweener(bolt, dstTopLeft, duration) {
                @Override
                protected void onComplete() {
                    bolt.killAndErase();
                    parent.erase(this);
                    if (callback != null) callback.call();
                }
            });
        });
    }
}
