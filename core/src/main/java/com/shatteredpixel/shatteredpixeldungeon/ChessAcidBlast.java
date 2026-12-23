package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Blob;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;

/** 独立棋局：原生酸雾、法杖附伤与自爆装备分别结算。 */
public final class ChessAcidBlast {

    private ChessAcidBlast() {}

    public static boolean equipped(ChessUnit unit, ChessGear.Kind kind) {
        return unit != null && DungeonChessEventController.standalone() && unit.kit.has(kind);
    }

    public static int blastRadius(ChessUnit unit) {
        return equipped(unit, ChessGear.Kind.HIGH_EXPLOSIVE_ARMOR) ? 2 : 1;
    }

    /** 已有死亡爆炸的棋子只强化原技能，不再叠一次护甲提供的固定伤害。 */
    public static boolean nativeBlast(ChessUnit unit) {
        return unit != null && (unit.kind == ChessUnit.KIND_BOOM_ZOMBIE
                || unit.kind == ChessUnit.KIND_SKELETON);
    }

    public static boolean safeBlast(ChessUnit unit) {
        return equipped(unit, ChessGear.Kind.SELF_DESTRUCT_ARMOR);
    }

    public static int blastBonus(ChessUnit unit) {
        return (safeBlast(unit) ? 50 : 0) + (blastRadius(unit) == 2 ? 100 : 0);
    }

    public static boolean wand(ChessUnit unit) {
        return equipped(unit, ChessGear.Kind.ACID_WAND);
    }

    private static boolean inBattle() {
        return DungeonChessEventController.standalone() && ChessEventLevel.active()
                && DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE;
    }

    public static boolean combatant(Char ch) {
        if (!(ch instanceof Mob)) return false;
        Mob m = (Mob) ch;
        return m.chessUnit != null && m.dueling && !m.chessShopDisplay && !m.chessIntro
                && ChessEventLevel.isCombatCell(m.pos);
    }

    // 同格覆盖时，弱雾不能延长或抢走史莱姆强雾的伤害归属。类名保留 Gas，供波末清理。
    public static class RedWandGas extends ChessCorrosiveGas.RedChessCorrosiveGas {}
    public static class BlueWandGas extends ChessCorrosiveGas.BlueChessCorrosiveGas {}

    public static void onSpell(Mob wearer, Char victim) {
        if (!inBattle() || !combatant(wearer) || !wand(wearer.chessUnit)
                || !combatant(victim) || victim == wearer) return;
        Class<? extends ChessCorrosiveGas> type = wearer.chessUnit.side == ChessUnit.SIDE_RED
                ? RedWandGas.class : BlueWandGas.class;
        ChessCorrosiveGas gas = Blob.seed(victim.pos, 0, type);
        if (gas != null) {
            gas.seedCell(victim.pos, 4, 1, wearer);
            GameScene.add(gas);
        }
    }

    /** 不改施法距离；仅扩大棋盘内、非实心的初始落点，不让坐标绕行。 */
    private static int[] cells(int center) {
        int[] result = new int[9];
        int count = 0;
        int w = Dungeon.level.width();
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int cell = center + dx + dy * w;
                if (center % w + dx >= 0 && center % w + dx < w
                        && Dungeon.level.insideMap(cell) && ChessEventLevel.isCombatCell(cell)
                        && !Dungeon.level.solid[cell]) result[count++] = cell;
            }
        }
        return java.util.Arrays.copyOf(result, count);
    }

    public static void spit(Mob caster, int center, int duration, int strength) {
        if (!inBattle() || !combatant(caster) || !wand(caster.chessUnit)) return;
        Class<? extends ChessCorrosiveGas> type = caster.chessUnit.side == ChessUnit.SIDE_RED
                ? ChessCorrosiveGas.RedChessCorrosiveGas.class : ChessCorrosiveGas.BlueChessCorrosiveGas.class;
        ChessCorrosiveGas gas = Blob.seed(center, 0, type);
        if (gas == null) return;
        for (int cell : cells(center)) gas.seedCell(cell, duration, strength + 2, caster);
        GameScene.add(gas);
    }

    // 原生扩散雾仍会误伤。CorrosiveGas 的强度为整片共享，故按原生强度独立分层，
    // 避免高星施法者给普通酸雾或另一颗低星棋子加伤；致死判定保留棋局来源。
    public static class WandNativeGas extends CorrosiveGas {
        @Override protected boolean affects(Char ch) {
            return inBattle() && combatant(ch) && ch.isAlive();
        }
    }
    public static class TwoStarWandNativeGas extends WandNativeGas {}
    public static class ThreeStarWandNativeGas extends WandNativeGas {}

    public static void naturalGas(int center, int volume, int strength) {
        if (!inBattle() || !ChessEventLevel.isCombatCell(center)) return;
        int[] area = cells(center);
        if (area.length == 0) return;
        Class<? extends WandNativeGas> type = strength >= 5 ? ThreeStarWandNativeGas.class
                : strength == 3 ? TwoStarWandNativeGas.class : WandNativeGas.class;
        // 保持原技能的总雾量；只调整初始分布，不额外放大续航。
        WandNativeGas gas = Blob.seed(center, volume % area.length, type);
        if (gas == null) return;
        gas.setStrength(strength + 2, WandNativeGas.class);
        for (int cell : area) gas.seed(Dungeon.level, cell, volume / area.length);
        GameScene.add(gas);
    }
}
