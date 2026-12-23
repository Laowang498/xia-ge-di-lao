package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.ChessGear.Grade;
import com.shatteredpixel.shatteredpixeldungeon.ChessGear.Kind;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.EnumSet;

/** 棋局装备抽取。只对宝箱按未穿戴的现有装备降权，商店、职业赠品与铁匠均不受影响。 */
public final class ChessSmith {
    private ChessSmith() {}

    public enum Choice { REFORGE, HIGH, SCROLL, FUSE }

    public static boolean canFuse(ChessGear first, ChessGear second) {
        if (first == null || second == null || first == second || first.kind == null || second.kind == null)
            return false;
        return first.kind.isOrdinary() && second.kind.isOrdinary()
                && !first.kind.isHigh() && first.kind.grade == second.kind.grade;
    }

    static Kind fuse(ChessGear first, ChessGear second) {
        if (!canFuse(first, second)) return null;
        Grade next = first.kind.middle ? Grade.HIGH : Grade.MIDDLE;
        ChessGearFamily a = ChessGearFamily.of(first.kind);
        ChessGearFamily b = ChessGearFamily.of(second.kind);
        ChessGearFamily target;
        if (a != b) {
            target = Random.Int(2) == 0 ? a : b;
        } else if (Random.Int(10) < 9) {
            target = a;
        } else {
            ChessGearFamily[] families = ChessGearFamily.values();
            target = families[(a.ordinal() + 1 + Random.Int(families.length - 1)) % families.length];
        }
        ArrayList<Kind> pool = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            if (kind.grade == next && ChessGearFamily.of(kind) == target) pool.add(kind);
        }
        return pool.isEmpty() ? null : pool.get(Random.Int(pool.size()));
    }

    public static int cell() {
        return ChessEventLevel.boardCell(ChessEventLevel.WATER_COL - ChessEventLevel.BOARD_LEFT,
                ChessEventLevel.BOARD_ROWS / 2);
    }

    static boolean hasExploder() {
        if (Dungeon.level == null) return false;
        for (Mob mob : Dungeon.level.mobs) {
            ChessUnit u = DungeonChessEventController.unitOf(mob);
            if (u != null && u.side == ChessUnit.SIDE_RED && ChessAcidBlast.nativeBlast(u)
                    && mob.isAlive() && !mob.chessSummon && !mob.chessIntro
                    && !DungeonChessEventController.isShopDisplay(mob)
                    && (ChessEventLevel.isCombatCell(mob.pos) || ChessEventLevel.isBenchCell(mob.pos))) {
                return true;
            }
        }
        return false;
    }

    // 基准 20；同名 ×0.75、无自爆单位 ×0.40 叠乘后仍为整数。
    static int chestWeight(Kind kind, boolean owned, boolean exploder) {
        int weight = owned ? 15 : 20;
        return kind == Kind.SELF_DESTRUCT_ARMOR && !exploder ? weight * 2 / 5 : weight;
    }

    static Kind rollChestGear(Kind[] pool) {
        EnumSet<Kind> owned = EnumSet.noneOf(Kind.class);
        for (ChessGear item : ChessLoot.inventory()) owned.add(item.kind);
        boolean exploder = hasExploder();
        int total = 0;
        for (Kind kind : pool) total += chestWeight(kind, owned.contains(kind), exploder);
        int roll = Random.Int(total);
        for (Kind kind : pool) {
            roll -= chestWeight(kind, owned.contains(kind), exploder);
            if (roll < 0) return kind;
        }
        throw new IllegalStateException("Empty chess chest pool");
    }

    static Kind draw(Grade grade, Kind... exclude) {
        EnumSet<Kind> blocked = EnumSet.noneOf(Kind.class);
        for (Kind kind : exclude) blocked.add(kind);
        ArrayList<Kind> pool = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            if (kind.isOrdinary() && kind.grade() == grade && !blocked.contains(kind)) pool.add(kind);
        }
        return pool.isEmpty() ? null : pool.get(Random.Int(pool.size()));
    }
}
