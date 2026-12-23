package com.shatteredpixel.shatteredpixeldungeon;

import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Reaper;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DualBladeOni;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DeathKnight;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Fire;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.Inferno;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Burning;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathMarkBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.EtherealForm;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.HeavyWound;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invisibility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vulnerable;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.DM100;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Elemental;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.FlameSlime;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Mob;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.Tengu;
import com.shatteredpixel.shatteredpixeldungeon.actors.mobs.YogFist;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.LyreWaveFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.ShadowParticle;
import com.shatteredpixel.shatteredpixeldungeon.effects.particles.BlastParticle;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.PrismaticArmor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.DeathNoteWand;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfFireblast;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.WandOfLightning;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Blazing;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.enchantments.Shocking;
import com.shatteredpixel.shatteredpixeldungeon.items.weapon.melee.ZeldaSword;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.messages.Messages;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.MissileSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.shatteredpixel.shatteredpixeldungeon.ui.BuffIndicator;
import com.watabou.noosa.Image;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

public final class ChessKit {

    public static final int SLOTS = 3;
    // 单位反序列化时阵营后于构造函数写入，必须在触发时读实际阵营。
    private final ChessUnit owner;

    public ChessKit() { this(null); }

    ChessKit(ChessUnit owner) { this.owner = owner; }

    private boolean enemyKit() {
        return owner != null && owner.side == ChessUnit.SIDE_BLUE && DungeonChessEventController.standalone();
    }
    final ChessUndeadLantern lantern = new ChessUndeadLantern();
    final ChessEquipmentEffects effects = new ChessEquipmentEffects(this);
    final ChessNewGear extra = new ChessNewGear(this);
    public static final int BLOODTHIRST_SHIELD_CAP = 20;

    static {
        AntiMagic.RESISTS.add(ChessMagicDamage.class);
    }

    /** 本场战斗参与击杀追踪：victim -> 曾对其造成伤害的敌方单位集合（波初/波末清零）。 */
    private static final IdentityHashMap<Mob, Set<Mob>> battleContributors = new IdentityHashMap<>();
    /** 防止装备触发的法术/治疗护盾效果产生递归。 */
    private static int spellProcDepth = 0;
    private static boolean allySupportDepth = false;
    private static boolean proudLyreActive = false;
    private static boolean superVialDepth = false;

    final ChessGear[] gear = new ChessGear[SLOTS];
    ChessGear ankh;
    int rewardLife, rewardAttack, rewardMove;
    private int doranTicks;
    private int missileCooldown;
    private int bleedTicks;
    private int bleedSide = -1;
    private float healingRemainder;
    private float shieldingRemainder;
    private int leechRemainder;
    private boolean doranUsed, iceUsed;

    // 2026-12-10 中/高级装备战斗态计数器（resetBattle 清零，随 bundle 存取）
    private int disintegrationCooldown;
    private int bandageTicks;
    private int bandageUses;
    private int dodgeCount;
    private boolean magicPlateTriggered;
    private int corruptionCooldown;
    private int prismaticCount;
    private int soulCloakTicks;
    private int fireAuraTicks;
    private int flameHeartTicks;
    private int deathNoteTicks;
    private boolean paladinBroken;
    private int paladinHealTicks;
    private int paladinHealTotal;
    private int paladinHealDone;
    private boolean vigorTriggered;
    private int vigorHealTicks;
    private int vigorHealTotal;
    private int vigorHealDone;
    private int superVialCooldown;
    private int tftBladeGoldEarned;
    private int sawtoothGoldEarned;
    private static final int TFT_BLADE_GOLD_CAP = 12;
    private static final int SAWTOOTH_GOLD_CAP = 20;

    /** 重装僵尸等临时装备：只在本场生效，战斗结束清空，不进入永久背包。 */
    private final ArrayList<ChessGear> temporaryGear = new ArrayList<>();
    /** 下一次攻击强制暴击（小熊 3 星等）。 */
    private boolean forceNextCrit;
    /** 清高琴同回合去重时间戳，避免多目标 AoE/连锁在同一次攻击里重复发射多道音波。 */
    private float lastProudLyreTime = -1f;
    private int lyreReadyMs;
    private float lastDaggerTime = -1f;
    // 准备期增益经合成转移。开战后只保留本场部分，波末随其他计数器清零。
    int pendingRubyLife;
    private int battleRubyLife;

    public static ChessKit of(Char actor) {
        if (!(Dungeon.level instanceof ChessEventLevel) || !(actor instanceof Mob)) return null;
        Mob mob = (Mob) actor;
        return mob.chessUnit == null || mob.chessSummon || mob.chessShopDisplay
                ? null : mob.chessUnit.kit;
    }

    public static synchronized void clearBattleTracking() {
        battleContributors.clear();
    }

    public static synchronized void recordCombatDamage(Mob attacker, Mob victim) {
        if (attacker == null || victim == null || attacker == victim) return;
        if (attacker.chessUnit == null || victim.chessUnit == null) return;
        if (attacker.duelTeam < 0 || victim.duelTeam < 0 || attacker.duelTeam == victim.duelTeam) return;
        Set<Mob> set = battleContributors.get(victim);
        if (set == null) {
            set = Collections.newSetFromMap(new IdentityHashMap<>());
            battleContributors.put(victim, set);
        }
        set.add(attacker);
    }

    public static void onCombatDeath(Mob victim, Object cause) {
        if (victim == null || victim.chessUnit == null || !victim.dueling || victim.chessShopDisplay) return;
        if (DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        if (DungeonChessEventController.standalone()) {
            victim.chessUnit.kit.extra.closeBarrier();
            ChessSuperGolemDoll.onDeath(victim);
            ChessUndeadLantern.onDeath(victim);
        }
        Mob killer = null;
        if (cause instanceof Mob) {
            killer = (Mob) cause;
        } else if (victim.lastHitAttacker instanceof Mob) {
            killer = (Mob) victim.lastHitAttacker;
        }
        ArrayList<Mob> contributors = new ArrayList<>();
        synchronized (ChessKit.class) {
            Set<Mob> recorded = battleContributors.remove(victim);
            if (recorded != null) contributors.addAll(recorded);
        }
        if (killer != null && !contributors.contains(killer)) {
            contributors.add(killer);
        }
        for (Mob contributor : contributors) {
            if (contributor == null || contributor == victim || !contributor.isAlive()) continue;
            if (contributor.duelTeam < 0 || contributor.duelTeam == victim.duelTeam) continue;
            ChessKit ckit = of(contributor);
            if (ckit != null) {
                ckit.onParticipateKill(contributor, victim, contributor == killer);
            }
        }
    }

    /** 注魂法杖：对友军施加治疗或护盾时，自身也获得 50% 的效果。 */
    public static void onAllySupport(Mob source, Char ally, int amount, boolean healing) {
        if (allySupportDepth || amount <= 0 || source == null || ally == null || source == ally) return;
        if (!source.isAlive() || source.chessUnit == null || !(ally instanceof Mob)) return;
        Mob allyMob = (Mob) ally;
        if (allyMob.chessUnit == null || allyMob.duelTeam != source.duelTeam) return;
        ChessKit kit = of(source);
        if (kit == null || !kit.has(ChessGear.Kind.WAND_TRANSFUSION)) return;
        int selfAmount = Math.max(1, Math.round(amount * 0.5f));
        allySupportDepth = true;
        try {
            if (healing) {
                source.heal(selfAmount);
            } else {
                Buff.affect(source, ChessGearShield.class).incShield(selfAmount);
            }
        } finally {
            allySupportDepth = false;
        }
    }

    /** 超*凝血试管：战斗开始后每次获得或施加护盾/治疗时，发射绿色射线对 2 范围最近敌人造成数值 ×0.2 的魔法伤害，冷却 2 回合。 */
    public static void onRecoveryEvent(Mob source, Mob target, int amount) {
        if (superVialDepth || amount <= 0 || Dungeon.level == null) return;
        if (DungeonChessEventController.phase() != DungeonChessEventController.Phase.BATTLE) return;
        if (target != null && target.isAlive() && target.dueling) {
            ChessKit targetKit = of(target);
            if (targetKit != null) targetKit.tryFireSuperBloodVial(target, amount);
        }
        if (source != null && source != target && source.isAlive() && source.dueling) {
            ChessKit sourceKit = of(source);
            if (sourceKit != null) sourceKit.tryFireSuperBloodVial(source, amount);
        }
    }

    private void tryFireSuperBloodVial(Mob wearer, int amount) {
        if (superVialCooldown > 0 || !has(ChessGear.Kind.SUPER_BLOOD_VIAL) || Dungeon.level == null) return;
        Mob nearest = null;
        int bestDist = Integer.MAX_VALUE;
        for (Mob enemy : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!wearer.isChessOpponent(enemy) || !enemy.isAlive() || enemy.chessShopDisplay || !enemy.dueling) continue;
            if (enemy.chessInvulnerable() || enemy.invisible > 0 || wearer.chessLockBlocks(enemy)) continue;
            int d = Dungeon.level.distance(wearer.pos, enemy.pos);
            if (d <= 2 && d < bestDist) {
                bestDist = d;
                nearest = enemy;
            }
        }
        if (nearest == null) return;
        superVialCooldown = 2;
        int damage = Math.max(1, Math.round(amount * 0.2f));
        superVialDepth = true;
        try {
            if (wearer.sprite != null && wearer.sprite.parent != null) {
                Beam.HealthRay ray = new Beam.HealthRay(
                        wearer.sprite.center(), DungeonTilemap.raisedTileCenterToWorld(nearest.pos));
                ray.hardlight(0x44FF66);
                wearer.sprite.parent.add(ray);
            }
            recordCombatDamage(wearer, nearest);
            int lost = ChessDamage.hit(nearest, damage, new ChessMagicDamage(wearer.duelTeam), wearer);
            if (lost > 0) onSpell(wearer, nearest);
        } finally {
            superVialDepth = false;
        }
    }

    public ChessGear item(int slot) {
        return gear[slot];
    }

    private boolean inherentAnkh() {
        return DungeonChessEventController.standalone() && !effects.inherentRevival
                && (has(ChessGear.Kind.HIGH_EXPLOSIVE_ARMOR) || owner != null && owner.kind == 19 && Math.max(owner.star, owner.degradedFromStar) >= 3);
    }

    public boolean hasAnkh() {
        return !enemyKit() && (inherentAnkh() || (ankh != null && ankh.kind.isAnkh()));
    }

