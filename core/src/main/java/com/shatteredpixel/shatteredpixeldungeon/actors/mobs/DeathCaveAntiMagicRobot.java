package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Blindness;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveMagicAuraBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Weakness;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DeathCaveStunGas;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.DeathCaveMagicOrbFx;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.effects.TargetedCell;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.Armor;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveAntiMagicBotSprite;
import com.shatteredpixel.shatteredpixeldungeon.tiles.DungeonTilemap;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

import java.util.ArrayList;

/** 反魔巨石机器人。 */
public class DeathCaveAntiMagicRobot extends DeathCaveRobot
        implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

    @Override
    public void advanceChessOpening(int turns) {
        confusionCooldown = Math.max(0, confusionCooldown - turns);
    }

    public boolean cageGuard;

    public static class ArcaneOrbDamage {}

    static {
        AntiMagic.RESISTS.add(ArcaneOrbDamage.class);
    }

    public static final int RANGE = 6;
    public static final int REMOTE_REST = 5;
    public static final int CONFUSION_CD = 15;
    private static final int CONFUSION_INITIAL_CD = 2;
    public static final int LASER_MIN = 9;
    public static final int LASER_MAX = 12;

    /** 棋局魔法飞弹射程（2026-12-10 用户需求：远程优先，攻击距离 4）。 */
    public static final int CHESS_MISSILE_RANGE = 4;
    /** 棋局强化激光伤害三档（1 / 2 / 3 星）：5~12 / 7~18 / 15~30 魔法伤害。 */
    public static final int[][] CHESS_LASER_DMG = { {5, 12}, {7, 18}, {15, 30} };
    /** 棋局强化激光附加失明 / 虚弱的回合数。 */
    public static final int CHESS_LASER_DEBUFF_TURNS = 3;

    private int absorbCharges = 1;
    private int confusionCooldown = CONFUSION_INITIAL_CD;
    private int remoteRest = 0;
    private boolean remotePending = false;
    /** 棋局随机获得的技能：0=眩晕气体，1=第三次强化；-1=未初始化。 */
    private int chessSkill = -1;
    /** 棋局攻击计数：每第 3 次攻击在「强化激光」被动下改为紫色激光。 */
    private int chessRemoteCount = 0;

    public int chessGasCooldown() { return confusionCooldown; }
    public int chessAttacksUntilLaser() { return 3 - chessRemoteCount % 3; }
    public int chessBombardmentCooldown() { return remoteRest; }

    @Override
    public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
        super.makeChessUnit( unit );
        if ( unit != null ) {
            chessSkill = Math.max( 0, Math.min( 1, unit.skillChoice ) );
        }
    }

    /** 远程锁定轰炸是原版基础攻击，棋局也始终保留。 */
    private boolean chessRemoteAllowed() {
        return true;
    }

    private boolean chessStunAllowed() {
        return chessUnit == null || chessSkill == 0;
    }

    private boolean chessEnhancedThird() {
        return chessUnit != null && chessSkill == 1;
    }
    private int remoteCell = -1;
    /** 最近一次被完全吸收的攻击时刻：同一 Actor 时刻的多段伤害按一次攻击计数（瞬态，不入档）。 */
    private float lastAbsorbTime = -1f;

    {
        spriteClass = DeathCaveAntiMagicBotSprite.class;
        HP = HT = 120;
        defenseSkill = 12;
        EXP = 10;
        viewDistance = RANGE + 1;
        absorbCharges = harderElite() ? 2 : 1;
        immunities.add(Paralysis.class);
        properties.add(Property.INORGANIC);
    }

    @Override
    public int overloadResistance() {
        return 2;
    }

    @Override
    public void aggro(Char ch) {
        super.aggro(ch);
        if (cageGuard && ch != null) {
            com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CagedGululuRoom.syncGuards(this, ch);
        }
    }

    @Override
    public int damageRoll() {
        return Random.NormalIntRange(18, 22);
    }

    @Override
    public int attackSkill(Char target) {
        return 60;
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Random.NormalIntRange(0, 8);
    }

    @Override
    public int magicResistRoll() {
        return Random.NormalIntRange(3, 12);
    }

    @Override
    public void damage(int dmg, Object src) {
        boolean magic = src != null && AntiMagic.RESISTS.contains(src.getClass());
        if (magic && dmg > 0) {
            //共识：多段伤害按一次攻击计数。同一 Actor 时刻内的连续魔法伤害视为同一次攻击：
            //只消耗 1 次吸收次数；该次攻击即使把最后一次吸收用完，后续段数仍然完全吸收。
            boolean sameAttack = Actor.now() == lastAbsorbTime;
            if (sameAttack || absorbCharges > 0) {
                if (!sameAttack) absorbCharges--;
                lastAbsorbTime = Actor.now();
                HT += dmg;
                HP += dmg;
                if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, "+" + dmg + "生命");
                return;
            }
        }
        if (magic && dmg > 0) {
            dmg = Math.max(1, Math.round(dmg * 0.65f));
        }
        super.damage(dmg, src);
    }

    @Override
    protected boolean canAttack(Char enemy) {
        if (enemy == null) return false;
        if (chessUnit != null) {
            //棋局（2026-12-10 用户需求）：远程魔法飞弹优先（攻击距离 4），敌人相邻才近战
            return canFireChessMissile(enemy) || Dungeon.level.adjacent(pos, enemy.pos);
        }
        if (Dungeon.level.adjacent(pos, enemy.pos)) return true;
        //沉默（2026-12-01）：远程锁定轰炸属于主动技能，被沉默时改为靠近/近战
        if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) return false;
        return remoteRest <= 0 && !remotePending && clearShot(enemy) && chessRemoteAllowed();
    }

    /** 棋局：魔法飞弹可否发射（射程 4、无遮挡、未被沉默、目标为棋局对手）。 */
    boolean canFireChessMissile(Char target) {
        if (chessUnit == null || target == null || !target.isAlive()) return false;
        if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) return false;
        if (!isChessOpponent(target)) return false;
        return Dungeon.level.distance(pos, target.pos) <= CHESS_MISSILE_RANGE + chessExtraReach()
                && new Ballistica(pos, target.pos, Ballistica.PROJECTILE).collisionPos == target.pos;
    }

    /** 棋局：登记一次攻击出手（魔法飞弹与近战共用计数，用于「每第 3 次攻击」判定）。 */
    void chessNoteAttack() {
        chessRemoteCount++;
    }

    /**
     * 棋局：本次攻击是否升级为紫色「强化激光」。
     * 被动「强化激光」下每第 3 次攻击为激光，且只射索敌目标（不再分裂为三道）。
     */
    boolean chessLaserArmed() {
        return chessEnhancedThird() && chessRemoteCount % 3 == 0;
    }

    /**
     * 棋局攻击结算（命中后）：激光按星级造成 5~12 / 7~18 / 15~30 魔法伤害并施加 3 回合失明 + 3 回合虚弱，
     * 普通魔法飞弹按技能伤害结算。只影响传入的索敌目标。
     */
    void applyChessAttack(Char target, boolean laser) {
        if (target == null || !target.isAlive()) return;
        if (laser) {
            int star = Math.max(1, Math.min(3, chessUnit.star));
            int dmg = Random.NormalIntRange(CHESS_LASER_DMG[star - 1][0], CHESS_LASER_DMG[star - 1][1]);
            dealChessSkillDamage(target, dmg, new ArcaneOrbDamage());
            if (target.isAlive()) {
                //棋局固定 3 回合：抵消单位的负面持续时间系数（性格/抗性），保证口径恒定
                Buff.affect(target, Blindness.class,
                        CHESS_LASER_DEBUFF_TURNS / Math.max(0.1f, target.resist(Blindness.class)));
                Buff.affect(target, Weakness.class,
                        CHESS_LASER_DEBUFF_TURNS / Math.max(0.1f, target.resist(Weakness.class)));
            }
        } else {
            dealChessSkillDamage(target, chessSkillDamage(Random.NormalIntRange(18, 22)),
                    new ArcaneOrbDamage());
        }
        if (target.sprite != null) target.sprite.flash();
    }

    /**
     * 棋局远程攻击：发射魔法飞弹；被动「强化激光」下每第 3 次攻击改为紫色激光，
     * 只射索敌目标，造成 5~12 / 7~18 / 15~30（1/2/3 星）魔法伤害并施加 3 回合失明 + 3 回合虚弱。
     */
    private void fireChessMissile(Char target) {
        spend(attackDelay());
        chessNoteAttack();
        boolean laser = chessLaserArmed();

        if (sprite != null && sprite.parent != null) {
            if (laser) {
                com.shatteredpixel.shatteredpixeldungeon.effects.Beam.DeathRay beam =
                        new com.shatteredpixel.shatteredpixeldungeon.effects.Beam.DeathRay(
                                sprite.center(), DungeonTilemap.raisedTileCenterToWorld(target.pos));
                beam.tint(0.75f, 0.25f, 1f, 1f);
                sprite.parent.add(beam);
            } else {
                sprite.parent.add(new DeathCaveMagicOrbFx(
                        sprite.center(), DungeonTilemap.raisedTileCenterToWorld(target.pos)));
            }
        }
        if (laser && sprite != null) sprite.showStatus(CharSprite.WARNING, "强化激光");
        Sample.INSTANCE.play(Assets.Sounds.ZAP);

        if (!hit(this, target, true)) {
            if (target.sprite != null) target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
            return;
        }

        applyChessAttack(target, laser);
    }

    /** 近战一击（相邻时）：棋局按棋子攻击力结算，主游戏按原版 5~22。 */
    private boolean meleeAttack(Char enemy) {
        if (sprite != null) sprite.attack(enemy.pos);
        if (hit(this, enemy, false)) {
            if (chessUnit != null) {
                dealChessSkillDamage(enemy,
                        Random.NormalIntRange(chessUnit.attackMin, chessUnit.attackMax), this);
            } else {
                enemy.damage(Random.NormalIntRange(5, 22), this);
            }
            if (enemy.sprite != null) enemy.sprite.flash();
        } else if (enemy.sprite != null) {
            enemy.sprite.showStatus(CharSprite.NEUTRAL, enemy.defenseVerb());
        }
        spend(attackDelay());
        return true;
    }

    @Override
    protected boolean doAttack(Char enemy) {
        if (chessUnit != null) {
            //棋局（2026-12-10 用户需求）：魔法飞弹优先；飞弹不可用且敌人相邻时才近战
            if (canFireChessMissile(enemy)) {
                fireChessMissile(enemy);
                return true;
            }
            if (Dungeon.level.adjacent(pos, enemy.pos)) {
                chessNoteAttack();
                return meleeAttack(enemy);
            }
            return super.doAttack(enemy);
        }
        if (Dungeon.level.adjacent(pos, enemy.pos)) {
            return meleeAttack(enemy);
        }
        if (com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this)) {
            return super.doAttack(enemy);
        }
        if (remoteRest <= 0 && !remotePending && clearShot(enemy) && chessRemoteAllowed()) {
            markRemote(enemy.pos);
            return true;
        }
        return super.doAttack(enemy);
    }

    @Override
    public void interruptChargingSkill() {
        //沉默瞬间：作废已锁定的远程轰炸（冷却值保留）
        remotePending = false;
        remoteCell = -1;
    }

    @Override
    protected boolean act() {
        applyAura();

        //沉默（2026-12-01）：远程锁定蓄力立即作废；主动技能冷却停表
        boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
        if (silenced && remotePending) {
            remotePending = false;
            remoteCell = -1;
        }
        if (!silenced) {
            if (confusionCooldown > 0) confusionCooldown--;
            if (remoteRest > 0) remoteRest--;
        }

        if (remotePending && chessRemoteAllowed()) {
            if (hardControlled()) {
                remotePending = false;
                remoteCell = -1;
                spend(TICK);
                return true;
            }
            resolveRemote();
            spend(attackDelay());
            return true;
        }

        if (confusionCooldown <= 0 && enemy != null && enemy.isAlive() && !silenced
                && Dungeon.level.adjacent(pos, enemy.pos) && chessStunAllowed()) {
            releaseStunGas();
            confusionCooldown = chessCastCooldown(CONFUSION_CD);
            spend(attackDelay());
            return true;
        }

        return super.act();
    }

    private void applyAura() {
        if (Dungeon.level == null) return;
        //绝命精英：光环改为 25% 魔法伤害减免（替换点数魔抗光环）
        boolean elite = Dungeon.isChallenged(Challenges.ELITE_CHALLENGE);
        for (Mob mob : Dungeon.level.mobs) {
            if (mob == this || !mob.isAlive() || mob.alignment != alignment
                    || Dungeon.level.distance(pos, mob.pos) > 2) continue;
            DeathCaveMagicAuraBuff aura = Buff.affect(mob, DeathCaveMagicAuraBuff.class);
            if (elite) {
                aura.setElite(id());
            } else {
                aura.set(id(), Random.NormalIntRange(2, 5));
            }
        }
    }

    private boolean clearShot(Char target) {
        boolean chessMode = chessUnit != null
                && (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
                        || com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active());
        return target != null && Dungeon.level.distance(pos, target.pos) <= RANGE
                && new Ballistica(pos, target.pos, chessMode ? Ballistica.PROJECTILE : Ballistica.MAGIC_BOLT)
                        .collisionPos == target.pos;
    }

    private void markRemote(int cell) {
        remotePending = true;
        remoteCell = cell;
        GameScene.targetedCell(cell, TICK);
        CellEmitter.get(cell).burst(Speck.factory(Speck.BLUE_LIGHT), 4);
        if (sprite != null) sprite.showStatus(CharSprite.WARNING, "锁定");
        //2026-11-16 技能音效：锁定蓄力提示（紫球落地音沿用 resolveRemote 的 ZAP）
        Sample.INSTANCE.play(Assets.Sounds.SCAN);
        spend(attackDelay());
    }

    private boolean markable(int cell) {
        return Dungeon.level.insideMap(cell) && !Dungeon.level.solid[cell];
    }

    private void resolveRemote() {
        int center = remoteCell;
        remotePending = false;
        remoteCell = -1;
        remoteRest = chessRepeatCooldown(REMOTE_REST);
        if (center < 0 || !Dungeon.level.insideMap(center)) return;

        int radius = 1;
        boolean enhanced = false;
        if (chessEnhancedThird()) {
            chessRemoteCount++;
            if (chessRemoteCount % 3 == 0) {
                radius = 2;
                enhanced = true;
            }
        }

        ArrayList<Integer> cells = new ArrayList<>();
        int width = Dungeon.level.width();
        for (int dy = -radius; dy <= radius; dy++) {
            for (int dx = -radius; dx <= radius; dx++) {
                if (Math.max(Math.abs(dx), Math.abs(dy)) > radius) continue;
                int cell = center + dy * width + dx;
                if (!Dungeon.level.insideMap(cell)) continue;
                if (dx == 0 && dy == 0) {
                    cells.add(center);
                } else if (markable(cell)) {
                    cells.add(cell);
                    GameScene.targetedCell(cell, TICK);
                }
            }
        }
        boolean laser = enhanced && chessUnit != null
                && (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
                        || com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active());
        if (sprite != null && sprite.parent != null) {
            if (laser) {
                sprite.parent.add(new com.shatteredpixel.shatteredpixeldungeon.effects.Beam.DeathRay(
                        sprite.center(), DungeonTilemap.raisedTileCenterToWorld(center)));
            } else {
                sprite.parent.add(new DeathCaveMagicOrbFx(
                        sprite.center(), DungeonTilemap.raisedTileCenterToWorld(center)));
                if (enhanced) sprite.parent.add(new DeathCaveMagicOrbFx(
                        sprite.center(), DungeonTilemap.raisedTileCenterToWorld(center)));
            }
        }
        if (enhanced && sprite != null) {
            sprite.showStatus(CharSprite.WARNING, "强化轰炸");
        }
        Sample.INSTANCE.play(Assets.Sounds.ZAP);
        for (int cell : cells) {
            Char ch = Actor.findChar(cell);
            if (ch == null || !ch.isAlive() || ch == this) continue;
            if (chessUnit != null) {
                if (!isChessOpponent(ch)) continue;
            } else {
                if (ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL) continue;
            }
            if (hit(this, ch, true)) {
                int dmg = laser ? Random.NormalIntRange(LASER_MIN, LASER_MAX) : Random.NormalIntRange(18, 22);
                if (chessUnit != null && !laser) dmg = chessSkillDamage(dmg);
                if (enhanced && !laser) dmg = Math.max(1, Math.round(dmg * 1.5f));
                if (chessUnit != null) {
                    dealChessSkillDamage(ch, dmg, new ArcaneOrbDamage());
                } else {
                    ch.damage(dmg, new ArcaneOrbDamage());
                }
                if (ch.sprite != null) ch.sprite.flash();
            }
        }
    }

    private void releaseStunGas() {
        DeathCaveStunGas.seedAt(pos, 4, this);
        CellEmitter.get(pos).burst(Speck.factory(Speck.PARALYSIS), 8);
        //2026-11-16 技能音效：混乱（眩晕）气体释放
        Sample.INSTANCE.play(Assets.Sounds.GAS);
    }

    private boolean hardControlled() {
        return paralysed > 0 || buff(Paralysis.class) != null
                || buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost.class) != null
                || buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep.class) != null
                || buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots.class) != null
                || buff(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo.class) != null;
    }

    private static boolean harderElite() {
        return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)
                && SPDSettings.harderAffixChallenge();
    }

    @Override
    public void rollToDropLoot() {
        super.rollToDropLoot();
        int kills = com.shatteredpixel.shatteredpixeldungeon.Statistics.deathCaveAntiMagicKills;
        if (Random.Float() < (kills == 0 ? 0.30f : 0.15f)) {
            Armor armor = (Armor) Reflection.newInstance(Generator.pickArmorClass(Random.IntRange(2, 4)));
            armor.cursed = false;
            Dungeon.level.drop(armor, pos).sprite.drop();
        }
        if (com.shatteredpixel.shatteredpixeldungeon.Statistics.deathCaveCrystalDrops < 2
                && Random.Float() < 0.20f) {
            com.shatteredpixel.shatteredpixeldungeon.Statistics.deathCaveCrystalDrops++;
            Dungeon.level.drop(new com.shatteredpixel.shatteredpixeldungeon.items.EnergyCrystal(
                    Random.IntRange(1, 2)), pos).sprite.drop();
        }
        if (com.shatteredpixel.shatteredpixeldungeon.Statistics.deathCavePotionDrops < 2
                && Random.Float() < 0.15f) {
            com.shatteredpixel.shatteredpixeldungeon.Statistics.deathCavePotionDrops++;
            Potion potion = (Potion) Generator.randomUsingDefaults(Generator.Category.POTION);
            if (Random.Int(2) == 0 && ExoticPotion.regToExo.containsKey(potion.getClass())) {
                potion = Reflection.newInstance(ExoticPotion.regToExo.get(potion.getClass()));
            }
            Dungeon.level.drop(potion, pos).sprite.drop();
        }
        com.shatteredpixel.shatteredpixeldungeon.Statistics.deathCaveAntiMagicKills++;
    }

    private static final String ABSORB = "absorb";
    private static final String CONFUSION = "confusion";
    private static final String REST = "rest";
    private static final String PENDING = "pending";
    private static final String CELL = "cell";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ABSORB, absorbCharges);
        bundle.put(CONFUSION, confusionCooldown);
        bundle.put(REST, remoteRest);
        bundle.put(PENDING, remotePending);
        bundle.put(CELL, remoteCell);
        bundle.put("cage_guard", cageGuard);
        bundle.put("chess_skill", chessSkill);
        bundle.put("chess_remote_count", chessRemoteCount);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        //旧档无该键：按当前难度给初始吸收次数（困难词条为 2）
        absorbCharges = bundle.contains(ABSORB) ? bundle.getInt(ABSORB) : (harderElite() ? 2 : 1);
        confusionCooldown = bundle.contains(CONFUSION) ? bundle.getInt(CONFUSION) : CONFUSION_INITIAL_CD;
        remoteRest = bundle.getInt(REST);
        remotePending = bundle.getBoolean(PENDING);
        remoteCell = bundle.getInt(CELL);
        cageGuard = bundle.contains("cage_guard") && bundle.getBoolean("cage_guard");
        chessSkill = bundle.contains("chess_skill") ? bundle.getInt("chess_skill") : -1;
        chessRemoteCount = Math.max(0, bundle.getInt("chess_remote_count"));
        if (chessUnit != null) {
            chessSkill = Math.max(0, Math.min(1, chessUnit.skillChoice));
        } else if (chessSkill < 0) {
            chessSkill = 0;
        }
    }

    @Override
    public void die(Object cause) {
        super.die(cause);
        com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CagedGululuRoom.onGuardDeath(Dungeon.level);
    }
}
