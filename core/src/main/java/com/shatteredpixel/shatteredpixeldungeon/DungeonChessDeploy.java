package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.traps.Trap;
import com.shatteredpixel.shatteredpixeldungeon.scenes.CellSelector;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Reflection;

/**
 * 地牢之弈的修整阶段布置。
 *
 * 交互：先在背包里选一个单位/陷阱（设置 pending），再点左侧第 1~4 列的空地，
 * 点下即落地（零耗时、无感叹号/进度条）。陷阱埋好即生效。
 */
public class DungeonChessDeploy {

    public static Class<? extends Mob> pendingMob;
    public static int pendingMobCost;

    public static Class<? extends Trap> pendingTrap;
    public static int pendingTrapCost;

    private static CellSelector.Listener listener;

    private static CellSelector.Listener battleListener;

    private DungeonChessDeploy() {
    }

    /**
     * 按当前阶段挑监听器：修整阶段 = 布置；战斗/结算 = 空监听。
     * 注意：绝不能把 listener 传 null —— GameScene.selectCell() 会立刻取 prompt()，null 会 NPE。
     */
    public static CellSelector.Listener listenerForPhase() {
        return DungeonChessMode.phase == DungeonChessMode.Phase.PREP ? listener() : battleListener();
    }

    /** 战斗/结算期间的空监听：吞掉所有点格，也不显示任何提示。 */
    public static CellSelector.Listener battleListener() {
        if (battleListener == null) {
            battleListener = new CellSelector.Listener() {
                @Override
                public void onSelect(Integer cell) {
                }

                @Override
                public String prompt() {
                    return "";
                }

                @Override
                public boolean freeTileMode() {
                    return true;
                }
            };
        }
        return battleListener;
    }

    public static boolean hasPending() {
        return pendingMob != null || pendingTrap != null;
    }

    public static void clearPending() {
        pendingMob = null;
        pendingMobCost = 0;
        pendingTrap = null;
        pendingTrapCost = 0;
    }

    public static CellSelector.Listener listener() {
        if (listener == null) {
            listener = new CellSelector.Listener() {
                @Override
                public void onSelect(Integer cell) {
                    if (cell == null) return;
                    if (DungeonChessMode.phase != DungeonChessMode.Phase.PREP) return;
                    if (!hasPending()) return;
                    if (place(cell)) {
                        //落地后保持当前选项，方便连续布同样的单位
                    }
                }

                @Override
                public String prompt() {
                    return "点左侧 4 列空地布置";
                }

                @Override
                public boolean freeTileMode() {
                    return true;
                }
            };
        }
        return listener;
    }

    private static boolean place(int cell) {
        Level level = Dungeon.level;
        if (level == null) return false;
        int w = level.width();
        int x = cell % w;
        int y = cell / w;

        if (x < DungeonChessMode.BOARD_MIN || x > DungeonChessMode.DEPLOY_MAX_COL) return false;
        if (y < DungeonChessMode.BOARD_MIN || y > DungeonChessMode.BOARD_MAX) return false;
        if (!level.passable[cell]) return false;
        if (Actor.findChar(cell) != null) return false;
        if (level.traps.get(cell) != null) return false;

        if (pendingMob != null) {
            if (DungeonChessMode.energy < pendingMobCost) return false;
            Mob mob = Reflection.newInstance(pendingMob);
            if (mob == null) return false;

            mob.pos = cell;
            mob.state = mob.HUNTING;
            mob.chessSide = 1;
            mob.chessHomeCell = cell;
            mob.playerPlaced = true;
            mob.HP = mob.HT;
            GameScene.add(mob);

            DungeonChessMode.energy -= pendingMobCost;
            Sample.INSTANCE.play(Assets.Sounds.ITEM, 0.7f);
            return true;
        }

        if (pendingTrap != null) {
            if (DungeonChessMode.energy < pendingTrapCost) return false;
            Trap trap = Reflection.newInstance(pendingTrap);
            if (trap == null) return false;

            trap.visible = true;
            trap.active = true;
            trap.playerLaid = true;
            level.setTrap(trap, cell);
            if (trap instanceof com.shatteredpixel.shatteredpixeldungeon.levels.traps.ReinforcedDartTrap) {
                //原版强化飞镖陷阱最多激活 3 次（第 4 次踩上来直接报废）
                DungeonChessMode.trapCharges.put(cell, 3);
            }

            DungeonChessMode.energy -= pendingTrapCost;
            Sample.INSTANCE.play(Assets.Sounds.TRAP, 0.7f);
            return true;
        }

        return false;
    }
}