    boolean claimRevival() {
        if (enemyKit()) return false;
        if (inherentAnkh()) {
            effects.inherentRevival = true;
            return true;
        }
        return ankh != null && ankh.kind.isAnkh();
    }

    boolean useFragileRevival() {
        return !effects.inherentRevival && ankh != null && ankh.kind == ChessGear.Kind.FRAGILE_ANKH;
    }

    int deathRefund(int paid) {
        if (paid <= 0 || enemyKit()) return 0;
        if (DungeonChessEventController.standalone() && ankh != null && ankh.kind == ChessGear.Kind.BLOOD_BUN) {
            ankh = null;
            return Math.min(Math.round(paid * 1.2f), paid + 100);
        }
        // 自爆类单位（Boom僵尸、骷髅）特殊被动：死亡返还 65% 金币
        if (owner != null && (owner.kind == ChessUnit.KIND_BOOM_ZOMBIE || owner.kind == ChessUnit.KIND_SKELETON)) {
            return Math.max(1, Math.round(paid * 0.65f));
        }
        return Math.max(1, Math.round(paid * 0.3f));
    }

    boolean destroyFirst(ChessGear.Kind kind) {
        for (int i = 0; i < gear.length; i++) if (gear[i] != null && gear[i].kind == kind) {
            gear[i] = null;
            return true;
        }
        for (int i = 0; i < temporaryGear.size(); i++) if (temporaryGear.get(i).kind == kind) {
            temporaryGear.remove(i);
            return true;
        }
        return false;
    }

    public float criticalMultiplier(Mob attacker, ChessKit defender) {
        float scale = 1.5f;
        if (DungeonChessEventController.standalone()) {
            if (has(ChessGear.Kind.TYRANT_BLADE) || has(ChessGear.Kind.JEWELED_GAUNTLET))
                scale += Math.max(0, stats(attacker.chessUnit, attacker, false).crit - 100) / 100f;
            if (defender != null && defender.has(ChessGear.Kind.THORN_ARMOR)) scale *= 0.7f;
        }
        return scale;
    }

    /** 归属已由 Mob.damage 确定；普攻、技能、装备和带来源的持续伤害只在此结算一次。 */
    public static int adjustChessHit(Mob victim, Char source, Object effect, int damage) {
        return adjustChessHit(victim, source, effect, damage, false);
    }

    public static int adjustChessHit(Mob victim, Char source, Object effect, int damage, boolean magicPacket) {
        if (damage <= 0 || effect instanceof ChessDeathNoteDamage || !DungeonChessEventController.standalone()
                || !ChessAcidBlast.combatant(victim)) return damage;
        ChessKit kit = victim.chessUnit.kit;
        float factor = 1f;
        if (!victim.chessSummon && effect != null && !victim.trueDamageFloat) {
            boolean physical = Mob.isChessPhysicalDamage(effect);
            if (kit.extra.titan >= 25 && (physical || magicPacket || AntiMagic.RESISTS.contains(effect.getClass())))
                factor *= .75f;
            if (physical && victim.chessUnit.role() != ChessUnit.Role.TANK && kit.has(ChessGear.Kind.COLOSSUS_SHIELD))
                factor *= .70f;
            if ((physical || AntiMagic.RESISTS.contains(effect.getClass()))
                    && ChessEquipmentEffects.frontline(victim.chessUnit) && kit.has(ChessGear.Kind.STAR_NIGHT_CLOAK))
                factor *= .85f;
        }
        if (!(source instanceof Mob) || source == victim || !ChessAcidBlast.combatant(source))
            return factor == 1f ? damage : Math.round(damage * factor);
        Mob attacker = (Mob) source;
        if (attacker.chessSkillsSealed()) factor *= .75f;
        if (effect != null && !victim.chessSummon && kit.has(ChessGear.Kind.OMNI_GEM_ADAPT_ARMOR)
                && ChessEquipmentEffects.nearestEnemy(victim, attacker)) {
            if (damage < 12) damage = Math.max(0, damage - Random.IntRange(1, 5));
            else factor *= .55f;
        }
        if (victim.duelTeam != attacker.duelTeam && !victim.chessSummon
                && victim.chessUnit.kit.has(ChessGear.Kind.PROJECTILE_GUARD_ARMOR)
                && !com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.isNonCombatDot(effect)
                && Dungeon.level.distance(victim.pos, attacker.pos) > 1) factor *= 0.8f;
        return factor == 1f ? damage : Math.round(damage * factor);
    }

    /** 在 ChessLoot 已去重、尚未卸装或入复活队列时调用；原生自爆走 BoomZombie 或 Skeleton。 */
    static void blastOnDeath(Mob wearer) {
        if (!ChessAcidBlast.combatant(wearer) || ChessAcidBlast.nativeBlast(wearer.chessUnit)
                || wearer.chessSummon || !ChessAcidBlast.safeBlast(wearer.chessUnit)) return;
        int damage = Math.max(1, Math.round(wearer.HT * 0.20f));
        if (wearer.sprite != null && wearer.sprite.parent != null) {
            wearer.sprite.centerEmitter().burst(BlastParticle.FACTORY, 20);
            Sample.INSTANCE.play(Assets.Sounds.BLAST);
        }
        for (Mob other : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (!wearer.isChessOpponent(other) || !ChessAcidBlast.combatant(other)
                    || !Dungeon.level.adjacent(wearer.pos, other.pos)) continue;
            recordCombatDamage(wearer, other);
            ChessDamage.hit(other, damage, new ChessMagicDamage(wearer.duelTeam), wearer);
        }
    }

