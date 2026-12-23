package com.shatteredpixel.shatteredpixeldungeon.ui;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.scenes.PixelScene;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.ColorBlock;
import com.watabou.utils.PointF;

/**
 * 地牢之弈：棋盘下方备战席的围栏与格子分隔线（程序化绘制，不新增美术资源）。
 */
public class ChessBenchIndicator extends com.watabou.noosa.ui.Component {

    private static final float LINE = 1f;

    private ColorBlock top;
    private ColorBlock[] dividers;
    private RenderedTextBlock label;

    public ChessBenchIndicator() {
        super();
        GameScene.effect(this);
    }

    @Override
    protected void createChildren() {
        super.createChildren();
        top = new ColorBlock(1, LINE, 0x8B6B3EFF);
        add(top);
        dividers = new ColorBlock[ChessEventLevel.BENCH_SIZE + 1];
        for (int i = 0; i < dividers.length; i++) {
            dividers[i] = new ColorBlock(LINE, 1, 0x6B4F2AFF);
            add(dividers[i]);
        }
        label = PixelScene.renderTextBlock("备战席", 6);
        label.setHightlighting(false);
        label.hardlight(0xC9A86A);
        add(label);
    }

    @Override
    public void update() {
        if (!ChessEventLevel.active() || Dungeon.level == null) {
            visible = false;
            return;
        }
        visible = true;

        PointF left = DungeonTilemap.tileCenterToWorld(ChessEventLevel.benchCell(0));
        PointF right = DungeonTilemap.tileCenterToWorld(
                ChessEventLevel.benchCell(ChessEventLevel.BENCH_SIZE - 1));
        float size = DungeonTilemap.SIZE;
        float half = size / 2f;
        float x0 = left.x - half;
        float x1 = right.x + half;
        //围栏横线画在棋盘与备战席之间（备战席格子的上边缘），竖线贯穿整排
        float y = left.y - half;

        top.x = x0;
        top.y = y;
        top.size(x1 - x0, LINE);

        for (int i = 0; i < dividers.length; i++) {
            dividers[i].x = x0 + i * (x1 - x0) / ChessEventLevel.BENCH_SIZE;
            dividers[i].y = y;
            dividers[i].size(LINE, size);
        }

        label.setPos(PixelScene.align(x0 - label.width() - 1), PixelScene.align(y + 1));
        super.update();
    }
}
