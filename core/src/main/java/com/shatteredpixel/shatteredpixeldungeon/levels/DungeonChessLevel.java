package com.shatteredpixel.shatteredpixeldungeon.levels;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessMode;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DungeonChessCrystal;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.tiles.custom.DungeonChessBoard;
import com.watabou.noosa.audio.Music;

import java.util.ArrayList;
import java.util.Arrays;

/**
 * 地牢之弈的固定关卡。
 *
 * 地图 11×11：最外圈是墙（insideMap() 会排除最外圈，所以棋盘内容只能放 1..9），
 * 棋盘本体 9×9 由 {@link DungeonChessBoard} 覆盖贴图。
 *
 * 双方基地固定在第 5 行：英雄 (1,5)，红色水晶 (9,5)，均不可移动。
 */
public class DungeonChessLevel extends Level {

    public static final int W = 11;
    public static final int H = 11;

    public static int cell(int col, int row) {
        return col + row * W;
    }

    public static final int HERO_CELL = cell(DungeonChessMode.HERO_COL, DungeonChessMode.CENTER_ROW);
    public static final int CRYSTAL_CELL = cell(DungeonChessMode.CRYSTAL_COL, DungeonChessMode.CENTER_ROW);

    @Override
    protected boolean build() {
        setSize(W, H);

        //最外圈保持墙，棋盘内全部是可站立空地
        for (int y = DungeonChessMode.BOARD_MIN; y <= DungeonChessMode.BOARD_MAX; y++) {
            for (int x = DungeonChessMode.BOARD_MIN; x <= DungeonChessMode.BOARD_MAX; x++) {
                map[cell(x, y)] = Terrain.EMPTY;
            }
        }

        //本模式没有迷雾，整张图直接算已探索（陷阱/地形特征都会正常绘制）
        Arrays.fill(visited, true);
        Arrays.fill(mapped, true);

        transitions = new ArrayList<>();
        transitions.add(new LevelTransition(this, HERO_CELL, LevelTransition.Type.REGULAR_ENTRANCE));

        return true;
    }

    @Override
    protected void createMobs() {
        DungeonChessCrystal crystal = new DungeonChessCrystal();
        crystal.pos = CRYSTAL_CELL;
        mobs.add(crystal);
    }

    @Override
    protected void createItems() {
        //棋盘上不生成任何随机物品
    }

    @Override
    public String tilesTex() {
        return Assets.Environment.TILES_SEWERS;
    }

    @Override
    public String waterTex() {
        return Assets.Environment.WATER_SEWERS;
    }

    @Override
    public void playLevelMusic() {
        Music.INSTANCE.play(Assets.Music.SEWERS_1, true);
    }

    @Override
    public void create() {
        super.create();

        customTiles.add(new DungeonChessBoard());

        //关卡每次新建都是一局新棋
        DungeonChessMode.beginRun();
    }
}
