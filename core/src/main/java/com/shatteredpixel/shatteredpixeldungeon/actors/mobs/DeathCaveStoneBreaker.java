package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Paralysis;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Roots;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Sleep;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Vertigo;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.bombs.Bomb;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.PotionOfShielding;
import com.shatteredpixel.shatteredpixeldungeon.items.wands.BoulderWand;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveStoneBreakerSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Point;
import com.watabou.utils.Random;

import java.util.ArrayList;

/** 巨石破碎者。 */
public class DeathCaveStoneBreaker extends DeathCaveRobot
        implements com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.SkillCaster {

    @Override
    public void advanceChessOpening(int turns) {
        rockfallCooldown = Math.max(0, rockfallCooldown - turns);
        shieldCooldown = Math.max(0, shieldCooldown - turns);
        slamCooldown = Math.max(0, slamCooldown - turns);
    }

    public boolean cageGuard;

    public static class RockfallDamage {}
    public static class SlamDamage {}

    private static final int ROCKFALL_CD = 9;
    private static final int ROCKFALL_INITIAL_CD = 5;
    private static final int SHIELD_CD = 15;
    private static final int SHIELD_INITIAL_CD = 6;
    private static final int SLAM_CD = 6;
    private static final int SLAM_INITIAL_CD = 2;

    private int rockfallCooldown = ROCKFALL_INITIAL_CD;
    private int shieldCooldown = SHIELD_INITIAL_CD;
    private int slamCooldown = SLAM_INITIAL_CD;

    public static int chessSkillCooldown(int skill) {
        return skill == 1 ? SHIELD_CD : skill == 2 ? SLAM_CD : ROCKFALL_CD;
    }

    public int chessSkillCooldownRemaining(int skill) {
        return skill == 1 ? shieldCooldown : skill == 2 ? slamCooldown : rockfallCooldown;
    }
    /** 棋局随机获得的技能：0=落石，1=磐石护盾，2=震地砸击；-1=未初始化。 */
    private int chessSkill = -1;
    private int slamAccuracyBonus = 0;
    private int shieldTurns = 0;
    private int shieldGrowthTurns = 0;
    private int shieldFinal = 0;
    private int slamPhase = 0;
    private int slamCell = -1;
    private final ArrayList<Integer> rockfallCells = new ArrayList<>();

    {
        spriteClass = DeathCaveStoneBreakerSprite.class;
        HP = HT = Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 200 : 170;
        defenseSkill = 10;
        EXP = 10;
    }

    @Override
    protected void onEliteBoost() {
        HT = 200;
        HP = Math.min(HT, HP + 30);
    }

    @Override
    public int damageRoll() {
        return Random.NormalIntRange(5, Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 30 : 25);
    }

    @Override
    public int attackSkill(Char target) {
        //共识：命中 26，绝命精英 32；砸击作为普攻处理额外 +15
        return 26 + (Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 6 : 0) + slamAccuracyBonus;
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Random.NormalIntRange(
                Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) || Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 8 : 6,
                Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) || Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 15 : 13);
    }

    @Override
    public int overloadResistance() {
        return 3;
    }

    @Override
    public void aggro(Char ch) {
        super.aggro(ch);
        if (cageGuard && ch != null) {
            com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CagedGululuRoom.syncGuards(this, ch);
        }
    }

    @Override
    public void damage(int dmg, Object src) {
        boolean magic = src != null && AntiMagic.RESISTS.contains(src.getClass());
        if (shieldActive() && dmg > 0) {
            dmg = Math.max(1, Math.round(dmg * (harderElite() ? 0.70f : 0.80f)));
        }
        if (!magic && dmg > 0) {
            dmg = Math.min(dmg, Math.max(1, Math.round(HT * 0.15f)));
        }
        super.damage(dmg, src);
    }

    @Override
    public void makeChessUnit( com.shatteredpixel.shatteredpixeldungeon.ChessUnit unit ) {
        super.makeChessUnit( unit );
        if ( unit != null ) {
            chessSkill = Math.max( 0, Math.min( 2, unit.skillChoice ) );
        }
    }

    private boolean chessSkillAllowed( int skill ) {
        return chessUnit == null || chessSkill == skill;
    }

    @Override
    protected boolean act() {
        //沉默（2026-12-01）：落石/震地/护盾属于主动技能；预警中的落石与震地立即作废，冷却停表
        boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
        if (silenced) {
            rockfallCells.clear();
            slamPhase = 0;
            slamCell = -1;
        }
        if (!silenced) {
            if (rockfallCooldown > 0) rockfallCooldown--;
            if (shieldCooldown > 0) shieldCooldown--;
            if (slamCooldown > 0) slamCooldown--;
        }
        growShield();

        if (!rockfallCells.isEmpty() && chessSkillAllowed(0)) {
            if (isHardControlled()) {
                rockfallCells.clear();
                spend(TICK);
                return true;
            }
            resolveRockfall();
            spend(TICK);
            return true;
        }

        if (slamPhase > 0 && chessSkillAllowed(2)) {
            if (isHardControlled()) {
                slamPhase = 0;
                slamCell = -1;
                slamCooldown = chessRepeatCooldown(SLAM_CD);
                spend(TICK);
                return true;
            }
            if (slamPhase == 1) {
                markSlamArea();
                slamPhase = 2;
                spend(TICK);
                return true;
            }
            resolveSlam();
            spend(TICK);
            return true;
        }

        if (enemy != null && enemy.isAlive() && enemySeen && !silenced) {
            if (slamCooldown <= 0 && Dungeon.level.adjacent(pos, enemy.pos) && chessSkillAllowed(2)) {
                if (markSlam(enemy.pos)) {
                    spend(attackDelay());
                    return true;
                }
            }
            if (rockfallCooldown <= 0 && !Dungeon.level.adjacent(pos, enemy.pos) && chessSkillAllowed(0)) {
                if (markRockfall(enemy.pos)) {
                    spend(attackDelay());
                    return true;
                }
            }
            if (shieldCooldown <= 0 && !shieldActive() && onLand() && chessSkillAllowed(1)) {
                startShield();
                spend(attackDelay());
                return true;
            }
        }
        return super.act();
    }

    @Override
    public void interruptChargingSkill() {
        //沉默瞬间：作废已标记的落石与震地（冷却值保留）
        rockfallCells.clear();
        slamPhase = 0;
        slamCell = -1;
    }

    private boolean onLand() {
        return Dungeon.level != null && pos >= 0 && !Dungeon.level.water[pos] && !Dungeon.level.pit[pos];
    }

    private boolean shieldActive() {
        return shieldTurns > 0 && buff(DeathCaveShieldBuff.class) != null;
    }

    private void startShield() {
        DeathCaveShieldBuff shield = Buff.affect(this, DeathCaveShieldBuff.class);
        int challenged = Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)
                || Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 1 : 0;
        int initial = challenged == 1 ? 20 : 15;
        shieldFinal = challenged == 1 ? 50 : 30;
        if (harderElite()) shieldFinal += 10;
        shield.setShield(initial);
        shieldGrowthTurns = 3;
        shieldTurns = 7;
        shieldCooldown = chessCastCooldown(SHIELD_CD);
        if (sprite != null) sprite.showStatus(CharSprite.POSITIVE, "磐石护盾");
        //2026-11-16 技能音效：磐石护盾展开
        Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
    }

    private void growShield() {
        if (shieldTurns <= 0) return;
        DeathCaveShieldBuff shield = buff(DeathCaveShieldBuff.class);
        if (shield == null) {
            shieldTurns = 0;
            shieldGrowthTurns = 0;
            return;
        }
        if (shieldGrowthTurns > 0) {
            int add = Math.max(1, (shieldFinal - shield.shielding() + shieldGrowthTurns - 1) / shieldGrowthTurns);
            shield.setShield(Math.min(shieldFinal, shield.shielding() + add));
            shieldGrowthTurns--;
        }
        shieldTurns--;
        if (shieldTurns <= 0) shield.detach();
    }

    private boolean markRockfall(int target) {
        int dir = mainAxisDir(target);
        if (dir == 0) return false;
        int cell = pos;
        rockfallCells.clear();
        for (int i = 0; i < 6; i++) {
            int next = cell + dir;
            if (!Dungeon.level.insideMap(next) || Dungeon.level.solid[next]) break;
            cell = next;
            rockfallCells.add(cell);
            GameScene.targetedCell(cell, TICK);
        }
        if (rockfallCells.isEmpty()) return false;
        rockfallCooldown = chessRepeatCooldown(ROCKFALL_CD);
        if (sprite != null) sprite.showStatus(CharSprite.WARNING, "落石");
        return true;
    }

    private void resolveRockfall() {
        ArrayList<Integer> cells = new ArrayList<>(rockfallCells);
        rockfallCells.clear();
        if (!cells.isEmpty()) com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
        //2026-11-16 技能音效：落石落地
        Sample.INSTANCE.play(Assets.Sounds.ROCKS);
        for (int cell : cells) {
            CellEmitter.get(cell).burst(Speck.factory(Speck.ROCK), 4);
            Char ch = Actor.findChar(cell);
            if (ch == null || !ch.isAlive() || ch.flying
                    || ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL) continue;
            if (hit(this, ch, false)) {
                int damage = Random.NormalIntRange(15, 30);
                if (chessUnit != null && (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
                        || com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active())) {
                    dealChessSkillDamage(ch, damage, new RockfallDamage());
                } else {
                    ch.damage(damage, new RockfallDamage());
                }
            }
        }
    }

    private boolean markSlam(int target) {
        slamCell = target;
        slamPhase = 1;
        slamCooldown = chessRepeatCooldown(SLAM_CD);
        GameScene.targetedCell(target, 2 * TICK);
        return true;
    }

    private void markSlamArea() {
        if (slamCell < 0) return;
        for (int cell = 0; cell < Dungeon.level.length(); cell++) {
            if (Dungeon.level.distance(slamCell, cell) <= 1 && !Dungeon.level.solid[cell]) {
                GameScene.targetedCell(cell, TICK);
            }
        }
    }

    private void resolveSlam() {
        int center = slamCell;
        slamCell = -1;
        slamPhase = 0;
        if (center < 0 || !Dungeon.level.insideMap(center)) return;
        com.shatteredpixel.shatteredpixeldungeon.ChessKit.activeSkillCast(this);
        int landing = center;
        if (Actor.findChar(landing) != null || Dungeon.level.solid[landing] || !Dungeon.level.passable[landing]) {
            for (int n : PathFinder.NEIGHBOURS8) {
                int c = center + n;
                if (Dungeon.level.insideMap(c) && Dungeon.level.passable[c]
                        && !Dungeon.level.solid[c] && Actor.findChar(c) == null) {
                    landing = c;
                    break;
                }
            }
        }
        int oldPos = pos;
        pos = landing;
        Dungeon.level.occupyCell(this);
        if (sprite != null) sprite.jump(oldPos, landing, 0, 0.2f, null);
        //2026-11-16 技能音效：砸击落地
        Sample.INSTANCE.play(Assets.Sounds.HIT_STRONG);
        slamAccuracyBonus = 15;
        for (int cell = 0; cell < Dungeon.level.length(); cell++) {
            if (Dungeon.level.distance(center, cell) > 1) continue;
            Char ch = Actor.findChar(cell);
            //落地后自身就在 3×3 内，必须排除自己，否则每次砸击都会打到自己
            if (ch == null || ch == this || !ch.isAlive() || ch.flying
                    || ch.alignment == alignment || ch.alignment == Alignment.NEUTRAL) continue;
            if (hit(this, ch, false)) {
                int damage = Random.NormalIntRange(12, 30);
                if (chessUnit != null && (com.shatteredpixel.shatteredpixeldungeon.DungeonChessEventController.standalone()
                        || com.shatteredpixel.shatteredpixeldungeon.levels.deathcave.ChessEventLevel.active())) {
                    dealChessSkillDamage(ch, damage, new SlamDamage());
                } else {
                    ch.damage(damage, new SlamDamage());
                }
            }
        }
        slamAccuracyBonus = 0;
    }

    private boolean isHardControlled() {
        return paralysed > 0 || buff(Paralysis.class) != null || buff(Frost.class) != null
                || buff(Sleep.class) != null || buff(Roots.class) != null || buff(Vertigo.class) != null;
    }

    private int mainAxisDir(int targetPos) {
        Point a = Dungeon.level.cellToPoint(pos);
        Point b = Dungeon.level.cellToPoint(targetPos);
        int dx = b.x - a.x;
        int dy = b.y - a.y;
        int width = Dungeon.level.width();
        if (Math.abs(dx) >= Math.abs(dy)) return dx > 0 ? 1 : dx < 0 ? -1 : 0;
        return dy > 0 ? width : dy < 0 ? -width : 0;
    }

    private static boolean harderElite() {
        return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && SPDSettings.harderAffixChallenge();
    }

    @Override
    public void rollToDropLoot() {
        super.rollToDropLoot();
        if (Statistics.deathCaveStoneBreakerKills == 0) {
            Dungeon.level.drop(new Gold(200), pos).sprite.drop();
        }
        if (Statistics.deathCaveBoulderWandDrops < 1 && Random.Float() < 0.20f) {
            Statistics.deathCaveBoulderWandDrops++;
            Dungeon.level.drop(new BoulderWand(), pos).sprite.drop();
        }
        if (Random.Float() < 0.20f) {
            Dungeon.level.drop(new Bomb(), pos).sprite.drop();
            Dungeon.level.drop(new Bomb(), pos).sprite.drop();
        }
        if (Statistics.deathCaveShieldPotionDrops < 2 && Random.Float() < 0.15f) {
            Statistics.deathCaveShieldPotionDrops++;
            Dungeon.level.drop(new PotionOfShielding(), pos).sprite.drop();
        }
        Statistics.deathCaveStoneBreakerKills++;
    }

    private static final String ROCK_CD = "rock_cd";
    private static final String SHIELD_CD_KEY = "shield_cd";
    private static final String SLAM_CD_KEY = "slam_cd";
    private static final String SHIELD_TURNS = "shield_turns";
    private static final String GROW_TURNS = "grow_turns";
    private static final String SHIELD_FINAL = "shield_final";
    private static final String SLAM_PHASE = "slam_phase";
    private static final String SLAM_CELL = "slam_cell";
    private static final String ROCK_CELLS = "rock_cells";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(ROCK_CD, rockfallCooldown);
        bundle.put(SHIELD_CD_KEY, shieldCooldown);
        bundle.put(SLAM_CD_KEY, slamCooldown);
        bundle.put(SHIELD_TURNS, shieldTurns);
        bundle.put(GROW_TURNS, shieldGrowthTurns);
        bundle.put(SHIELD_FINAL, shieldFinal);
        bundle.put(SLAM_PHASE, slamPhase);
        bundle.put(SLAM_CELL, slamCell);
        int[] cells = new int[rockfallCells.size()];
        for (int i = 0; i < cells.length; i++) cells[i] = rockfallCells.get(i);
        bundle.put(ROCK_CELLS, cells);
        bundle.put("chess_skill", chessSkill);
        bundle.put("cage_guard", cageGuard);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        rockfallCooldown = bundle.contains(ROCK_CD) ? bundle.getInt(ROCK_CD) : ROCKFALL_INITIAL_CD;
        shieldCooldown = bundle.contains(SHIELD_CD_KEY) ? bundle.getInt(SHIELD_CD_KEY) : SHIELD_INITIAL_CD;
        slamCooldown = bundle.contains(SLAM_CD_KEY) ? bundle.getInt(SLAM_CD_KEY) : SLAM_INITIAL_CD;
        shieldTurns = bundle.getInt(SHIELD_TURNS);
        shieldGrowthTurns = bundle.getInt(GROW_TURNS);
        shieldFinal = bundle.getInt(SHIELD_FINAL);
        slamPhase = bundle.getInt(SLAM_PHASE);
        slamCell = bundle.getInt(SLAM_CELL);
        rockfallCells.clear();
        if (bundle.contains(ROCK_CELLS)) for (int cell : bundle.getIntArray(ROCK_CELLS)) rockfallCells.add(cell);
        cageGuard = bundle.contains("cage_guard") && bundle.getBoolean("cage_guard");
        chessSkill = bundle.contains("chess_skill") ? bundle.getInt("chess_skill") : -1;
        if (chessUnit != null) {
            chessSkill = Math.max(0, Math.min(2, chessUnit.skillChoice));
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
