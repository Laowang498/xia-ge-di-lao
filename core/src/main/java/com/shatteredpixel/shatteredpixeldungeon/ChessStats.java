package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.CorrodingSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.ChessCorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.CorrosiveGas;
import com.shatteredpixel.shatteredpixeldungeon.effects.FloatingText;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;

/**
 * 地牢之弈伤害/抗伤统计。
 *
 * 统计口径（2026-12-07 玩家确认）：
 *  - 实际伤害 = HP 损失 + 护盾吸收；
 *  - 抗伤 = 护甲/防御/护盾结算前的原始伤害；未命中不计；
 *  - 物理=红、魔法=蓝、其他（火焰/毒/气体/爆炸/真实）=白；
 *  - 每波开战清零；阵亡棋子保留记录到波末；
 *  - 召唤物伤害并入召唤者（ChessUnit.owner）。
 */
public final class ChessStats {

    public enum DamageType { PHYSICAL, MAGIC, OTHER }

    public enum Metric {
        DEALT, TAKEN, HEALING;

        public int value(Record record) {
            return this == HEALING ? record.healing : this == TAKEN ? record.takenTotal() : record.dealtTotal();
        }

        public Metric next() {
            return this == DEALT ? TAKEN : this == TAKEN ? HEALING : DEALT;
        }
    }

    public static final class Record {
        public final ChessUnit unit;
        public int dealtPhys, dealtMagic, dealtOther;
        public int takenPhys, takenMagic, takenOther;
        public int healing;

        Record(ChessUnit unit) {
            this.unit = unit;
        }

        private Record(Record source) {
            unit = source.unit;
            dealtPhys = source.dealtPhys;
            dealtMagic = source.dealtMagic;
            dealtOther = source.dealtOther;
            takenPhys = source.takenPhys;
            takenMagic = source.takenMagic;
            takenOther = source.takenOther;
            healing = source.healing;
        }

        public int dealtTotal() {
            return dealtPhys + dealtMagic + dealtOther;
        }

        public int takenTotal() {
            return takenPhys + takenMagic + takenOther;
        }
    }

    private static final LinkedHashMap<ChessUnit, Record> records = new LinkedHashMap<>();
    private static final IdentityHashMap<Mob, Pending> pendingRaw = new IdentityHashMap<>();

    private static final class Pending {
        final int raw;
        final DamageType type;

        Pending(int raw, DamageType type) {
            this.raw = raw;
            this.type = type;
        }
    }

    private ChessStats() {
    }

    public static synchronized void resetBattle() {
        records.clear();
        pendingRaw.clear();
    }

