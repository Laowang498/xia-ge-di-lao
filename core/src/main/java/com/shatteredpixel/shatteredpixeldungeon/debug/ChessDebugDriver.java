package com.shatteredpixel.shatteredpixeldungeon.debug;

import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessBattleRunner;
import com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;

/** 临时验收：-Dxiangge.chessdebug=1 自动买怪/开战并打印阶段，验证完删除。 */
public final class ChessDebugDriver {

    public static final boolean ON = "1".equals(System.getProperty("xiangge.chessdebug", ""));
    private static long lastAction = 0L;
    private static int lastWave = -1;
    private static String lastPhase = "";

    private ChessDebugDriver() {
    }

    public static void update() {
        if (!ON || !ChessEventLevel.active() || Dungeon.level == null) return;
        long now = System.currentTimeMillis();
        DungeonChessEventController.Phase phase = DungeonChessEventController.phase();
        if (!phase.name().equals(lastPhase) || DungeonChessEventController.wave() != lastWave) {
            lastPhase = phase.name();
            lastWave = DungeonChessEventController.wave();
            System.out.println("[CHESSDBG] phase=" + phase
                    + " wave=" + DungeonChessEventController.wave()
                    + "/" + DungeonChessEventController.maxWaves()
                    + " gold=" + Dungeon.gold
                    + " standalone=" + DungeonChessEventController.standalone()
                    + " blue=" + com.shatteredpixel.shatteredpixeldungeon.DungeonChessBattleRunner.countAlive(1)
                    + " red=" + com.shatteredpixel.shatteredpixeldungeon.DungeonChessBattleRunner.countAlive(0));
        }

        if (phase != DungeonChessEventController.Phase.SHOP) return;
        if (now - lastAction < 2500L) return;
        int max = 3;
        try {
            max = Integer.parseInt(System.getProperty("xiangge.chessdebug.max", "3"));
        } catch (Exception ignored) {
        }
        if (DungeonChessEventController.wave() >= max) return;
        lastAction = now;

        for (int slot = 0; slot < DungeonChessEventController.shopSlots(); slot++) {
            DungeonChessEventController.buy(slot);
        }
        System.out.println("[CHESSDBG] start battle wave=" + (DungeonChessEventController.wave() + 1)
                + " red=" + DungeonChessBattleRunner.countAlive(0));
        DungeonChessEventController.startBattle();
    }
}
