package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Amok;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Barrier;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Chill;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.CrystalFragility;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Frost;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Dread;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Terror;
import com.shatteredpixel.shatteredpixeldungeon.actors.bossaffix.BossAffixFuncs;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.abilities.duelist.Feint;
import com.shatteredpixel.shatteredpixeldungeon.levels.Level;
import com.shatteredpixel.shatteredpixeldungeon.levels.Terrain;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.scenes.GameScene;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CrystalVanguardSprite;
import com.watabou.noosa.Game;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.Callback;
import com.watabou.utils.Random;

import java.util.ArrayList;
import java.util.HashSet;

/**
 * 水晶先锋：死亡洞窟双事件·水晶矿洞的任务 BOSS。
 *
 * 数值独立计算，不叠加通用 MINIBOSS 加成：
 *  生命 250；绝命头目 300；词条挑战 +100；困难词条 +200（可叠加）。
 *  攻击 7~26（绝命 9~34）；防御 5~12；魔抗 2~6；命中 40；闪避 15。
 *
 * 特性：适应（物理/魔法各一层 -40%）、水晶限伤（单次伤害 ≤ 25% 最大生命）。
 * 技能：完美的反射水晶 / 分子重构 / 钻地。
 *
 * 使用独立的 32×32 水晶先锋图集，帧映射由 CrystalVanguardSprite 集中维护。
 */
public class CrystalVanguard extends Mob {

	/** 次级BOSS：沉默无效（玩家口径 2026-12-01）。 */
	@Override
	public boolean isBossMob() {
		return true;
	}

    /** 水晶射线伤害来源标记（归入魔法伤害）。 */
    public static class CrystalRaySource {
    }

    static {
        AntiMagic.RESISTS.add(CrystalRaySource.class);
    }

    private static final String KEY_TURN = "turn";
    private static final String KEY_REFLECT_CD = "reflect_cd";
    private static final String KEY_RECONSTRUCT_CD = "reconstruct_cd";
    private static final String KEY_BURROW_CD = "burrow_cd";
    private static final String KEY_REFLECT_TURNS = "reflect_turns";
    private static final String KEY_BURROWED = "burrowed";
    private static final String KEY_BURROW_GOAL = "burrow_goal";
    private static final String KEY_PHYS_ADAPTED = "phys_adapted";
    private static final String KEY_MAGIC_ADAPTED = "magic_adapted";
    private static final String KEY_DEF_TURNS = "def_turns";
    private static final String KEY_ABSORBED = "absorbed_cells";
    private static final String KEY_ABSORBED_TIMER = "absorbed_timers";
    private static final String KEY_DECAY_SHIELD = "decay_shield";

