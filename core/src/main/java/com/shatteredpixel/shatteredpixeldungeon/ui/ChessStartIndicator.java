package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.ChessLoot;
import com.shatteredpixel.shatteredpixeldungeon.ChessSmith;
import com.shatteredpixel.shatteredpixeldungeon.sprites.BlacksmithSprite;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.utils.PointF;

/**
 * 水线上方的开战按钮。水线格仍可作为开战入口。
 */
public class ChessStartIndicator extends Button {

    private static final int WATER_ROW = ChessEventLevel.BOARD_ROWS / 2;

    private RenderedTextBlock label;
    private BlacksmithSprite smith;
    private String lastText = "";

    public ChessStartIndicator() {
        super();
        GameScene.effect(this);
    }

    @Override
    protected void createChildren() {
        super.createChildren();
        label = PixelScene.renderTextBlock("开始游戏", 8);
        label.setHightlighting(false);
        add(label);
    }

    @Override
    public void update() {
        if (!ChessEventLevel.active() || Dungeon.level == null) {
            visible = active = hotArea.active = false;
            return;
        }

        DungeonChessEventController.Phase phase = DungeonChessEventController.phase();
        String text;
        int color;
        if (phase == DungeonChessEventController.Phase.SHOP
                && DungeonChessEventController.wave() < DungeonChessEventController.maxWaves()) {
            text = "开始游戏";
            color = 0x9AFF9A;
        } else if (phase == DungeonChessEventController.Phase.BATTLE) {
            text = "进行中";
            color = 0xFFD700;
        } else {
            visible = active = hotArea.active = false;
            return;
        }

        visible = true;
        active = hotArea.active = phase == DungeonChessEventController.Phase.SHOP;
        if (!text.equals(lastText)) {
            lastText = text;
            label.text(text);
            label.hardlight(color);
        }

        PointF p = DungeonTilemap.tileCenterToWorld(
                ChessEventLevel.boardCell(ChessEventLevel.WATER_COL, WATER_ROW));
        // Decorative only: the center tile is handled by the board, not the start button.
        boolean visit = ChessLoot.smithPresent();
        if (visit && smith == null) {
            smith = new BlacksmithSprite();
            add(smith);
        }
        if (smith != null) {
            smith.visible = smith.active = visit;
            if (visit) {
                PointF center = DungeonTilemap.tileCenterToWorld(ChessSmith.cell());
                smith.x = PixelScene.align(center.x - smith.width() / 2f);
                smith.y = PixelScene.align(center.y - smith.height() / 2f);
                smith.alpha(ChessLoot.smithReady() ? 1f : 0.55f);
                p.y -= DungeonTilemap.SIZE;
            }
        }
        label.setPos(PixelScene.align(p.x - label.width() / 2f),
                PixelScene.align(p.y - DungeonTilemap.SIZE));
        setRect(label.left() - 4, label.top() - 4, label.width() + 8, label.height() + 8);
        super.update();
    }

    @Override
    protected void onClick() {
        if (!GameScene.interfaceBlockingHero()) DungeonChessEventController.startBattle();
    }
}