    /** 开战或读档时登记红方参战棋子。 */
    public static void ensureRegistered() {
        if (Dungeon.level == null) return;
        for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
            ChessUnit unit = mob.chessUnit;
            if (unit == null || unit.side != ChessUnit.SIDE_RED) continue;
            if (mob.chessShopDisplay || mob.chessIntro || mob.chessSummon) continue;
            if (com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.isBenchCell(mob.pos)) continue;
            register(unit);
        }
    }

    public static synchronized void register(ChessUnit unit) {
        if (unit == null || unit.side != ChessUnit.SIDE_RED) return;
        records.putIfAbsent(unit, new Record(unit));
    }

    /** 近战/技能在减伤结算前调用，记录真实原始伤害。 */
    public static synchronized void noteRaw(Mob victim, int raw, DamageType type) {
        if (victim == null || victim.chessUnit == null || raw <= 0) return;
        pendingRaw.put(victim, new Pending(raw, type));
    }

    /** Mob.damage 入口：优先消费 noteRaw 的原始伤害，否则用当前 dmg 兜底。 */
    public static synchronized void beginDamage(Mob victim, int dmg, Object src) {
        if (victim == null || victim.chessUnit == null) return;
        // attackProc 的附加伤害先于普攻到达，不能消耗普攻的减伤前数值。
        Pending pending = isBonusHit(src) ? null : pendingRaw.remove(victim);
        if (pending != null) {
            addTaken(victim.chessUnit, pending.raw, pending.type);
        } else if (dmg > 0) {
            addTaken(victim.chessUnit, dmg, typeOf(src));
        }
    }

    /** Mob.damage 出口：用 HP+护盾损失记录实际伤害，归因给攻击者。 */
    public static void endDamage(Mob victim, int hpBefore, int shieldBefore, Char attacker, DamageType type) {
        if (victim == null || victim.chessUnit == null || attacker == null) return;
        if (!(attacker instanceof Mob)) return;
        Mob attackerMob = (Mob) attacker;
        ChessUnit attackerUnit = attackerMob.chessUnit;
        if (attackerUnit == null) return;
        int lost = Math.max(0, hpBefore - Math.max(0, victim.HP))
                + Math.max(0, shieldBefore - victim.shielding());
        if (lost <= 0) return;
        addDealt(attackerUnit, lost, type == null ? DamageType.PHYSICAL : type);
    }

    public static synchronized void addDealt(ChessUnit unit, int amount, DamageType type) {
        ChessUnit owner = resolveOwner(unit);
        if (owner == null || owner.side != ChessUnit.SIDE_RED || amount <= 0) return;
        Record r = records.computeIfAbsent(owner, Record::new);
        switch (type) {
            case MAGIC: r.dealtMagic += amount; break;
            case OTHER: r.dealtOther += amount; break;
            default: r.dealtPhys += amount; break;
        }
    }

    private static synchronized void addTaken(ChessUnit unit, int amount, DamageType type) {
        ChessUnit owner = resolveOwner(unit);
        if (owner == null || owner.side != ChessUnit.SIDE_RED || amount <= 0) return;
        Record r = records.computeIfAbsent(owner, Record::new);
        switch (type) {
            case MAGIC: r.takenMagic += amount; break;
            case OTHER: r.takenOther += amount; break;
            default: r.takenPhys += amount; break;
        }
    }

    /** 只记本波实际补回的生命。双方受疗者均显示友军治疗，玩家榜沿用召唤归属。 */
    public static void healed(Mob source, Char target, int amount) {
        if (amount <= 0 || source == null || !(target instanceof Mob) || source.chessUnit == null
                || DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        Mob recipient = (Mob) target;
        if (!recipient.dueling || recipient.chessUnit == null
                || recipient.chessUnit.side != source.chessUnit.side) return;
        if (source != target && target.sprite != null) {
            target.sprite.showStatus(CharSprite.POSITIVE, "+" + amount);
        }
        addHealing(source.chessUnit, amount);
    }

    public static synchronized void addHealing(ChessUnit unit, int amount) {
        ChessUnit owner = resolveOwner(unit);
        if (owner == null || owner.side != ChessUnit.SIDE_RED || amount <= 0) return;
        records.computeIfAbsent(owner, Record::new).healing += amount;
    }

    private static ChessUnit resolveOwner(ChessUnit unit) {
        if (unit == null) return null;
        ChessUnit owner = unit.owner;
        return owner != null ? owner : unit;
    }

    private static boolean isBonusHit(Object src) {
        return src instanceof ChessKit.ChessPoisonDamage
                || (src instanceof CorrodingSlime && ((CorrodingSlime) src).applyingChessCorrosion());
    }

    public static int damageIcon(Object src, int fallback) {
        if (src instanceof ChessKit.ChessPoisonDamage) return FloatingText.POISON;
        if (isBonusHit(src) || src instanceof ChessCorrosiveGas || src instanceof CorrosiveGas)
            return FloatingText.CORROSION;
        if (src instanceof HornedSheep.ChessLightningDamage || src instanceof HornedSheep.ChessRedLightningTrueDamage)
            return FloatingText.SHOCKING;
        return fallback;
    }

    public static DamageType typeOf(Object src) {
        if (isBonusHit(src) || src instanceof ChessCorrosiveGas || src instanceof CorrosiveGas) return DamageType.OTHER;
        if (src != null && AntiMagic.RESISTS.contains(src.getClass())) return DamageType.MAGIC;
        if (src == null) return DamageType.PHYSICAL;
        String name = src.getClass().getSimpleName().toLowerCase(java.util.Locale.ROOT);
        if (name.contains("fire") || name.contains("burn") || name.contains("poison")
                || name.contains("gas") || name.contains("boom") || name.contains("explo")
                || name.contains("true") || name.contains("corros") || name.contains("acid")
                || name.contains("lightning") && !name.contains("bolt")) {
            return DamageType.OTHER;
        }
        return DamageType.PHYSICAL;
    }

    /** 复制伤害计数，保证渲染线程用同一份数据排序、绘制和查看详情。 */
    public static synchronized ArrayList<Record> snapshot(Metric metric) {
        ArrayList<Record> list = new ArrayList<>(records.size());
        for (Record record : records.values()) list.add(new Record(record));
        list.sort((a, b) -> Integer.compare(metric.value(b), metric.value(a)));
        return list;
    }

}