    public static boolean starNightProtected(Mob wearer) {
        return wearer.chessUnit != null && wearer.chessUnit.kit.effects.starNightUsed
                && DungeonChessEventController.standalone()
                && wearer.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Invulnerability.class) != null;
    }

    public static boolean witchBarrier(Char wearer) {
        if (!(wearer instanceof Mob) || !((Mob) wearer).dueling || wearer.HP * 2L <= wearer.HT
                || !DungeonChessEventController.standalone()) return false;
        ChessKit kit = of(wearer);
        return kit != null && kit.has(ChessGear.Kind.WITCH_CLOAK);
    }

    public static boolean quicksilverBarrier(Mob wearer) {
        return ChessNewGear.purified(wearer);
    }

    public static boolean blocksChessControl(Mob wearer) {
        return ChessNewGear.purified(wearer) || ChessNewGear.steady(wearer);
    }

    public static int debuffTurns(Char wearer, int turns) {
        return Math.round(ChessNewGear.duration(wearer, turns));
    }

    public static void activeSkillCast(Mob wearer) {
        ChessNewGear.activeCast(wearer);
    }

    public static Mob forcedTarget(Mob mob) {
        if (mob == null) return null;
        if (DungeonChessEventController.standalone() && mob.chessUnit != null && mob.dueling) {
            if (blocksChessControl(mob)) return null;
            Mob golem = ChessSuperGolemDoll.forcedTarget(mob);
            if (golem != null) return golem;
        }
        return mob.chessUnit != null && mob.dueling && DungeonChessEventController.standalone()
                ? mob.chessUnit.kit.effects.tauntTarget(mob) : null;
    }

    public static void advanceSummon(Mob mob) {
        if (mob.chessUnit != null && mob.dueling && mob.chessSummon && DungeonChessEventController.standalone())
            mob.chessUnit.kit.effects.turns++;
    }

    public int beforeHealthLoss(Mob wearer, int damage) {
        if (wearer instanceof Reaper
                && !((Reaper) wearer).secondPhase()) {
            damage = Math.min(damage, 1);
        }
        return DungeonChessEventController.standalone() ? effects.beforeLoss(wearer, damage) : damage;
    }

    public static void afterHealthLoss(Mob wearer, int before) {
        if (wearer.chessUnit != null && wearer.dueling && DungeonChessEventController.standalone()) {
            ChessSuperGolemDoll.onHealthLoss(wearer);
            wearer.chessUnit.kit.extra.afterLoss(wearer, before);
            wearer.chessUnit.kit.effects.afterLoss(wearer, before);
        }
    }

    public ChessGear ankh() {
        return ankh;
    }

    public String slotsText() {
        StringBuilder text = new StringBuilder();
        for (int slot = 0; slot < SLOTS; slot++) {
            ChessGear item = gear[slot];
            text.append('\n').append(Messages.get(ChessGear.class, "slot", slot + 1,
                    item == null ? Messages.get(ChessGear.class, "empty") : item.kind.title()));
            if (item != null) text.append("\n").append(item.description());
        }
        if (ankh != null) text.append("\n").append(ankh.kind.title());
        return text.toString();
    }

    int openSlot() {
        for (int i = 0; i < gear.length; i++) if (gear[i] == null) return i;
        return -1;
    }

    public boolean has(ChessGear.Kind kind) {
        for (ChessGear item : gear) if (item != null && item.kind == kind) return true;
        for (ChessGear item : temporaryGear) if (item != null && item.kind == kind) return true;
        return false;
    }

    public int count(ChessGear.Kind kind) {
        if (DungeonChessEventController.standalone() && kind == ChessGear.Kind.STONE_GOLEM_DOLL)
            return has(kind) ? 1 : 0;
        int n = 0;
        for (ChessGear item : gear) if (item != null && item.kind == kind) n++;
        for (ChessGear item : temporaryGear) if (item != null && item.kind == kind) n++;
        return n;
    }

    public static final class Stats {
        public int minAttack, maxAttack, minDefense, maxDefense;
        int minBlock, block, flatLife, lifePercent, attackSpeed, moveSpeed, magic, recover, crit, leech;
        /** 百分比攻击加成（包含蛮族皮甲/暗杀之刃/青釭剑/月刃/钻石巨锤等）。 */
        int attackPercent;
        /** 基于基础攻击力的百分比加成（死亡之刃每层 +2%）。 */
        int baseAttackPercent;
        /** 魔抗、火焰抗性、电流抗性区间。 */
        int minMagicResist, maxMagicResist;
        int minFireResist, maxFireResist;
        int minShockResist, maxShockResist;
        /** 精准/闪避百分比修正，额外攻击距离，法伤固定加成。 */
        int accuracy, evasion, reach;
        int minSpellBonus, maxSpellBonus;

        public int attackSpeedBonus() { return attackSpeed; }

        public int extraReach() { return reach; }

        public int minSpellBonus() { return minSpellBonus; }

        public int maxSpellBonus() { return maxSpellBonus; }

        public int recoverBonus() { return recover; }

        public int magicBonus() { return magic; }

        /** 面板展示用的实际攻击区间（含平加、百分比与死亡之刃基础百分比）。 */
        public int[] effectiveAttackRange(ChessUnit unit, int bonus) {
            return effectiveAttackRange(unit, bonus, 0);
        }

        public int[] effectiveAttackRange(ChessUnit unit, int bonus, int maxBonus) {
            int baseMin = Math.max(1, unit.attackMin);
            int baseMax = Math.max(baseMin, unit.attackMax);
            int low = Math.max(1, Math.round((baseMin + minAttack + bonus) * (1f + attackPercent / 100f)
                    + baseMin * (baseAttackPercent / 100f)));
            int high = Math.max(low, Math.round((baseMax + maxAttack + bonus + Math.max(0, maxBonus)) * (1f + attackPercent / 100f)
                    + baseMax * (baseAttackPercent / 100f)));
            return new int[]{low, high};
        }

        /** 额外攻击力区间（含平加、百分比、死亡之刃基础百分比与动态攻击加值，最小为 0）。 */
        public int[] extraAttackRange(ChessUnit unit, int bonus) {
            return extraAttackRange(unit, bonus, 0);
        }

        public int[] extraAttackRange(ChessUnit unit, int bonus, int maxBonus) {
            if (unit == null) return new int[]{0, 0};
            int baseMin = Math.max(1, unit.attackMin);
            int baseMax = Math.max(baseMin, unit.attackMax);
            int[] eff = effectiveAttackRange(unit, bonus, maxBonus);
            int extraMin = Math.max(0, eff[0] - baseMin);
            int extraMax = Math.max(extraMin, eff[1] - baseMax);
            return new int[]{extraMin, extraMax};
        }

        /** 按额外攻击力区间 × scale 掷点（用于明确标注“受额外攻击力加成”的技能）。 */
        public int rollExtraAttackBonus(ChessUnit unit, int bonus, int maxBonus, float scale) {
            if (unit == null || scale <= 0f) return 0;
            int[] extra = extraAttackRange(unit, bonus, maxBonus);
            if (extra[1] <= 0) return 0;
            return Math.round(Random.NormalIntRange(extra[0], extra[1]) * scale);
        }

        /** 面板展示用：按比例叠加额外攻击力后的技能伤害区间。 */
        public int[] scaledExtraRange(int baseMin, int baseMax, ChessUnit unit, int bonus, int maxBonus, float scale) {
            int[] extra = extraAttackRange(unit, bonus, maxBonus);
            int low = Math.max(1, baseMin + Math.round(extra[0] * scale));
            int high = Math.max(low, baseMax + Math.round(extra[1] * scale));
            return new int[]{low, high};
        }
    }

    public Stats stats(ChessUnit unit, Char actor, boolean melee) {
        Stats s = new Stats();
        s.minAttack = s.maxAttack = rewardAttack;
        if (unit.kind == ChessUnit.KIND_ZOMBIE_DOG && unit.star >= 3) s.maxAttack += 2;
        s.lifePercent = rewardLife;
        s.moveSpeed = rewardMove;
        boolean water = actor != null && Dungeon.level != null && actor.pos >= 0
                && actor.pos < Dungeon.level.length() && Dungeon.level.water[actor.pos];
        // 棋子基础防御（坦克升星/稀有棋子）
        s.minDefense += unit.defenseMin;
        s.maxDefense += unit.defenseMax;
        if (unit.kind == ChessUnit.KIND_ANTI_MAGIC_GARGOYLE) {
            s.minMagicResist += Math.max(0, unit.star - 1);
            s.maxMagicResist += unit.star >= 3 ? 15 : unit.star == 2 ? 13 : 12;
        }
        if (unit.kind == ChessUnit.KIND_DUAL_BLADE_ONI && unit.star >= 3) s.leech += 50;
        // 寄居蟹「缩壳」：不行动期间基础防御力提升至 3～5（装备防御在其上叠加）
        if (actor != null && actor.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ChessSkillBuffs.HermitShell.class) != null) {
            s.minDefense += Math.max(0, 3 - unit.defenseMin);
            s.maxDefense += Math.max(0, 5 - unit.defenseMax);
        }
        // 棋子基础攻速与暴击（射手升星、集束火箭、刺客）
        s.attackSpeed += unit.baseAttackSpeed;
        s.crit += unit.critChance;
        ArrayList<ChessGear> all = new ArrayList<>();
        for (ChessGear item : gear) if (item != null) all.add(item);
        all.addAll(temporaryGear);
        boolean solo = DungeonChessEventController.standalone();
        // 同名基础属性逐件计算；条件特效、成长值和触发次数只取一件。
        java.util.EnumSet<ChessGear.Kind> seen = solo ? java.util.EnumSet.noneOf(ChessGear.Kind.class) : null;
        int bloodTyrantCount = 0;
        int immortalCloakCount = 0;
        for (ChessGear item : all) {
            if (item == null) continue;
            boolean special = !solo || seen.add(item.kind);
            if (item.kind.standaloneOnly()) {
                if (solo) {
                    if (item.kind == ChessGear.Kind.IMMORTAL_HEART) s.flatLife += item.heartLife;
                    else effects.addStats(s, unit, actor, item.kind, special);
                }
                continue;
            }
            switch (item.kind) {
                case ZELDA: s.minAttack++; s.maxAttack += unit.star >= 2 ? 4 : 1; break;
                case MALAY:
                    if (solo) { s.attackPercent += 12; s.attackSpeed += 10; break; }
                    // Original event stats fall through.
                case PLAIN_SWORD: s.minAttack++; s.maxAttack += 3; break;
                case GLOVES: s.maxAttack++; s.crit += 15; break;
                case DAGGER: s.attackSpeed += 15; break;
                case RUSTED_DAGGER: s.attackPercent += 8; break;
                case CUDGEL: s.magic += 10; break;
                case BLOOD_VIAL: s.recover += 10; break;
                case CLOAK: s.magic += 5; s.maxDefense++; break;
                case CLOTH: s.maxDefense++; s.moveSpeed += 10; break;
                case LOCK_MAIL: s.minDefense++; s.maxDefense++; break;
                case DORAN: s.flatLife += 5; break;
                case WATER_ARMOR:
                    s.flatLife += 15;
                    s.maxDefense++;
                    if (special && water) { s.minDefense++; s.maxDefense += 3; }
                    break;
                case ICE_ARMOR: s.maxDefense += 2; break;
                case BARBARIAN_ARMOR:
                    s.flatLife += 3;
                    //2026-12-09 用户需求：近战攻击加成从 +1~1 改为 +10% 攻击力
                    if (special && melee) s.attackPercent += 10;
                    break;
                case CRYSTAL_ARMOR:
                    if (special) s.flatLife += solo ? bestGrowth(item.kind).crystalLife : item.crystalLife;
                    break;
                case MAGIC_MISSILE: s.magic += 15; break;
                case QUARTERSTAFF: s.minAttack++; s.maxAttack += 3; s.block += 2; break;
                case SICKLE: s.minAttack++; s.maxAttack += 2; break;
                case NUNCHAKU: s.attackSpeed += 30; s.maxAttack += 2; s.block += 2; break;
                case MOSS:
                    s.flatLife += 40;
                    s.recover += 15;
                    break;
                case VIGOR:
                    if (solo) s.flatLife += 10;
                    s.minMagicResist += 2; s.maxMagicResist += 3;
                    s.recover += 10;
                    if (special && actor != null && actor.HP * 2 < actor.HT) s.recover += 15;
                    break;
                case DISINTEGRATION: s.magic += 30; break;
                case DARK_STAFF: s.lifePercent -= solo ? 10 : 20; s.magic += solo ? 20 : 35; break;
                case RUBY_SWORD: s.attackPercent += 10; s.leech += 10; break;
                case IRON_NUNCHAKU: s.attackSpeed += 50; break;
                case MAIL:
                    s.minDefense += 2; s.maxDefense += 4;
                    if (solo) s.flatLife += 10;
                    break;

                // ---- 高级装备 ----
                case ASSASSINS_BLADE: s.attackSpeed += 10; s.attackPercent += 10; break;
                case QINGGANG_SWORD: s.attackPercent += 15; break;
                case MOON_BLADE: s.attackSpeed += 33; s.attackPercent += 15; break;
                case WHIP: s.attackSpeed += 30; s.reach += 1; break;
                case PROUD_LYRE: s.flatLife += 15; s.magic += 15; break;
                case COLOSSUS_SHIELD:
                    s.minDefense += solo ? 3 : 2; s.maxDefense += solo ? 6 : 5;
                    if (solo) s.flatLife += 32;
                    break;
                case DIAMOND_GREAT_HAMMER:
                    if (special && melee) s.attackPercent += 50;
                    s.accuracy -= solo ? 10 : 15;
                    s.moveSpeed -= 20;
                    if (solo) s.attackSpeed -= 10;
                    break;
                case DEATH_BLADE:
                    s.attackPercent += 10;
                    if (special) s.baseAttackPercent += (solo ? bestGrowth(item.kind) : item).deathBladeStacks * 2;
                    break;
                case BLOODTHIRST_SWORD:
                    s.attackPercent += 10;
                    s.minMagicResist += 1;
                    s.maxMagicResist += 2;
                    s.leech += 15;
                    break;
                case ENERGY_CANNON:
                    s.attackSpeed += 66;
                    s.reach += 2;
                    if (solo) s.attackPercent += 15;
                    break;
                case PRISMATIC_ARMOR:
                    if (solo) {
                        s.flatLife += 60;
                        s.minMagicResist += 2; s.maxMagicResist += 5;
                        s.minDefense += 2; s.maxDefense += 5;
                        s.minShockResist += 2; s.maxShockResist += 5;
                        s.minFireResist += 2; s.maxFireResist += 5;
                    } else {
                        s.minMagicResist += 1; s.maxMagicResist += 3;
                        s.minDefense += 1; s.maxDefense += 3;
                        s.minShockResist += 1; s.maxShockResist += 3;
                        s.minFireResist += 1; s.maxFireResist += 3;
                    }
                    break;
                case BLOOD_TYRANT_ARMOR:
                    s.lifePercent += 12;
                    if (special) bloodTyrantCount++;
                    break;
                case PALADIN_ARMOR:
                    if (!paladinBroken) {
                        s.flatLife += 25;
                        s.minDefense += 1; s.maxDefense += 4;
                        s.minMagicResist += 1; s.maxMagicResist += 2;
                    }
                    break;
                case WAND_LIGHTNING:
                    s.magic += 30;
                    s.minSpellBonus += 1; s.maxSpellBonus += 3;
                    break;
                case DEATH_NOTE: break;
                case FLAME_HEART: s.flatLife += 100; break;

                // ---- 新增中阶装备 ----
                case BATTLE_BANDAGE: s.flatLife += 10; s.maxMagicResist += 2; break;
                case STONE_GOLEM_DOLL: break;
                case MAGIC_PLATE:
                    s.minMagicResist += solo ? 2 : 1; s.maxMagicResist += solo ? 5 : 3;
                    if (solo) s.flatLife += 40;
                    break;
                case WAND_CORRUPTION: s.magic += 10; break;
                case WAND_PRISMATIC_LIGHT: s.magic += 10; break;
                case WAND_TRANSFUSION: s.magic += 10; break;
                case ARMOR_OF_CHANGE: {
                    int def = ChessGear.armorOfChangeDefense();
                    s.minDefense += def;
                    s.maxDefense += def;
                    s.flatLife += 10;
                    break;
                }
                case SAWTOOTH_SCIMITAR: s.attackPercent += 15; break;
                case IMMORTAL_CLOAK:
                    s.flatLife += 25;
                    if (special) immortalCloakCount++;
                    break;
                case SOUL_CLOAK: s.lifePercent -= 15; s.evasion += 40; break;
                case TFT_BLADE: s.attackSpeed += 25; break;
                case LONGSWORD: s.attackPercent += 18; break;
                case PAGODA_ROD: s.accuracy += 15; s.attackPercent += 18; break;
                case ASSASSIN_LIGHT_ARMOR: s.evasion += 15; s.maxDefense += 1; s.moveSpeed += 50; break;
                case RATTAN_ARMOR: s.flatLife += 30; s.maxDefense += 2; break;
                case KNIGHT_PLATE: s.minDefense += 3; s.maxDefense += 3; break;
                case FIRE_AURA_ARMOR: s.flatLife += 15; break;
                default: break;
            }
        }
        // 依赖最终最大生命的动态加成（霸王铠甲 +0.03*HT 最大攻击；不朽斗篷 +0.003*HT 吸血比例）
        if (bloodTyrantCount > 0 || immortalCloakCount > 0) {
            int effHp = actor != null && actor.HT > 0
                    ? actor.HT
                    : Math.max(1, Math.round((unit.maxHp + s.flatLife) * (1f + s.lifePercent / 100f)));
            if (bloodTyrantCount > 0) {
                s.maxAttack += Math.round(effHp * 0.03f * bloodTyrantCount);
            }
            if (immortalCloakCount > 0) {
                s.leech += Math.round(effHp * 0.3f * immortalCloakCount);
            }
        }
        return s;
    }

    public int maxHealth(ChessUnit unit) {
        return unit.kind == ChessUnit.KIND_REAPER ? 16 : modifiedHealth(unit);
    }

    public int reaperBonus(ChessUnit unit) {
        return Math.max(0, modifiedHealth(unit) - 16);
    }

    public static int reaperSecondPhaseBaseHp(ChessUnit unit) {
        if (unit == null) return 150;
        int star = Math.max(1, Math.min(3, unit.star));
        return star >= 3 ? 450 : star == 2 ? 250 : 150;
    }

    int combatMaxHealth(Mob mob) {
        if (mob instanceof Reaper
                && ((Reaper) mob).secondPhase()) {
            return reaperSecondPhaseBaseHp(mob.chessUnit) + reaperBonus(mob.chessUnit);
        }
        return maxHealth(mob.chessUnit);
    }

    private int modifiedHealth(ChessUnit unit) {
        Stats s = stats(unit, null, false);
        int growth = unit.kind == ChessUnit.KIND_REAPER ? unit.reaperGrowth() : 0;
        int base = Math.max(1, Math.round((unit.maxHp + growth + s.flatLife) * (1 + s.lifePercent / 100f)));
        base += battleRubyLife;
        // A mid-battle star downgrade rebuilds max HP; it must neither erase nor amplify timed HP.
        return DungeonChessEventController.standalone() && DungeonChessEventController.phase() == DungeonChessEventController.Phase.BATTLE
                ? base + extra.temporaryLife() : base;
    }

    public int attackRoll(Mob mob, boolean melee) {
        Stats s = stats(mob.chessUnit, mob, melee);
        int baseMin = Math.max(1, mob.chessUnit.attackMin);
        int baseMax = Math.max(baseMin, mob.chessUnit.attackMax);
        int bonus = Math.max(0, mob.chessAttackBonus());
        int maxBonus = Math.max(0, mob.chessMaxAttackBonus());
        int roll = Random.NormalIntRange(baseMin + s.minAttack + bonus, baseMax + s.maxAttack + bonus + maxBonus);
        float total = roll * (1f + s.attackPercent / 100f);
        if (s.baseAttackPercent != 0) {
            total += Random.NormalIntRange(baseMin, baseMax) * (s.baseAttackPercent / 100f);
        }
        int result = Math.max(1, Math.round(total));
        if (mob instanceof DeathKnight)
            return ((DeathKnight) mob).applyFury(result);
        if (mob instanceof DualBladeOni)
            return ((DualBladeOni) mob).applyRage(result);
        return result;
    }

    public boolean critical(Mob mob) {
        if (forceNextCrit) {
            forceNextCrit = false;
            return true;
        }
        int crit = stats(mob.chessUnit, mob, false).crit;
        return crit > 0 && Random.Int(100) < crit;
    }

    public void forceNextCrit() {
        forceNextCrit = true;
    }

    public void addTemporaryGear(ChessGear item) {
        if (item != null) temporaryGear.add(item);
    }

    public void clearTemporaryGear() {
        temporaryGear.clear();
    }

    public boolean hasTemporaryGear() {
        return !temporaryGear.isEmpty();
    }

    /** 只读临时装备列表（重装僵尸脚下图标等展示用）。 */
    public java.util.List<ChessGear> temporaryGearList() {
        return Collections.unmodifiableList(temporaryGear);
    }

    public int armor(Mob mob, boolean physical) {
        Stats s = stats(mob.chessUnit, mob, false);
        int defense = s.maxDefense == 0 ? 0 : Random.NormalIntRange(s.minDefense, s.maxDefense);
        return defense + (physical && s.block > 0 ? Random.NormalIntRange(s.minBlock, s.block) : 0);
    }

    public int magicResistRoll(Mob mob) {
        Stats s = stats(mob.chessUnit, mob, false);
        if (s.maxMagicResist <= 0) return 0;
        return Random.NormalIntRange(s.minMagicResist, s.maxMagicResist);
    }

    public int fireResistRoll(Mob mob) {
        Stats s = stats(mob.chessUnit, mob, false);
        if (s.maxFireResist <= 0) return 0;
        return Random.NormalIntRange(s.minFireResist, s.maxFireResist);
    }

    public int shockResistRoll(Mob mob) {
        Stats s = stats(mob.chessUnit, mob, false);
        if (s.maxShockResist <= 0) return 0;
        return Random.NormalIntRange(s.minShockResist, s.maxShockResist);
    }

    public boolean isImmuneTo(Class effect) {
        if (effect == null) return false;
        if (has(ChessGear.Kind.FLAME_HEART)) {
            if (Burning.class.isAssignableFrom(effect)
                    || Blazing.class.isAssignableFrom(effect)
                    || Fire.class.isAssignableFrom(effect)
                    || Inferno.class.isAssignableFrom(effect)
                    || WandOfFireblast.class.isAssignableFrom(effect)
                    || Elemental.FireElemental.class.isAssignableFrom(effect)
                    || FlameSlime.class.isAssignableFrom(effect)
                    || YogFist.BurningFist.class.isAssignableFrom(effect)) {
                return true;
            }
        }
        return false;
    }

    public static boolean isFireDamageSource(Object src) {
        if (src == null) return false;
        return PrismaticArmor.isFireSource(src)
                || src instanceof Fire
                || src instanceof Inferno
                || src instanceof Blazing
                || src instanceof WandOfFireblast
                || src instanceof Elemental.FireElemental
                || src instanceof FlameSlime
                || src instanceof YogFist.BurningFist
                || Char.Property.FIERY.resistances().contains(src.getClass())
                || Char.Property.FIERY.immunities().contains(src.getClass());
    }

    public static boolean isShockDamageSource(Object src) {
        if (src == null) return false;
        return PrismaticArmor.isShockSource(src)
                || src instanceof DM100.LightningBolt
                || src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep.LightningBolt
                || src instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HornedSheep.ChessLightningDamage
                || src instanceof Shocking
                || src instanceof Elemental.ShockElemental
                || src instanceof Tengu.BombAbility
                || src instanceof Tengu.BombAbility.BombItem
                || Char.Property.ELECTRIC.resistances().contains(src.getClass());
    }

    public float moveMultiplier(Mob mob) {
        return Math.max(0.2f, 1f + stats(mob.chessUnit, mob, false).moveSpeed / 100f);
    }

    public float attackMultiplier(Mob mob) {
        return Math.max(0.2f, 1f + stats(mob.chessUnit, mob, false).attackSpeed / 100f);
    }

    public float accuracyMultiplier(Mob mob) {
        return Math.max(0.1f, 1f + stats(mob.chessUnit, mob, false).accuracy / 100f);
    }

    public float evasionMultiplier(Mob mob) {
        return Math.max(0.1f, 1f + stats(mob.chessUnit, mob, false).evasion / 100f);
    }

    public int extraReach(Mob mob) {
        return stats(mob.chessUnit, mob, false).reach;
    }

    public int amplifyRecovery(Mob mob, int amount, boolean healing) {
        int boost = stats(mob.chessUnit, mob, false).recover;
        int shieldBonus = !healing && amount > 0 && DungeonChessEventController.standalone()
                && mob.dueling && has(ChessGear.Kind.SHIELD_CONVERTER)
                ? ChessNewGear.shieldBonus(DungeonChessEventController.wave()) : 0;
        if (boost == 0) return amount + shieldBonus;
        float extra = amount * boost / 100f + (healing ? healingRemainder : shieldingRemainder);
        int whole = (int) (extra + 0.00001f);
        if (healing) healingRemainder = Math.max(0, extra - whole);
        else shieldingRemainder = Math.max(0, extra - whole);
        return amount + whole + shieldBonus;
    }

    private ChessGear bestGrowth(ChessGear.Kind kind) {
        ChessGear best = null;
        for (ChessGear candidate : gear) {
            if (candidate != null && candidate.kind == kind && (best == null
                    || candidate.crystalLife > best.crystalLife
                    || candidate.deathBladeStacks > best.deathBladeStacks)) best = candidate;
        }
        for (ChessGear candidate : temporaryGear) {
            if (candidate != null && candidate.kind == kind && (best == null
                    || candidate.crystalLife > best.crystalLife
                    || candidate.deathBladeStacks > best.deathBladeStacks)) best = candidate;
        }
        return best;
    }

    public void resetBattle() {
        lantern.reset();
        effects.reset();
        extra.reset();
        doranUsed = iceUsed = false;
        doranTicks = missileCooldown = bleedTicks = 0;
        healingRemainder = 0;
        shieldingRemainder = 0;
        leechRemainder = 0;
        forceNextCrit = false;
        temporaryGear.clear();

        disintegrationCooldown = 0;
        bandageTicks = 0;
        bandageUses = 0;
        dodgeCount = 0;
        magicPlateTriggered = false;
        corruptionCooldown = 0;
        prismaticCount = 0;
        soulCloakTicks = 0;
        fireAuraTicks = 0;
        flameHeartTicks = 0;
        deathNoteTicks = 0;
        paladinBroken = false;
        paladinHealTicks = 0;
        paladinHealTotal = 0;
        paladinHealDone = 0;
        vigorTriggered = false;
        vigorHealTicks = 0;
        vigorHealTotal = 0;
        vigorHealDone = 0;
        superVialCooldown = 0;
        tftBladeGoldEarned = 0;
        sawtoothGoldEarned = 0;
        lastProudLyreTime = lastDaggerTime = -1f;
        lyreReadyMs = battleRubyLife = 0;
    }

    public static int openingProgress(ChessUnit unit) {
        if (unit == null || !DungeonChessEventController.standalone()) return 0;
        return (unit.kit.has(ChessGear.Kind.STAR_NIGHT_CLOAK) ? 1 : 0)
                + (unit.kit.has(ChessGear.Kind.ICEVEIN_ARMOR) ? 4 : 0);
    }

    // 首发剩余等待本身就是「原冷却 - 原进度」；开战只再扣一次额外进度。
    public static int repeatCooldown(ChessUnit unit, int turns) {
        if (unit == null || turns <= 0 || !DungeonChessEventController.standalone()) return turns;
        int reduction = unit.kit.has(ChessGear.Kind.BLUE_BUFF) ? 1 : 0;
        if (unit.kit.has(ChessGear.Kind.STAR_NIGHT_CLOAK) && !ChessEquipmentEffects.frontline(unit)) reduction++;
        return Math.max(1, turns - reduction);
    }

    /** 每波开战部署后调用：巨像之盾开局护盾、灵魂披风开局无实体+隐身。 */
    public void onBattleStart(Mob wearer) {
        if (wearer == null || !wearer.isAlive()) return;
        if (pendingRubyLife > 0) {
            battleRubyLife = pendingRubyLife;
            pendingRubyLife = 0;
            if (wearer.chessUnit.kind != ChessUnit.KIND_REAPER) {
                wearer.HT += battleRubyLife;
                wearer.HP += battleRubyLife;
            }
            wearer.chessUnit.hp = wearer.HP;
        }
        if (DungeonChessEventController.standalone()) {
            if (has(ChessGear.Kind.SHIELD_CONVERTER) && wearer.shieldPool() != null) {
                wearer.shieldPool().addCapacity(ChessNewGear.shieldBonus(DungeonChessEventController.wave()));
            }
            if (wearer instanceof com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie) {
                ((com.shatteredpixel.shatteredpixeldungeon.actors.mobs.HeavyZombie) wearer)
                        .grantChessGear(DungeonChessEventController.wave());
            }
            effects.start(wearer);
            extra.start(wearer);
            int progress = openingProgress(wearer.chessUnit);
            if (progress > 0 && !wearer.chessSummon && !wearer.chessShopDisplay)
                wearer.advanceChessOpening(progress);
        }
        if (has(ChessGear.Kind.COLOSSUS_SHIELD)) {
            int shield = Math.max(1, Math.round(wearer.HT * 0.10f));
            Buff.affect(wearer, ChessGearShield.class).incShield(shield);
        }
        if (has(ChessGear.Kind.SOUL_CLOAK)) {
            Buff.prolong(wearer, EtherealForm.class, 1f);
            Buff.prolong(wearer, Invisibility.class, 1f);
        }
    }

    public void tick(Mob wearer) {
        if (DungeonChessEventController.standalone()) effects.tick(wearer);
        if (missileCooldown > 0) missileCooldown--;
        if (disintegrationCooldown > 0) disintegrationCooldown--;
        if (corruptionCooldown > 0) corruptionCooldown--;
        if (superVialCooldown > 0) superVialCooldown--;
        if (bleedTicks > 0) {
            bleedTicks--;
            ChessDamage.hit(wearer, 1, new ChessDamage(bleedSide), null);
        }
        if (!wearer.isAlive()) return;
        if (doranTicks > 0) {
            wearer.heal((doranTicks & 1) == 0 ? 3 : 2);
            doranTicks--;
        }
        if (paladinHealTicks > 0) {
            int step = (paladinHealTotal - paladinHealDone + paladinHealTicks - 1) / paladinHealTicks;
            paladinHealTicks--;
            paladinHealDone += step;
            if (step > 0) wearer.heal(step);
        }
        if (vigorHealTicks > 0) {
            int step = (vigorHealTotal - vigorHealDone + vigorHealTicks - 1) / vigorHealTicks;
            vigorHealTicks--;
            vigorHealDone += step;
            if (step > 0) wearer.heal(step);
        }
        if (has(ChessGear.Kind.MOSS)) {
            int terrain = Dungeon.level.map[wearer.pos];
            if (terrain == Terrain.GRASS || terrain == Terrain.HIGH_GRASS || terrain == Terrain.FURROWED_GRASS) {
                wearer.heal(3);
            }
        }
        // 战斗绷带：每 8 回合恢复自身 4% 已损生命，独立棋局 10 次，主线事件 5 次
        if (has(ChessGear.Kind.BATTLE_BANDAGE) && bandageUses < (DungeonChessEventController.standalone() ? 10 : 5)) {
            bandageTicks++;
            if (bandageTicks >= 8) {
                bandageTicks = 0;
                bandageUses++;
                int missing = Math.max(0, wearer.HT - wearer.HP);
                if (missing > 0) {
                    wearer.heal(Math.max(1, Math.round(missing * 0.04f)));
                }
            }
        }
        // 灵魂披风：此后每 3 回合获得 1 回合无实体
        if (has(ChessGear.Kind.SOUL_CLOAK)) {
            soulCloakTicks++;
            if (soulCloakTicks >= 3) {
                soulCloakTicks = 0;
                Buff.prolong(wearer, EtherealForm.class, 1f);
            }
        }
        // 烈火之心：每 5 回合对 1 范围所有敌人施加 2 回合灼烧
        if (has(ChessGear.Kind.FLAME_HEART)) {
            flameHeartTicks++;
            if (flameHeartTicks >= 5) {
                flameHeartTicks = 0;
                for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
                    if (!wearer.isChessOpponent(m) || wearer.chessLockBlocks(m)) continue;
                    if (Dungeon.level.distance(wearer.pos, m.pos) <= 1) {
                        Buff.affect(m, Burning.class).reignite(m, 2f);
                    }
                }
            }
        }
        // 赤炎小甲：每 5 回合对 1 范围最近的敌人施加 6 回合灼烧与 2 层 6 回合重伤
        if (has(ChessGear.Kind.FIRE_AURA_ARMOR)) {
            fireAuraTicks++;
            if (fireAuraTicks >= 5) {
                Mob nearest = null;
                int bestDist = Integer.MAX_VALUE;
                for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
                    if (!wearer.isChessOpponent(m) || wearer.chessLockBlocks(m)) continue;
                    int d = Dungeon.level.distance(wearer.pos, m.pos);
                    if (d <= 1 && d < bestDist) {
                        bestDist = d;
                        nearest = m;
                    }
                }
                if (nearest != null) {
                    fireAuraTicks = 0;
                    Buff.affect(nearest, Burning.class).reignite(nearest, 6f);
                    Buff.affect(nearest, HeavyWound.class).wound(2, 6f);
                }
            }
        }
        // 死亡笔记：每 10 回合处决场上随机敌方非 BOSS 单位（无敌方非 BOSS 时对敌方 BOSS 施加死亡笔记效果），不处决友军
        if (has(ChessGear.Kind.DEATH_NOTE)) {
            deathNoteTicks++;
            if (deathNoteTicks >= 10) {
                deathNoteTicks = 0;
                triggerDeathNote(wearer);
            }
        }
    }

    private void triggerDeathNote(Mob wearer) {
        if (Dungeon.level == null) return;
        ArrayList<Mob> nonBosses = new ArrayList<>();
        ArrayList<Mob> bosses = new ArrayList<>();
        for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
            if (m == null || m == wearer || !m.isAlive()) continue;
            if (m.chessUnit == null || m.chessShopDisplay || m.chessIntro || !m.dueling) continue;
            if (!wearer.isChessOpponent(m)) continue;
            if (ChessEventLevel.isBenchCell(m.pos)) continue;
            boolean isBoss = m.chessBoss
                    || Char.hasProp(m, Char.Property.BOSS)
                    || Char.hasProp(m, Char.Property.MINIBOSS);
            if (isBoss) bosses.add(m);
            else nonBosses.add(m);
        }
        ArrayList<Mob> candidates = nonBosses.isEmpty() ? bosses : nonBosses;
        if (candidates.isEmpty()) return;
        Mob target = Random.element(candidates);
        boolean isBoss = nonBosses.isEmpty();
        if (isBoss) {
            if (target.buff(DeathMarkBuff.class) == null && !target.isImmune(DeathMarkBuff.class)) {
                Buff.affect(target, DeathMarkBuff.class);
                if (target.sprite != null) {
                    target.sprite.centerEmitter().burst(ShadowParticle.CURSE, 10);
                    target.sprite.showStatus(CharSprite.WARNING, "死亡笔记");
                }
                Sample.INSTANCE.play(Assets.Sounds.CURSED);
            }
        } else {
            boolean prevIgnore = target.chessIgnoreTeamDamage;
            target.chessIgnoreTeamDamage = true;
            Char prevAttacker = target.lastHitAttacker;
            target.lastHitAttacker = wearer;
            try {
                target.damage(DeathNoteWand.LETHAL_DAMAGE, new ChessDeathNoteDamage(wearer.duelTeam));
            } finally {
                target.lastHitAttacker = prevAttacker;
                target.chessIgnoreTeamDamage = prevIgnore;
            }
            if (target.sprite != null) {
                target.sprite.centerEmitter().burst(ShadowParticle.CURSE, 12);
                target.sprite.showStatus(CharSprite.NEGATIVE, "处决");
            }
            Sample.INSTANCE.play(Assets.Sounds.CURSED);
        }
    }

    public void beforeAttack(Mob wearer) {
        beforeAttack(wearer, null);
    }

    public void beforeAttack(Mob wearer, Char target) {
        triggerRustedDagger(wearer, false);
        // 投机者之刃：每次攻击有 8% 概率掉落 3~5 个金币（每波上限 12 金）
        if (has(ChessGear.Kind.TFT_BLADE) && tftBladeGoldEarned < TFT_BLADE_GOLD_CAP
                && wearer.chessUnit != null && wearer.chessUnit.side == ChessUnit.SIDE_RED && Random.Int(100) < 8) {
            int drop = Math.min(Random.IntRange(3, 5), TFT_BLADE_GOLD_CAP - tftBladeGoldEarned);
            tftBladeGoldEarned += drop;
            DungeonChessEventController.awardGold(drop, wearer.pos);
        }
        // 清高琴音波独立冷却，不影响单位的普攻和技能。
        triggerProudLyre(wearer, target, false);
    }

    /** 不经过 Char.attack 的远程或法术攻击也触发装备，同一击的多个目标去重。 */
    public void onSkillAttack(Mob wearer, Char target) {
        triggerRustedDagger(wearer, true);
        triggerProudLyre(wearer, target, true);
    }

    private void triggerRustedDagger(Mob wearer, boolean skill) {
        if (wearer == null || !wearer.isAlive() || !has(ChessGear.Kind.RUSTED_DAGGER)) return;
        float now = Actor.now();
        if (skill && now == lastDaggerTime) return;
        lastDaggerTime = now;
        int before = wearer.HP;
        int cost = beforeHealthLoss(wearer, Math.round(before * .03f));
        wearer.HP -= cost;
        int lost = before - wearer.HP;
        afterHealthLoss(wearer, before);
        if (lost <= 0 || Dungeon.level == null) return;
        for (Mob other : Dungeon.level.mobs) {
            if (wearer.isChessOpponent(other) && Dungeon.level.distance(wearer.pos, other.pos) <= 1)
                extraPhysicalHit(wearer, other, lost);
        }
    }

    private void triggerProudLyre(Mob wearer, Char target, boolean dedupByTurn) {
        if (proudLyreActive || wearer == null || !wearer.isAlive() || !has(ChessGear.Kind.PROUD_LYRE)) return;
        float now = Actor.now();
        // 取消远程单独 2 回合冷却，保留同回合去重避免多目标重复触发。
        if (dedupByTurn && now == lastProudLyreTime) return;
        lastProudLyreTime = now;
        fireProudLyreWave(wearer, target);
    }

    private void fireProudLyreWave(Mob wearer, Char target) {
        if (Dungeon.level == null) return;
        proudLyreActive = true;
        try {
            // 近战或 2 格内目标以自身为中心扩散；远程攻击（目标距自身 > 2 格）以目标为中心扩散，确保远程/法师装备也能命中
            int origin = (target != null && Dungeon.level.insideMap(target.pos)
                    && Dungeon.level.distance(wearer.pos, target.pos) > 2)
                    ? target.pos : wearer.pos;
            if (wearer.sprite != null && wearer.sprite.parent != null) {
                LyreWaveFx.show(origin, 0f);
            }
            for (Mob m : Dungeon.level.mobs.toArray(new Mob[0])) {
                if (!wearer.isAlive()) break;
                if (!wearer.isChessOpponent(m)) continue;
                if (Dungeon.level.distance(origin, m.pos) > 2) continue;
                if (m.pos != origin) {
                    Ballistica ray = new Ballistica(origin, m.pos, Ballistica.STOP_TARGET | Ballistica.STOP_SOLID);
                    if (ray.collisionPos == null || ray.collisionPos != m.pos) continue;
                }
                int damage = amplifySpell(wearer, Random.NormalIntRange(4, 9));
                int shieldBefore = m.shielding();
                int lost = ChessDamage.hit(m, damage, new ChessMagicDamage(wearer.duelTeam), wearer);
                recordCombatDamage(wearer, m);
                lifeSteal(wearer, lost);
                if (lost > 0 || m.shielding() < shieldBefore) {
                    onSpell(wearer, m);
                }
            }
        } finally {
            proudLyreActive = false;
        }
    }

    public void onDodge(Mob wearer) {
        if (wearer == null || !wearer.isAlive() || !wearer.dueling) return;
        if (has(ChessGear.Kind.MAGIC_PLATE) && !magicPlateTriggered) {
            dodgeCount++;
            if (dodgeCount >= 3) {
                magicPlateTriggered = true;
                int shield = 10 + Math.max(1, DungeonChessEventController.wave());
                Buff.affect(wearer, ChessGearShield.class).incShield(shield);
            }
        }
    }

    /** 圣骑士铠甲：生命低于 25% 时失去装备属性直到本波结束，并在 5 回合内恢复 25% 最大生命。 */
    public void onHealthChanged(Mob wearer) {
        if (wearer == null || !wearer.isAlive() || !wearer.dueling || wearer.chessUnit == null) return;
        if (!paladinBroken && has(ChessGear.Kind.PALADIN_ARMOR) && wearer.HT > 0 && wearer.HP * 4 < wearer.HT) {
            int prevMax = combatMaxHealth(wearer);
            int totalHeal = Math.max(1, Math.round(wearer.HT * 0.25f));
            paladinBroken = true;
            int newMax = combatMaxHealth(wearer);
            int lostMax = Math.max(0, prevMax - newMax);
            wearer.HT = Math.max(1, wearer.HT - lostMax);
            wearer.HP = Math.min(wearer.HP, wearer.HT);
            paladinHealTicks = 5;
            paladinHealTotal = totalHeal;
            paladinHealDone = 0;
            if (wearer.sprite != null) {
                wearer.sprite.showStatus(CharSprite.POSITIVE, "圣光恢复");
            }
        }
        if (!vigorTriggered && has(ChessGear.Kind.VIGOR) && wearer.HT > 0 && wearer.HP * 2 < wearer.HT) {
            int stage = Math.max(1, Math.min(5, ChessUnit.tierForWave(Math.max(1, DungeonChessEventController.wave()))));
            vigorTriggered = true;
            vigorHealTicks = 6;
            vigorHealTotal = stage * 8;
            vigorHealDone = 0;
            if (wearer.sprite != null) {
                wearer.sprite.showStatus(CharSprite.POSITIVE, "振奋恢复");
            }
        }
    }

    private void onParticipateKill(Mob wearer, Mob victim, boolean isKiller) {
        // 暗杀之刃：参与击杀敌人后隐身 1 回合并移除自身负面效果
        if (has(ChessGear.Kind.ASSASSINS_BLADE)) {
            Buff.prolong(wearer, Invisibility.class, 1f);
            wearer.chessKeepInvisAfterAttack = true;
            for (Buff b : wearer.buffs().toArray(new Buff[0])) {
                if (b != null && b.type == Buff.buffType.NEGATIVE) {
                    b.detach();
                }
            }
            bleedTicks = 0;
        }
        // 死亡之刃：每参与击杀 1 个敌人，永久增加 2% 攻击力（基于基础攻击力）
        if (DungeonChessEventController.standalone()) {
            ChessGear blade = bestGrowth(ChessGear.Kind.DEATH_BLADE);
            if (blade != null) blade.deathBladeStacks++;
        } else for (ChessGear item : gear) {
            if (item != null && item.kind == ChessGear.Kind.DEATH_BLADE) {
                item.deathBladeStacks++;
            }
        }
        // 锯齿强盗弯刀：击杀单位时有 30% 概率掉落 5~10 金币（每波上限 20 金）
        if (isKiller && has(ChessGear.Kind.SAWTOOTH_SCIMITAR) && sawtoothGoldEarned < SAWTOOTH_GOLD_CAP
                && wearer.chessUnit != null && wearer.chessUnit.side == ChessUnit.SIDE_RED && Random.Int(100) < 30) {
            int drop = Math.min(Random.IntRange(5, 10), SAWTOOTH_GOLD_CAP - sawtoothGoldEarned);
            sawtoothGoldEarned += drop;
            DungeonChessEventController.awardGold(drop, victim.pos);
        }
    }

    public void attacked(Mob wearer, Mob attacker, int damage) {
        if (!iceUsed && has(ChessGear.Kind.ICE_ARMOR)) {
            iceUsed = true;
            Buff.prolong(attacker, Chill.class, 3);
        }
        ChessGear best = DungeonChessEventController.standalone() ? bestGrowth(ChessGear.Kind.CRYSTAL_ARMOR) : null;
        for (ChessGear item : best != null ? new ChessGear[]{best} : gear) {
            if (item != null && item.kind == ChessGear.Kind.CRYSTAL_ARMOR && item.crystalLife < 30) {
                int previous = combatMaxHealth(wearer);
                item.crystalLife++;
                wearer.HT += combatMaxHealth(wearer) - previous;
                break;
            }
        }
        if (damage > 0 && !doranUsed && has(ChessGear.Kind.DORAN)) {
            doranUsed = true;
            doranTicks = 6;
        }
    }

    public void onHit(Mob wearer, Mob victim, boolean melee, int attackRoll, int damage, int healthLost) {
        recordCombatDamage(wearer, victim);
        if (DungeonChessEventController.standalone() && has(ChessGear.Kind.HUNTER_LEATHER))
            effects.hunterSpeed = Math.min(36, effects.hunterSpeed + 2);
        boolean malay = DungeonChessEventController.standalone() && has(ChessGear.Kind.MALAY)
                && ((victim.chessUnit != null && victim.chessUnit.kit.bleedTicks > 0)
                || victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Bleeding.class) != null
                || victim.buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.RipperBleed.class) != null);
        lifeSteal(wearer, healthLost, malay ? 20 : 0);
        if (DungeonChessEventController.standalone() && has(ChessGear.Kind.WHIP)
                && wearer.isChessOpponent(victim) && wearer.isAlive()) whipHit(wearer, victim);
        if (wearer.chessUnit.kind == ChessUnit.KIND_THIEF && wearer.chessUnit.side == ChessUnit.SIDE_RED) {
            int chance = wearer.chessUnit.star >= 2 ? 100 : 50;
            if (Random.Int(100) < chance) {
                int gain = wearer.chessUnit.star >= 3 ? 2 : 1;
                Dungeon.gold += gain;
                if (wearer.sprite != null) wearer.sprite.showStatus(CharSprite.POSITIVE, "+" + gain);
            }
        }
        if (melee && wearer.chessUnit.star >= 3 && has(ChessGear.Kind.ZELDA)) {
            blade(wearer, victim, attackRoll);
        }
        if (melee && damage > 0 && has(ChessGear.Kind.SICKLE)) {
            int width = Dungeon.level.width();
            splash(wearer, victim.pos - width, Math.round(damage * 0.25f));
            splash(wearer, victim.pos + width, Math.round(damage * 0.25f));
        }
        ChessKit enemyKit = of(victim);
        if (victim.isAlive() && enemyKit != null && has(ChessGear.Kind.MALAY)
                && enemyKit.stats(victim.chessUnit, victim, false).maxDefense == 0
                && enemyKit.stats(victim.chessUnit, victim, false).block == 0
                && hasNoInnateArmor(victim)) {
            if (quicksilverBarrier(victim)) return;
            enemyKit.bleedTicks = debuffTurns(victim, 3);
            enemyKit.bleedSide = wearer.duelTeam;
        }
    }

    /** 额外物伤走 damage 而不是第二次 attack；不重复派发命中/吸血，也不把护盾算成回血。 */
    private void whipHit(Mob wearer, Mob victim) {
        int raw = Math.round(victim.HP * (victim.chessBoss ? .015f : .03f));
        int lost = extraPhysicalHit(wearer, victim, raw);
        if (lost <= 0 || !wearer.isAlive()) return;
        int healed = Math.min(wearer.HT - wearer.HP, HeavyWound.reduceHeal(wearer, lost));
        if (healed > 0) {
            wearer.HP += healed;
            ChessStats.healed(wearer, wearer, healed);
            if (wearer.sprite != null) wearer.sprite.showStatus(CharSprite.POSITIVE, "+" + healed);
        }
    }

    private int extraPhysicalHit(Mob wearer, Mob victim, int raw) {
        if (raw <= 0) return 0;
        ChessKit defender = of(victim);
        int armor = defender == null ? 0 : defender.armor(victim, true);
        if (has(ChessGear.Kind.QINGGANG_SWORD)) armor = Math.round(armor * .5f);
        int amount = raw - armor;
        if (amount <= 0 || (amount < 2 && defender != null && defender.has(ChessGear.Kind.RATTAN_ARMOR))) return 0;
        ChessStats.noteRaw(victim, raw, ChessStats.DamageType.PHYSICAL);
        return ChessDamage.hit(victim, amount, new ChessDamage(wearer.duelTeam), wearer);
    }

    private static boolean hasNoInnateArmor(Mob victim) {
        int[] range = victim.displayDefenseRange();
        if (range == null) {
            Random.beginRangeCapture();
            int rolled;
            try {
                rolled = victim.drRoll();
            } finally {
                range = Random.endRangeCapture();
            }
            if (rolled != 0) return false;
            if (range == null) return true;
        }
        return range[1] == 0;
    }

    private void blade(Mob wearer, Mob victim, int attackRoll) {
        Ballistica path = new Ballistica(wearer.pos, victim.pos, Ballistica.STOP_SOLID);
        int distance = Math.min(ZeldaSword.BLADE_CELLS, path.dist);
        int missing = wearer.HT - wearer.HP;
        int hits = 0;
        if (distance > 0 && wearer.sprite != null && wearer.sprite.parent != null) {
            MissileSprite sprite = (MissileSprite) wearer.sprite.parent.recycle(MissileSprite.class);
            sprite.reset(wearer.pos, path.path.get(distance), new ZeldaSword.LightBladeVFX(), null);
            sprite.trail = true;
        }
        for (int cell : path.subPath(1, distance)) {
            Char target = Actor.findChar(cell);
            if (wearer.isChessOpponent(target)) {
                splash(wearer, cell, Math.round(attackRoll * 0.5f));
                hits++;
            }
        }
        wearer.heal(Math.round(missing * 0.03f * hits));
    }

    private void splash(Mob wearer, int cell, int damage) {
        if (damage <= 0 || !Dungeon.level.insideMap(cell)) return;
        Char target = Actor.findChar(cell);
        if (wearer.isChessOpponent(target)) {
            if (target instanceof Mob) recordCombatDamage(wearer, (Mob) target);
            lifeSteal(wearer, ChessDamage.hit(target, damage, new ChessDamage(wearer.duelTeam), wearer));
        }
    }

    public void lifeSteal(Mob mob, int healthLost) {
        lifeSteal(mob, healthLost, 0);
    }

    private void lifeSteal(Mob mob, int healthLost, int bonus) {
        int leech = stats(mob.chessUnit, mob, false).leech + bonus;
        boolean overflowShield = has(ChessGear.Kind.BLOODTHIRST_SWORD);
        if (leech <= 0 || healthLost <= 0 || (!overflowShield && mob.HP >= mob.HT)) return;
        int amount = healthLost * leech + leechRemainder;
        leechRemainder = amount % 100;
        int totalHeal = amount / 100;
        if (totalHeal <= 0) return;
        int missing = Math.max(0, mob.HT - mob.HP);
        int toHp = Math.min(missing, totalHeal);
        int overflow = totalHeal - toHp;
        if (toHp > 0) mob.heal(toHp);
        if (overflow > 0 && overflowShield) {
            Buff.affect(mob, ChessBloodthirstShield.class).addCapped(overflow);
        }
    }

    public int amplifySpell(Mob mob, int damage) {
        Stats s = stats(mob.chessUnit, mob, false);
        int scaled = Math.round(damage * (1f + s.magic / 100f));
        if (s.maxSpellBonus > 0) {
            scaled += Random.NormalIntRange(s.minSpellBonus, s.maxSpellBonus);
        }
        return scaled;
    }

    public void onSpell(Mob wearer) {
        onSpell(wearer, null);
    }

    public void onSpell(Mob wearer, Char victim) {
        if (wearer == null || !wearer.isAlive() || Dungeon.level == null) return;
        if (victim instanceof Mob) recordCombatDamage(wearer, (Mob) victim);
        if (spellProcDepth > 0) return;
        spellProcDepth++;
        try {
            if (DungeonChessEventController.standalone() && has(ChessGear.Kind.ACID_WAND))
                ChessAcidBlast.onSpell(wearer, victim);
            // 腐化法杖：每 8 回合造成魔法伤害时随机施加 3 回合易伤/虚弱
            if (has(ChessGear.Kind.WAND_CORRUPTION) && corruptionCooldown <= 0
                    && victim != null && victim.isAlive() && wearer.isChessOpponent(victim)) {
                corruptionCooldown = 8;
                if (Random.Int(2) == 0) {
                    Buff.prolong(victim, Vulnerable.class, 3f);
                } else {
                    Buff.prolong(victim, Weakness.class, 3f);
                }
            }
            // 棱光法杖：每造成 3 次魔法伤害，下次造成魔法伤害时对伤害目标发射一道激光（4~8 魔伤，恶魔/亡灵翻倍）
            if (has(ChessGear.Kind.WAND_PRISMATIC_LIGHT) && victim != null && wearer.isChessOpponent(victim)) {
                if (prismaticCount >= 3) {
                    prismaticCount = 0;
                    if (victim.isAlive()) {
                        if (wearer.sprite != null && wearer.sprite.parent != null) {
                            wearer.sprite.parent.add(new Beam.LightRay(
                                    wearer.sprite.center(), DungeonTilemap.raisedTileCenterToWorld(victim.pos)));
                        }
                        int dmg = amplifySpell(wearer, Random.NormalIntRange(4, 8));
                        if (Char.hasProp(victim, Char.Property.DEMONIC)
                                || Char.hasProp(victim, Char.Property.UNDEAD)) {
                            dmg *= 2;
                        }
                        lifeSteal(wearer, ChessDamage.hit(victim, dmg, new ChessMagicDamage(wearer.duelTeam), wearer));
                    }
                } else {
                    prismaticCount++;
                }
            }
            // 解离法杖：每 6 回合下次造成魔法伤害时，朝正前方发射 1 道穿透一切的激光（10~20 魔伤，受法术增幅）
            if (has(ChessGear.Kind.DISINTEGRATION) && disintegrationCooldown <= 0) {
                disintegrationCooldown = 6;
                int aim = (victim != null && victim.pos != wearer.pos)
                        ? victim.pos
                        : wearer.pos + (wearer.chessUnit != null && wearer.chessUnit.side == ChessUnit.SIDE_RED ? 1 : -1);
                if (Dungeon.level.insideMap(aim)) {
                    Ballistica beam = new Ballistica(wearer.pos, aim, Ballistica.WONT_STOP);
                    if (wearer.sprite != null && wearer.sprite.parent != null && beam.collisionPos != null) {
                        wearer.sprite.parent.add(new Beam.DeathRay(
                                wearer.sprite.center(), DungeonTilemap.raisedTileCenterToWorld(beam.collisionPos)));
                    }
                    for (int cell : beam.subPath(1, beam.dist)) {
                        Char target = Actor.findChar(cell);
                        if (wearer.isChessOpponent(target)) {
                            int dmg = amplifySpell(wearer, Random.NormalIntRange(10, 20));
                            if (target instanceof Mob) recordCombatDamage(wearer, (Mob) target);
                            lifeSteal(wearer, ChessDamage.hit(target, dmg, new ChessMagicDamage(wearer.duelTeam), wearer));
                        }
                    }
                }
            }
            // 魔弹法杖：冷却 6 回合，发射魔弹造成 3~5 魔法伤害
            if (missileCooldown <= 0 && has(ChessGear.Kind.MAGIC_MISSILE)) {
                Mob closest = null;
                int closestDistance = Integer.MAX_VALUE;
                for (Mob mob : Dungeon.level.mobs.toArray(new Mob[0])) {
                    if (!wearer.isChessOpponent(mob) || wearer.chessLockBlocks(mob)) continue;
                    int distance = Dungeon.level.distance(wearer.pos, mob.pos);
                    if (distance >= closestDistance
                            || new Ballistica(wearer.pos, mob.pos, Ballistica.MAGIC_BOLT).collisionPos != mob.pos) continue;
                    closest = mob;
                    closestDistance = distance;
                }
                if (closest != null) {
                    missileCooldown = 6;
                    if (wearer.sprite != null && wearer.sprite.parent != null) {
                        com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.boltFromChar(wearer.sprite.parent,
                                com.shatteredpixel.shatteredpixeldungeon.effects.MagicMissile.MAGIC_MISSILE,
                                wearer.sprite, closest.pos, null);
                    }
                    int damage = amplifySpell(wearer, Random.NormalIntRange(3, 5));
                    recordCombatDamage(wearer, closest);
                    lifeSteal(wearer, ChessDamage.hit(closest, damage, new ChessMagicDamage(wearer.duelTeam), wearer));
                }
            }
        } finally {
            spellProcDepth--;
        }
    }

    public void store(Bundle parent) {
        Bundle bundle = new Bundle();
        for (int i = 0; i < gear.length; i++) if (gear[i] != null) bundle.put("slot" + i, gear[i]);
        if (ankh != null) bundle.put("ankh", ankh);
        bundle.put("reward", new int[]{rewardLife, rewardAttack, rewardMove});
        bundle.put("timers", new int[]{doranTicks, missileCooldown, bleedTicks, bleedSide});
        bundle.put("doran_used", doranUsed);
        bundle.put("lyre_ready_ms", lyreReadyMs);
        bundle.put("ruby_pending", pendingRubyLife);
        bundle.put("ruby_active", battleRubyLife);
        bundle.put("ice_used", iceUsed);
        bundle.put("heal_fraction", healingRemainder);
        bundle.put("shield_fraction", shieldingRemainder);
        bundle.put("leech_fraction", leechRemainder);
        bundle.put("temp_gear", temporaryGear);
        bundle.put("force_crit", forceNextCrit);
        bundle.put("extra_timers", new int[]{
                disintegrationCooldown, bandageTicks, bandageUses, dodgeCount,
                prismaticCount, soulCloakTicks, fireAuraTicks, deathNoteTicks,
                paladinHealTicks, paladinHealTotal, paladinHealDone
        });
        bundle.put("extra_flags", new boolean[]{magicPlateTriggered, corruptionCooldown > 0, paladinBroken});
        bundle.put("corruption_cd", corruptionCooldown);
        bundle.put("flame_heart_ticks", flameHeartTicks);
        bundle.put("gold_caps", new int[]{tftBladeGoldEarned, sawtoothGoldEarned});
        bundle.put("vigor_vial", new int[]{vigorTriggered ? 1 : 0, vigorHealTicks, vigorHealTotal, vigorHealDone, superVialCooldown});
        if (DungeonChessEventController.standalone()) {
            lantern.store(bundle);
            effects.store(bundle);
            extra.store(bundle);
        }
        parent.put("chess_kit", bundle);
    }

    public boolean restore(Bundle parent) {
        if (!parent.contains("chess_kit")) return false;
        Bundle bundle = parent.getBundle("chess_kit");
        // 关卡模式位在单位反序列化之后恢复，此处只读保存过的字段。
        lantern.restore(bundle);
        effects.restore(bundle);
        extra.restore(bundle);
        for (int i = 0; i < gear.length; i++) {
            String key = "slot" + i;
            gear[i] = bundle.contains(key) ? (ChessGear) bundle.get(key) : null;
        }
        ankh = bundle.contains("ankh") ? (ChessGear) bundle.get("ankh") : null;
        int[] reward = bundle.getIntArray("reward");
        if (reward != null && reward.length >= 3) {
            rewardLife = reward[0];
            rewardAttack = reward[1];
            rewardMove = reward[2];
        }
        int[] timers = bundle.getIntArray("timers");
        if (timers != null && timers.length >= 4) {
            doranTicks = timers[0];
            missileCooldown = timers[1];
            bleedTicks = timers[2];
            bleedSide = timers[3];
        }
        doranUsed = bundle.getBoolean("doran_used");
        lyreReadyMs = Math.max(0, bundle.getInt("lyre_ready_ms"));
        pendingRubyLife = Math.max(0, bundle.getInt("ruby_pending"));
        battleRubyLife = Math.max(0, bundle.getInt("ruby_active"));
        iceUsed = bundle.getBoolean("ice_used");
        healingRemainder = bundle.getFloat("heal_fraction");
        shieldingRemainder = bundle.getFloat("shield_fraction");
        leechRemainder = bundle.getInt("leech_fraction");
        temporaryGear.clear();
        if (bundle.contains("temp_gear")) {
            for (com.watabou.utils.Bundlable b : bundle.getCollection("temp_gear")) {
                if (b instanceof ChessGear) temporaryGear.add((ChessGear) b);
            }
        }
        forceNextCrit = bundle.getBoolean("force_crit");
        int[] extraTimers = bundle.contains("extra_timers") ? bundle.getIntArray("extra_timers") : null;
        if (extraTimers != null && extraTimers.length >= 11) {
            disintegrationCooldown = extraTimers[0];
            bandageTicks = extraTimers[1];
            bandageUses = extraTimers[2];
            dodgeCount = extraTimers[3];
            prismaticCount = extraTimers[4];
            soulCloakTicks = extraTimers[5];
            fireAuraTicks = extraTimers[6];
            deathNoteTicks = extraTimers[7];
            paladinHealTicks = extraTimers[8];
            paladinHealTotal = extraTimers[9];
            paladinHealDone = extraTimers[10];
        }
        boolean[] extraFlags = bundle.contains("extra_flags") ? bundle.getBooleanArray("extra_flags") : null;
        if (extraFlags != null && extraFlags.length >= 3) {
            magicPlateTriggered = extraFlags[0];
            corruptionCooldown = extraFlags[1] ? 8 : 0;
            paladinBroken = extraFlags[2];
        }
        if (bundle.contains("corruption_cd")) {
            corruptionCooldown = Math.max(0, bundle.getInt("corruption_cd"));
        }
        flameHeartTicks = bundle.contains("flame_heart_ticks") ? Math.max(0, bundle.getInt("flame_heart_ticks")) : 0;
        int[] goldCaps = bundle.contains("gold_caps") ? bundle.getIntArray("gold_caps") : null;
        if (goldCaps != null && goldCaps.length >= 2) {
            tftBladeGoldEarned = Math.max(0, goldCaps[0]);
            sawtoothGoldEarned = Math.max(0, goldCaps[1]);
        }
        int[] vigorVial = bundle.contains("vigor_vial") ? bundle.getIntArray("vigor_vial") : null;
        if (vigorVial != null && vigorVial.length >= 5) {
            vigorTriggered = vigorVial[0] != 0;
            vigorHealTicks = vigorVial[1];
            vigorHealTotal = vigorVial[2];
            vigorHealDone = vigorVial[3];
            superVialCooldown = vigorVial[4];
        }
        return true;
    }

    public static final class ChessPoisonDamage extends ChessDamage {
        private ChessPoisonDamage(int side) { super(side); }
    }

    public static void poisonHit(Mob attacker, Char target, int amount) {
        poisonHit(attacker, attacker.duelTeam, target, amount);
    }

    /** 残留毒雾可在施放者阵亡后继续按原阵营结算。 */
    public static void poisonHit(Mob attacker, int side, Char target, int amount) {
        ChessDamage.hit(target, amount, new ChessPoisonDamage(side), attacker);
    }

    public static class ChessDamage {
        public final int side;

        protected ChessDamage(int side) {
            this.side = side;
        }

        private static int hit(Char target, int amount, ChessDamage source, Mob attacker) {
            int hp = target.HP;
            Char previous = target.lastHitAttacker;
            target.lastHitAttacker = attacker;
            try {
                target.damage(amount, source);
            } finally {
                target.lastHitAttacker = previous;
            }
            return Math.max(0, hp - Math.max(0, target.HP));
        }
    }

    /** 棋局装备造成的魔法伤害源（已登记至 AntiMagic.RESISTS）。 */
    public static final class ChessMagicDamage extends ChessDamage {
        public ChessMagicDamage(int side) {
            super(side);
        }
    }

    /** 棋局死亡笔记处决伤害源（穿透无实体）。 */
    public static final class ChessDeathNoteDamage extends ChessDamage {
        private ChessDeathNoteDamage(int side) {
            super(side);
        }
    }

    /** 装备赋予的不自然衰减护盾（巨像之盾 / 魔法板甲 / 注魂法杖，持续到战斗结束）。 */
    public static class ChessGearShield extends ShieldBuff {
        {
            type = buffType.POSITIVE;
        }

        @Override
        public boolean act() {
            if (shielding() <= 0) {
                detach();
                return true;
            }
            spend(TICK);
            return true;
        }

        @Override
        public int icon() {
            return BuffIndicator.ARMOR;
        }

        @Override
        public void tintIcon(Image icon) {
            icon.hardlight(0.85f, 0.9f, 1f);
        }

        @Override
        public String name() {
            return "装备护盾";
        }

        @Override
        public String desc() {
            return "由装备提供的护盾，持续至战斗结束。当前护盾值：" + shielding() + "。";
        }
    }

    /** 噬血剑溢出吸血转化的护盾（上限为 max(30, 25% 最大生命)，持续到战斗结束）。 */
    public static class ChessBloodthirstShield extends ShieldBuff {
        {
            type = buffType.POSITIVE;
        }

        public static int capFor(Char target) {
            int ht = target != null ? Math.max(0, target.HT) : 0;
            return Math.max(30, Math.round(ht * 0.25f));
        }

        public void addCapped(int overflow) {
            if (overflow <= 0) return;
            int cap = capFor(target);
            int room = Math.max(0, cap - shielding());
            int add = Math.min(room, overflow);
            if (add > 0) incShield(add);
            if (shielding() > cap) {
                decShield(shielding() - cap);
            }
        }

        @Override
        public boolean act() {
            if (shielding() <= 0) {
                detach();
                return true;
            }
            spend(TICK);
            return true;
        }

        @Override
        public int icon() {
            return BuffIndicator.ARMOR;
        }

        @Override
        public void tintIcon(Image icon) {
            icon.hardlight(0.95f, 0.25f, 0.3f);
        }

        @Override
        public String name() {
            return "噬血护盾";
        }

        @Override
        public String desc() {
            return "由噬血剑溢出吸血转化的护盾（至多 " + capFor(target) + " 点），持续至战斗结束。当前护盾值：" + shielding() + "。";
        }
    }
}
