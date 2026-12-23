package com.shatteredpixel.shatteredpixeldungeon.tiles.custom;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.tiles.CustomTilemap;
import com.watabou.noosa.Tilemap;

/**
 * 地牢之弈的 9×9 棋盘贴图。
 *
 * 图集 interfaces/dungeon_chess_tiles.png 共 5 帧 16×16，顺序：
 *   0 普通地板 / 1 中线（第 5 列）/ 2 玩家布置区（第 1~4 列）
 *   3 英雄基地格 / 4 水晶基地格
 *
 * 棋盘铺在关卡地图 (1,1)~(9,9)，最外圈是墙，所以 insideMap() 不会把棋盘算到墙外。
 */
public class DungeonChessBoard extends CustomTilemap {

    {
        texture = Assets.Interfaces.DUNGEON_CHESS_TILES;
        setRect(DungeonChessMode.BOARD_MIN, DungeonChessMode.BOARD_MIN,
                DungeonChessMode.BOARD_SIZE, DungeonChessMode.BOARD_SIZE);
    }

    @Override
    public Tilemap create() {
        Tilemap v = super.create();

        int size = DungeonChessMode.BOARD_SIZE;
        int[] data = new int[size * size];

        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                int col = DungeonChessMode.BOARD_MIN + x;
                int row = DungeonChessMode.BOARD_MIN + y;

                int frame;
                if (col == DungeonChessMode.MID_COL) {
                    frame = 1;
                } else if (col <= DungeonChessMode.DEPLOY_MAX_COL) {
                    frame = 2;
                } else {
                    frame = 0;
                }

                if (col == DungeonChessMode.HERO_COL && row == DungeonChessMode.CENTER_ROW) {
                    frame = 3;
                } else if (col == DungeonChessMode.CRYSTAL_COL && row == DungeonChessMode.CENTER_ROW) {
                    frame = 4;
                }

                data[x + y * size] = frame;
            }
        }

        v.map(data, size);
        return v;
    }
}
