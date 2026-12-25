package com.shatteredpixel.shatteredpixeldungeon.levels.rooms.quest;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.CrystalMineLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.DeathCaveEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.levels.features.LevelTransition;
import com.shatteredpixel.shatteredpixeldungeon.levels.painters.Painter;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.Room;
import com.shatteredpixel.shatteredpixeldungeon.levels.rooms.standard.StandardRoom;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

/**
 * 死亡洞窟第 14 层咕璐璐支线事件房（原生参与 Builder 布局与 Painter 绘制）。
 *
 * 与原版 BlacksmithRoom 相同的设计原则：
 * - 继承 StandardRoom 参与主环布局，确保主线必达且永不破坏其它房间；
 * - 禁用 canMerge / 水 / 草 / 陷阱 / 随机刷怪 / 随机掉物，彻底消除“事后改造覆盖合并墙/走廊门”导致的封路与地形错乱；
 * - 所有常规出入口设为 UNLOCKED（永不藏门，且不覆盖特殊房的锁门/水晶门/路障门/暗门）。
 */
public class GululuEventRoom extends StandardRoom {

    @Override
    public float[] sizeCatProbs() {
        return new float[]{1, 0, 0};
    }

    @Override
    public int minWidth() {
        return Math.max(super.minWidth(), 8);
    }

    @Override
    public int maxWidth() {
        return Math.min(super.maxWidth(), 10);
    }

    @Override
    public int minHeight() {
        return Math.max(super.minHeight(), 8);
    }

    @Override
    public int maxHeight() {
        return Math.min(super.maxHeight(), 10);
    }

    @Override
    public int mobSpawnWeight() {
        return 0;
    }

    @Override
    public void paint(Level level) {
        Painter.fill(level, this, Terrain.WALL);
        Painter.fill(level, this, 1, Terrain.EMPTY);

        for (Door door : connected.values()) {
            // 仅将常规/隧道/空口升级为可见普通门；特殊房的 HIDDEN/BARRICADE/LOCKED/CRYSTAL 序数更高，不会被降级。
            door.set(Door.Type.UNLOCKED);
        }

        if (Dungeon.deathCaveGululuEventType == DeathCaveEventLevel.EVENT_NONE) {
            Dungeon.deathCaveGululuEventType = Random.Int(2) == 0
                    ? DeathCaveEventLevel.EVENT_MINE : DeathCaveEventLevel.EVENT_CHESS;
        }
        int branch = Dungeon.deathCaveGululuEventType == DeathCaveEventLevel.EVENT_MINE
                ? CrystalMineLevel.BRANCH : ChessEventLevel.BRANCH;

        int exitCell = pickExitCorner(level);
        Painter.set(level, exitCell, Terrain.EXIT);
        level.transitions.add(new LevelTransition(level, exitCell,
                LevelTransition.Type.BRANCH_EXIT,
                DeathCaveEventLevel.EFFECTIVE_DEPTH, branch,
                LevelTransition.Type.BRANCH_ENTRANCE));
    }

    /** 选择不贴着任何房门的内角放置支线入口，避免楼梯直接堵在门前。 */
    private int pickExitCorner(Level level) {
        int[][] corners = {
                {left + 1, top + 1},
                {right - 1, top + 1},
                {left + 1, bottom - 1},
                {right - 1, bottom - 1}
        };
        for (int[] c : corners) {
            if (!adjacentToAnyDoor(c[0], c[1])) {
                return c[0] + c[1] * level.width();
            }
        }
        return (left + 1) + (top + 1) * level.width();
    }

    private boolean adjacentToAnyDoor(int x, int y) {
        for (Door d : connected.values()) {
            if (d == null) continue;
            if (Math.abs(d.x - x) + Math.abs(d.y - y) <= 1) return true;
        }
        return false;
    }

    @Override
    public boolean canConnect(Room r) {
        if (r.isExit()) {
            // 与 BlacksmithRoom 同口径：避免支线入口紧挨主线出口造成混淆
            return false;
        }
        return super.canConnect(r);
    }

    @Override
    public boolean canPlaceCharacter(Point p, Level l) {
        return false;
    }

    @Override
    public boolean canPlaceItem(Point p, Level l) {
        return false;
    }

    @Override
    public boolean canPlaceGrass(Point p) {
        return false;
    }

    @Override
    public boolean canPlaceTrap(Point p) {
        return false;
    }

    @Override
    public boolean canPlaceWater(Point p) {
        return false;
    }

    @Override
    public boolean canMerge(Level l, Room other, Point p, int mergeTerrain) {
        return false;
    }
}
