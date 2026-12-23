package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.ShatteredPixelDungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.Camera;
import com.watabou.noosa.Game;
import com.watabou.noosa.Group;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Point;
import com.watabou.utils.PointF;

import java.util.ArrayList;

/**
 * 地牢之弈获得金币的飞行动画（2026-12-07）。
 *
 * 金币从来源格（宝箱/阵亡/出售单位等）沿弧线飞向英雄，飞行时播放金币音效。
 * 纯展示组件，不拦截输入；金币在创建本动画前已经实际入账。
 */
public class ChessGoldFlyFx extends Group {

    private static final float FLY_TIME = 0.55f;
    private static final float STAGGER = 0.035f;
    private static final int MAX_COINS = 10;

    private static class Coin {
        Image img;
        float fromX, fromY, toX, toY;
        float delay;
        float time = -1f;
    }

    private final ArrayList<Coin> coins = new ArrayList<>();
    private float elapsed;

    /** 从指定格子（-1 表示无来源，取棋盘水线中心）飞金币到英雄。 */
    public static void show(int fromCell, int amount) {
        if (amount <= 0) return;
        if (!(ShatteredPixelDungeon.scene() instanceof GameScene)) return;
        if (com.badlogic.gdx.Gdx.app == null) return;
        GameScene scene = (GameScene) ShatteredPixelDungeon.scene();
        com.badlogic.gdx.Gdx.app.postRunnable(() -> {
            if (ShatteredPixelDungeon.scene() == scene) {
                scene.addToFront(new ChessGoldFlyFx(fromCell, amount));
            }
        });
    }

    public static void showItem(int fromCell, int image) {
        if (!(ShatteredPixelDungeon.scene() instanceof GameScene)) return;
        GameScene scene = (GameScene) ShatteredPixelDungeon.scene();
        com.badlogic.gdx.Gdx.app.postRunnable(() -> {
            if (ShatteredPixelDungeon.scene() == scene && Toolbar.chessBagCenter() != null) {
                scene.addToFront(new ChessGoldFlyFx(fromCell, new com.shatteredpixel.shatteredpixeldungeon.sprites.ItemSprite(image),
                        Toolbar.chessBagCenter()));
            }
        });
    }

    private ChessGoldFlyFx(int fromCell, Image image, PointF destination) {
        camera = PixelScene.uiCamera;
        PointF source = sourcePoint(fromCell);
        Coin item = new Coin();
        item.img = image;
        image.origin.set(image.width / 2, image.height / 2);
        item.fromX = source.x;
        item.fromY = source.y;
        item.toX = destination.x;
        item.toY = destination.y;
        image.x = source.x - image.width / 2;
        image.y = source.y - image.height / 2;
        add(image);
        coins.add(item);
    }

    private ChessGoldFlyFx(int fromCell, int amount) {
        super();
        camera = PixelScene.uiCamera;

        PointF from = sourcePoint(fromCell);
        PointF to = heroPoint();

        int count = Math.min(MAX_COINS, Math.max(3, amount / 8));
        for (int i = 0; i < count; i++) {
            Coin c = new Coin();
            c.img = Icons.COIN_SML.get();
            c.img.origin.set(c.img.width / 2f, c.img.height / 2f);
            c.img.scale.set(1.1f);
            c.fromX = from.x + (i % 3 - 1) * 5f;
            c.fromY = from.y + (i / 3 % 2) * 5f;
            c.toX = to.x + (i % 2 == 0 ? -6f : 6f);
            c.toY = to.y + (i / 2 % 2) * 6f;
            c.delay = i * STAGGER;
            c.img.x = c.fromX - c.img.width / 2f;
            c.img.y = c.fromY - c.img.height / 2f;
            add(c.img);
            coins.add(c);
        }

        Sample.INSTANCE.play(Assets.Sounds.GOLD, 0.75f);
    }

    /** 格子中心 → 屏幕像素 → UI 层坐标。 */
    private static PointF sourcePoint(int cell) {
        if (Dungeon.level == null || cell < 0 || cell >= Dungeon.level.length()) {
            cell = ChessEventLevel.boardCell(ChessEventLevel.RED_COLS, ChessEventLevel.BOARD_ROWS / 2);
        }
        PointF world = DungeonTilemap.tileCenterToWorld(cell);
        return worldToUi(world.x, world.y);
    }

    private PointF heroPoint() {
        if (Dungeon.hero != null) {
            PointF world = DungeonTilemap.tileCenterToWorld(Dungeon.hero.pos);
            return worldToUi(world.x, world.y);
        }
        return new PointF(PixelScene.uiCamera.width / 2f, 24f);
    }

    private static PointF worldToUi(float wx, float wy) {
        Point screen = Camera.main.cameraToScreen(wx, wy);
        return PixelScene.uiCamera.screenToCamera(screen.x, screen.y);
    }

    @Override
    public void update() {
        super.update();
        elapsed += Game.elapsed;

        float last = 0f;
        for (Coin c : coins) {
            last = Math.max(last, c.delay);
            if (c.time >= FLY_TIME) continue;
            if (elapsed < c.delay) continue;

            if (c.time < 0f) c.time = 0f;
            c.time += Game.elapsed;
            float t = Math.min(1f, c.time / FLY_TIME);

            float u = 1f - t;
            float cx = (c.fromX + c.toX) / 2f;
            float cy = (c.fromY + c.toY) / 2f - 26f;
            float x = u * u * c.fromX + 2f * u * t * cx + t * t * c.toX;
            float y = u * u * c.fromY + 2f * u * t * cy + t * t * c.toY;

            c.img.x = x - c.img.width / 2f;
            c.img.y = y - c.img.height / 2f;
            c.img.scale.set(1.1f - 0.55f * t);
            c.img.alpha(1f - 0.35f * t);

            if (t >= 1f) c.img.killAndErase();
        }

        if (elapsed > last + FLY_TIME + 0.25f) killAndErase();
    }
}