    private final boolean nightmare = Dungeon.isChallenged(Challenges.STRONGER_BOSSES);
    private final boolean affix = Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE);
    private final boolean hardAffix = BossAffixFuncs.harderAffixChallenge();

    private int turn;
    private int reflectCd = 2;
    private int reconstructCd = 5;
    private int burrowCd = 10;
    private int reflectTurns;

    private boolean burrowed;
    private int burrowGoal = -1;

    private boolean physAdapted;
    private boolean magicAdapted;

    private int defBoostTurns;
    private int decayShield;

    private final ArrayList<Integer> absorbedCells = new ArrayList<>();
    private final ArrayList<Integer> absorbedTimers = new ArrayList<>();

    /** 击败后由关卡导演处理胜利流程。 */
    public Runnable onDeath;

    {
        spriteClass = CrystalVanguardSprite.class;

        HT = 250;
        if (nightmare) HT += 50;
        if (affix) HT += 100;
        if (hardAffix) HT += 200;
        HP = HT;

        EXP = 0;

        alignment = Alignment.ENEMY;
        state = HUNTING;
        // 惊惧会直接移除逃出视野的单位，跳过任务的死亡回调。
        immunities.add(Dread.class);
    }

    @Override
    public int attackSkill(Char target) {
        return 40;
    }

    @Override
    public int defenseSkill(Char enemy) {
        return 15;
    }

    @Override
    public int drRoll() {
        return defBoostTurns > 0
                ? Random.NormalIntRange(10, 25)
                : Random.NormalIntRange(5, 12);
    }

    @Override
    public int magicResistRoll() {
        return defBoostTurns > 0
                ? Random.NormalIntRange(5, 12)
                : Random.NormalIntRange(2, 6);
    }

    @Override
    public int damageRoll() {
        return nightmare ? Random.NormalIntRange(9, 34) : Random.NormalIntRange(7, 26);
    }

    /** 是否处于水晶反射防御（精灵据此切到第 16/17 帧）。 */
    public boolean isReflecting() {
        return reflectTurns > 0;
    }

    public boolean isBurrowed() {
        return burrowed;
    }

    @Override
    public boolean isUntargetable() {
        return burrowed || super.isUntargetable();
    }

    @Override
    public boolean isInvulnerable(Class effect) {
        return burrowed || super.isInvulnerable(effect);
    }

    @Override
    public boolean add(Buff buff) {
        if (!super.add(buff)) return false;
        if (burrowed && buff instanceof Silence) burrowGoal = -1;
        return true;
    }

    @Override
    public HashSet<Property> properties() {
        HashSet<Property> current = super.properties();
        if (isReflecting() || burrowed) {
            current.add(Property.IMMOVABLE);
        }
        return current;
    }

    @Override
    protected boolean getCloser(int target) {
        return !isReflecting() && !burrowed && super.getCloser(target);
    }

    @Override
    protected boolean getFurther(int target) {
        return !isReflecting() && !burrowed && super.getFurther(target);
    }

    @Override
    public void move(int step, boolean travelling) {
        if (!isReflecting() && !burrowed) {
            super.move(step, travelling);
        }
    }

    @Override
    protected boolean act() {
        if (!isAlive()) return super.act();
        if (Dungeon.level == null || sprite == null) {
            spend(TICK);
            return true;
        }
        tickAbsorbedCrystals();
        tickDecayShield();

        boolean silenced = Silence.isSilenced(this);
        boolean canUseSkills = state == HUNTING && paralysed == 0
                && buff(Terror.class) == null && buff(Dread.class) == null
                && buff(Feint.AfterImage.FeintConfusion.class) == null;
        if (burrowed) {
            emerge(canUseSkills && !silenced && (enemy == null || !isCharmedBy(enemy)));
            return true;
        }

        turn++;

        if (defBoostTurns > 0) defBoostTurns--;
        if (reflectTurns > 0) reflectTurns--;
        if (!silenced) {
            if (reflectCd > 0) reflectCd--;
            if (reconstructCd > 0) reconstructCd--;
            if (burrowCd > 0) burrowCd--;
        }

        if (turn % 4 == 0) {
            absorbCrystals();
        }

        Char target = enemy;
        if (!silenced && canUseSkills && canUseSkillsOn(target)) {
            int dist = Dungeon.level.distance(pos, target.pos);

            if (reflectCd == 0) {
                useReflect();
                return true;
            }
            if (reconstructCd == 0 && dist <= 6) {
                useReconstruct(target);
                return true;
            }
            if (burrowCd == 0 && dist >= 3 && !isReflecting() && !rooted) {
                burrow(target.pos);
                return true;
            }
            if (dist >= 2) {
                fireRay(target);
                return true;
            }
        }

        return super.act();
    }

    private boolean canUseSkillsOn(Char target) {
        if (target == null || !target.isAlive() || target.invisible > 0 || target.isUntargetable()
                || isCharmedBy(target) || !Dungeon.level.insideMap(target.pos)
                || Actor.findChar(target.pos) != target) return false;
        if (target.alignment == alignment && buff(Amok.class) == null) return false;
        if (fieldOfView == null || fieldOfView.length != Dungeon.level.length()) {
            fieldOfView = new boolean[Dungeon.level.length()];
        }
        Dungeon.level.updateFieldOfView(this, fieldOfView);
        return fieldOfView[target.pos];
    }

    @Override
    public void damage(int dmg, Object src) {
        applyDamage(dmg, src, false);
    }

    public void damageFromPickaxeAttack(int dmg, Hero attacker) {
        applyDamage(dmg, attacker, true);
    }

    private transient boolean adaptingHit;

    private int crystalHitCap() {
        return Math.max(1, Math.round(HT * 0.25f));
    }

    @Override
    protected int limitGrimBonus(int base, int bonus, int room, Object src) {
        if (adaptingHit) bonus = Math.round(bonus * 0.6f);
        return Math.min(Math.min(bonus, room), Math.max(0, crystalHitCap() - base));
    }

    private void applyDamage(int dmg, Object src, boolean bypassAdaptation) {
        if (src == null || !isAlive() || isInvulnerable(src.getClass()) || dmg <= 0) return;

        boolean magic = isMagic(src);
        boolean physical = isPhysical(src);

        boolean previous = adaptingHit;
        adaptingHit = !bypassAdaptation && ((magic && magicAdapted) || (physical && physAdapted));
        try {
            if (adaptingHit) dmg = Math.round(dmg * 0.6f);
            // 水晶限伤：单次伤害不超过最大生命的 25%
            dmg = Math.min(dmg, crystalHitCap());
            super.damage(dmg, src);
        } finally {
            adaptingHit = previous;
        }

        if (magic) magicAdapted = true;
        if (physical) physAdapted = true;

        if (isReflecting() && physical && src instanceof Char && src != this && isAlive()) {
            reflectTurns = 0;
            ((Char) src).damage(dmg, this);
        }
    }

    private boolean isMagic(Object src) {
        return src instanceof CrystalRaySource || (src != null && BossAffixFuncs.isMagicDamageSrc(src));
    }

    private boolean isPhysical(Object src) {
        return !isMagic(src) && (src instanceof Char || src instanceof Item);
    }

    /** 水晶射线：6~20 + 目标最大生命与护盾之和的 10%，并施加冻伤/冰冻。 */
    private void fireRay(final Char target) {
        sprite.zap(target.pos);
        spend(1f);

        int dmg = Random.NormalIntRange(6, 20)
                + Math.round((target.HT + target.shielding()) * 0.1f);

        if (target.buff(Chill.class) != null && Dungeon.level.map[target.pos] == Terrain.WATER) {
            Buff.affect(target, Frost.class, 1f);
        } else {
            Buff.affect(target, Chill.class, 3f);
        }
        target.damage(dmg, new CrystalRaySource());
        Sample.INSTANCE.play(Assets.Sounds.ZAP);
    }

    /** 完美的反射水晶：原地防御，下回合反弹物理攻击伤害。 */
    private void useReflect() {
        reflectTurns = 2;
        reflectCd = 9;
        defBoostTurns = Math.max(defBoostTurns, 1);
        Sample.INSTANCE.play(Assets.Sounds.CHARGEUP);
        spend(1f);
    }

    /** 分子重构：夺走目标护盾，施加 5 层护盾脆弱。 */
    private void useReconstruct(Char target) {
        reconstructCd = 6;
        sprite.zap(target.pos);

        int stolen = ShieldBuff.totalShielding(target);
        if (stolen > 0) {
            ShieldBuff.burnShield(target, stolen);
            //2026-11-30 修水晶矿洞卡死：ShieldBuff 是抽象类，Buff.affect 会反射实例化失败，
            //异常从 act() 抛出 → BOSS 回合丢失并反复进异常循环（日志 act() threw on CrystalVanguard）。
            //护盾必须用具体子类 Barrier。
            Barrier shield = Buff.affect(this, Barrier.class);
            if (shield != null) shield.incShield(stolen);
        }
        CrystalFragility.applyStacks(target, 5, 5f);

        Sample.INSTANCE.play(Assets.Sounds.ZAP);
        spend(1f);
    }

    /** 钻地：下回合从地下钻出，对终点 3×3 与路径造成伤害并击退。 */
    private void burrow(int goal) {
        burrowed = true;
        burrowGoal = goal;
        burrowCd = 15;
        if (sprite instanceof CrystalVanguardSprite) {
            ((CrystalVanguardSprite) sprite).playBurrow();
        }
        sprite.visible = false;
        invisible++;
        spend(1f);
    }

    private void emerge(boolean attack) {
        burrowed = false;
        invisible = Math.max(0, invisible - 1);
        sprite.visible = Dungeon.level.heroFOV[pos];
        if (sprite instanceof CrystalVanguardSprite) {
            ((CrystalVanguardSprite) sprite).playEmerge();
        }

        int landing = burrowGoal;
        burrowGoal = -1;
        spend(TICK);
        if (!attack || landing < 0) return;
        if (rooted || !Dungeon.level.insideMap(landing) || !Dungeon.level.passable[landing]
                || Dungeon.level.avoid[landing] || Actor.findChar(landing) != null) {
            landing = pos;
        }

        final int goal = landing;
        if (goal != pos) {
            pos = goal;
            sprite.place(goal);
            sprite.visible = Dungeon.level.heroFOV[goal];
        }
        sprite.flash();

        int hits = 0;
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                int x = goal % Dungeon.level.width() + dx;
                int y = goal / Dungeon.level.width() + dy;
                if (x < 0 || y < 0 || x >= Dungeon.level.width() || y >= Dungeon.level.height()) continue;
                Char ch = Actor.findChar(x + y * Dungeon.level.width());
                if (ch != null && ch != this && ch.isAlive() && ch.alignment != alignment
                        && !ch.isUntargetable() && !isCharmedBy(ch)) {
                    ch.damage(Random.NormalIntRange(12, 25), this);
                    if (ch.isAlive() && Actor.findChar(ch.pos) == ch) knockbackOne(ch);
                    hits++;
                }
            }
        }

        if (hits > 0 && (nightmare || hardAffix)) {
            //2026-11-30 修水晶矿洞卡死：ShieldBuff 抽象不可实例化，改用 Barrier（同上）
            Barrier shield = Buff.affect(this, Barrier.class);
            if (shield != null) shield.incShield(hits * 20);
            decayShield += hits * 20;
        }
    }

    private void knockbackOne(Char target) {
        int best = -1;
        int bestDist = Dungeon.level.distance(pos, target.pos);
        for (int delta : new int[]{-1, 1, -Dungeon.level.width(), Dungeon.level.width()}) {
            int cell = target.pos + delta;
            if (cell < 0 || cell >= Dungeon.level.length()) continue;
            if (!Dungeon.level.passable[cell] || Dungeon.level.avoid[cell] || Actor.findChar(cell) != null) continue;
            int dist = Dungeon.level.distance(pos, cell);
            if (dist > bestDist) {
                bestDist = dist;
                best = cell;
            }
        }
        if (best >= 0) {
            target.pos = best;
            if (target.sprite != null) target.sprite.place(best);
        }
    }

    /** 每 4 回合吸收附近水晶，提升防御与魔抗；被吸水晶 40 回合后恢复。 */
    private void absorbCrystals() {
        int absorbed = 0;
        for (int i = 0; i < Dungeon.level.length() && absorbed < 3; i++) {
            if (Dungeon.level.map[i] != Terrain.MINE_CRYSTAL) continue;
            if (Dungeon.level.distance(pos, i) > 3) continue;
            setTerrain(i, Terrain.EMPTY_DECO);
            absorbedCells.add(i);
            absorbedTimers.add(40);
            absorbed++;
        }
        if (absorbed == 0) return;

        defBoostTurns = (nightmare || hardAffix) ? 4 : 2;
        if (nightmare && hardAffix) {
            HP = Math.min(HT, HP + 6);
        }
    }

    private void tickAbsorbedCrystals() {
        for (int i = absorbedTimers.size() - 1; i >= 0; i--) {
            int left = absorbedTimers.get(i) - 1;
            if (left <= 0) {
                setTerrain(absorbedCells.get(i), Terrain.MINE_CRYSTAL);
                absorbedTimers.remove(i);
                absorbedCells.remove(i);
            } else {
                absorbedTimers.set(i, left);
            }
        }
    }

    private void tickDecayShield() {
        if (decayShield <= 0) return;
        int loss = Math.min(2, decayShield);
        decayShield -= loss;
        ShieldBuff shield = buff(ShieldBuff.class);
        if (shield != null) {
            ShieldBuff.burnShield(this, Math.min(loss, Math.round(shielding())));
        }
    }

    private void setTerrain(final int cell, final int terrain) {
        final Level level = Dungeon.level;
        Game.runOnRenderThread(new Callback() {
            @Override
            public void call() {
                if (Dungeon.level != level) return;
                Level.set(cell, terrain);
                GameScene.updateMap(cell);
            }
        });
    }

    @Override
    public void die(Object cause) {
        super.die(cause);
        if (Dungeon.level != null && Random.Float() < 0.10f) {
            Dungeon.level.drop(
                    com.shatteredpixel.shatteredpixeldungeon.items.gems.Gem.applyDropRoll(
                            new com.shatteredpixel.shatteredpixeldungeon.items.gems.HighGems.SupremeCrystalGem()),
                    pos).sprite.drop();
        }
        if (onDeath != null) onDeath.run();
    }

    @Override
    public String description() {
        return "霸占死亡洞窟的强力怪物之一。它吸收了几百年地脉的能量，形成的水晶防御坚不可摧；"
                + "它对适应之力的掌握超越了所有单位，还能吸收水晶进一步提升防御。"
                + "没有特殊伤害，对付它根本是痴人说梦。";
    }

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(KEY_TURN, turn);
        bundle.put(KEY_REFLECT_CD, reflectCd);
        bundle.put(KEY_RECONSTRUCT_CD, reconstructCd);
        bundle.put(KEY_BURROW_CD, burrowCd);
        bundle.put(KEY_REFLECT_TURNS, reflectTurns);
        bundle.put(KEY_BURROWED, burrowed);
        bundle.put(KEY_BURROW_GOAL, burrowGoal);
        bundle.put(KEY_PHYS_ADAPTED, physAdapted);
        bundle.put(KEY_MAGIC_ADAPTED, magicAdapted);
        bundle.put(KEY_DEF_TURNS, defBoostTurns);
        bundle.put(KEY_DECAY_SHIELD, decayShield);

        int[] cells = new int[absorbedCells.size()];
        int[] timers = new int[absorbedTimers.size()];
        for (int i = 0; i < cells.length; i++) cells[i] = absorbedCells.get(i);
        for (int i = 0; i < timers.length; i++) timers[i] = absorbedTimers.get(i);
        bundle.put(KEY_ABSORBED, cells);
        bundle.put(KEY_ABSORBED_TIMER, timers);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        turn = bundle.getInt(KEY_TURN);
        reflectCd = bundle.getInt(KEY_REFLECT_CD);
        reconstructCd = bundle.getInt(KEY_RECONSTRUCT_CD);
        burrowCd = bundle.getInt(KEY_BURROW_CD);
        reflectTurns = bundle.getInt(KEY_REFLECT_TURNS);
        burrowed = bundle.getBoolean(KEY_BURROWED);
        burrowGoal = bundle.getInt(KEY_BURROW_GOAL);
        if (burrowed) {
            invisible++;
            if (Silence.isSilenced(this)) burrowGoal = -1;
        }
        physAdapted = bundle.getBoolean(KEY_PHYS_ADAPTED);
        magicAdapted = bundle.getBoolean(KEY_MAGIC_ADAPTED);
        defBoostTurns = bundle.getInt(KEY_DEF_TURNS);
        decayShield = bundle.getInt(KEY_DECAY_SHIELD);

        absorbedCells.clear();
        absorbedTimers.clear();
        if (bundle.contains(KEY_ABSORBED)) {
            int[] cells = bundle.getIntArray(KEY_ABSORBED);
            int[] timers = bundle.getIntArray(KEY_ABSORBED_TIMER);
            for (int i = 0; i < cells.length && i < timers.length; i++) {
                absorbedCells.add(cells[i]);
                absorbedTimers.add(timers[i]);
            }
        }
    }
}
