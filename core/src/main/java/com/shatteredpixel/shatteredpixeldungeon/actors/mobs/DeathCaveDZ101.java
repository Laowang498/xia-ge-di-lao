package com.shatteredpixel.shatteredpixeldungeon.actors.mobs;

import com.shatteredpixel.shatteredpixeldungeon.Assets;
import com.shatteredpixel.shatteredpixeldungeon.Challenges;
import com.shatteredpixel.shatteredpixeldungeon.Dungeon;
import com.shatteredpixel.shatteredpixeldungeon.SPDSettings;
import com.shatteredpixel.shatteredpixeldungeon.Statistics;
import com.shatteredpixel.shatteredpixeldungeon.actors.Actor;
import com.shatteredpixel.shatteredpixeldungeon.actors.Char;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ArmorShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Buff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveRegenBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.DeathCaveShieldBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.MagicImmune;
import com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Poison;
import com.shatteredpixel.shatteredpixeldungeon.actors.hero.Hero;
import com.shatteredpixel.shatteredpixeldungeon.actors.legend.PurifyBarrierBuff;
import com.shatteredpixel.shatteredpixeldungeon.actors.blobs.DeathCaveToxicGas;
import com.shatteredpixel.shatteredpixeldungeon.effects.Beam;
import com.shatteredpixel.shatteredpixeldungeon.effects.CellEmitter;
import com.shatteredpixel.shatteredpixeldungeon.effects.Speck;
import com.shatteredpixel.shatteredpixeldungeon.items.Generator;
import com.shatteredpixel.shatteredpixeldungeon.items.Gold;
import com.shatteredpixel.shatteredpixeldungeon.items.Item;
import com.shatteredpixel.shatteredpixeldungeon.items.armor.glyphs.AntiMagic;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.Potion;
import com.shatteredpixel.shatteredpixeldungeon.items.potions.exotic.ExoticPotion;
import com.shatteredpixel.shatteredpixeldungeon.mechanics.Ballistica;
import com.shatteredpixel.shatteredpixeldungeon.sprites.CharSprite;
import com.shatteredpixel.shatteredpixeldungeon.sprites.DeathCaveHealerBotSprite;
import com.watabou.noosa.audio.Sample;
import com.watabou.utils.Bundle;
import com.watabou.utils.PathFinder;
import com.watabou.utils.Random;
import com.watabou.utils.Reflection;

/** DZ-101，死亡洞窟修复机器人。 */
public class DeathCaveDZ101 extends DeathCaveRobot {

    public static class PoisonRayDamage {}
    public static class PoisonBonusDamage {}

    static {
        AntiMagic.RESISTS.add(PoisonRayDamage.class);
        //追加伤害同属毒雾射线的魔法通道，避免被当成物理伤害（飘字/减伤口径一致）
        AntiMagic.RESISTS.add(PoisonBonusDamage.class);
    }

    private static final int RANGE = 6;
    private static final int SHIELD_INITIAL = 80;
    private static final int SHIELD_INITIAL_CHALLENGE = 100;
    private static final int SHIELD_REBUILD_START = 30;
    private static final int SHIELD_REBUILD_START_CHALLENGE = 50;
    private static final int SHIELD_REBUILD_FINAL = 80;
    private static final int SHIELD_REBUILD_FINAL_CHALLENGE = 100;
    private static final int REBUILD_INITIAL_CD = 8;
    private static final int REBUILD_INITIAL_CD_ELITE = 4;
    private static final int REBUILD_CD = 45;
    private static final int REBUILD_CD_ELITE = 30;

    private int rebuildCooldown = initialRebuildCooldown();
    private boolean shieldInitialized = false;
    private boolean shieldBroken = false;
    private int shieldGrowthTurns = 0;
    private int shieldGrowthFinal = 0;
    private int rallyDone = 0;

    /** 咕璐璐囚禁房守卫标记：与另一只守卫共享仇恨，两只都死亡后解除路障。 */
    public boolean cageGuard;

    {
        spriteClass = DeathCaveHealerBotSprite.class;
        HP = HT = 50;
        defenseSkill = 13;
        EXP = 10;
        viewDistance = RANGE + 1;
        lootChance = 0f;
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
        return Random.NormalIntRange(7, 27);
    }

    @Override
    public int attackSkill(Char target) {
        return 27;
    }

    @Override
    public int drRoll() {
        return super.drRoll() + Random.NormalIntRange(0, 8);
    }

    @Override
    protected boolean canAttack(Char enemy) {
        if (enemy == null) return false;
        if (Dungeon.level.adjacent(pos, enemy.pos)) return true;
        return Dungeon.level.distance(pos, enemy.pos) <= RANGE
                && new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos;
    }

    @Override
    protected boolean doAttack(Char enemy) {
        Char healTarget = findHealingTarget();
        if (healTarget != null) {
            heal(healTarget);
            spend(attackDelay());
            return true;
        }
        if (enemy != null && !Dungeon.level.adjacent(pos, enemy.pos)
                && Dungeon.level.distance(pos, enemy.pos) <= RANGE
                && new Ballistica(pos, enemy.pos, Ballistica.MAGIC_BOLT).collisionPos == enemy.pos) {
            poisonRay(enemy);
            spend(attackDelay());
            return true;
        }
        return super.doAttack(enemy);
    }

    @Override
    protected boolean act() {
        ensureShield();
        //沉默（2026-12-01）：护盾重构属于主动技能，冷却停表
        boolean silenced = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.Silence.isSilenced(this);
        if (rebuildCooldown > 0 && !silenced) rebuildCooldown--;
        growShield();

        if (shieldBroken && rebuildCooldown <= 0 && !silenced) {
            rebuildShield();
            spend(attackDelay());
            return true;
        }

        if (enemy != null && enemy.isAlive() && Dungeon.level.adjacent(pos, enemy.pos)) {
            int oldPos = pos;
            if (flee()) {
                spend(1f / speed());
                return moveSprite(oldPos, pos);
            }
        }

        boolean wasSeen = enemySeen;
        boolean result = super.act();
        if (rallyDone == 0 && !wasSeen && enemySeen && enemy != null && enemy.isAlive()) {
            rally(enemy);
            rallyDone = 1;
        }
        return result;
    }

    private void ensureShield() {
        if (shieldInitialized) return;
        DeathCaveShieldBuff shield = Buff.affect(this, DeathCaveShieldBuff.class);
        shield.setShield(challengeShield() ? SHIELD_INITIAL_CHALLENGE : SHIELD_INITIAL);
        shieldInitialized = true;
    }

    private void growShield() {
        if (shieldGrowthTurns <= 0) return;
        DeathCaveShieldBuff shield = buff(DeathCaveShieldBuff.class);
        if (shield == null) {
            shieldGrowthTurns = 0;
            return;
        }
        int add = Math.max(1, (shieldGrowthFinal - shield.shielding() + shieldGrowthTurns - 1) / shieldGrowthTurns);
        shield.setShield(Math.min(shieldGrowthFinal, shield.shielding() + add));
        shieldGrowthTurns--;
    }

    private void rebuildShield() {
        int start = harderAffix() || Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)
                ? SHIELD_REBUILD_START_CHALLENGE : SHIELD_REBUILD_START;
        int finalValue = harderAffix() || Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)
                ? SHIELD_REBUILD_FINAL_CHALLENGE : SHIELD_REBUILD_FINAL;
        DeathCaveShieldBuff shield = buff(DeathCaveShieldBuff.class);
        if (shield == null) shield = Buff.affect(this, DeathCaveShieldBuff.class);
        shield.setShield(start);

        Hero hero = Dungeon.hero;
        if (hero != null && !shieldStealImmune(hero)) {
            int absorbed = Math.round(com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.totalShielding(hero) * 0.5f);
            if (absorbed > 0) {
                com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.burnShield(hero, absorbed);
                shield.incShield(absorbed);
            }
        }
        shieldGrowthFinal = Math.max(finalValue, shield.shielding());
        shieldGrowthTurns = 5;
        shieldBroken = false;
        rebuildCooldown = Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? REBUILD_CD_ELITE : DeathCaveDZ101.REBUILD_CD;
        //2026-11-16 技能音效：护盾重构
        Sample.INSTANCE.play(Assets.Sounds.MELD);
    }

    private static boolean shieldStealImmune(Hero hero) {
        return hero.buff(ArmorShieldBuff.class) != null
                || hero.buff(PurifyBarrierBuff.class) != null
                || hero.buff(MagicImmune.class) != null
                || hero.buff(com.shatteredpixel.shatteredpixeldungeon.actors.zealot.ZealotTalentFuncs.SuperArmorBuff.class) != null;
    }

    @Override
    public void damage(int dmg, Object src) {
        int before = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.totalShielding(this);
        super.damage(dmg, src);
        int after = com.shatteredpixel.shatteredpixeldungeon.actors.buffs.ShieldBuff.totalShielding(this);
        if (before > 0 && after <= 0) {
            shieldBroken = true;
            shieldGrowthTurns = 0;
        }
    }

    private Char findHealingTarget() {
        Char best = null;
        float bestPct = Float.MAX_VALUE;
        int bestDistance = Integer.MAX_VALUE;
        for (Mob mob : Dungeon.level.mobs) {
            if (mob == this || !mob.isAlive() || mob.alignment != alignment
                    || mob.HP >= mob.HT || Dungeon.level.distance(pos, mob.pos) > RANGE
                    || !canSee(mob)) continue;
            float pct = mob.HP / (float) Math.max(1, mob.HT);
            int distance = Dungeon.hero == null ? Dungeon.level.distance(pos, mob.pos)
                    : Dungeon.level.distance(Dungeon.hero.pos, mob.pos);
            if (pct < bestPct || (pct == bestPct && distance < bestDistance)) {
                best = mob;
                bestPct = pct;
                bestDistance = distance;
            }
        }
        return best;
    }

    private boolean canSee(Char target) {
        return target != null && target.pos >= 0 && target.pos < fieldOfView.length && fieldOfView[target.pos]
                && new Ballistica(pos, target.pos, Ballistica.MAGIC_BOLT).collisionPos == target.pos;
    }

    private void heal(Char target) {
        int immediate = harderAffix() || Dungeon.isChallenged(Challenges.ELITE_CHALLENGE) ? 10 : 6;
        int before = target.HP;
        //统一治疗入口：让「治疗护盾增幅」等治疗倍率对怪物治疗同样生效
        target.heal(immediate);
        int healed = target.HP - before;
        DeathCaveRegenBuff regen = target.buff(DeathCaveRegenBuff.class);
        if (regen == null) regen = Buff.affect(target, DeathCaveRegenBuff.class);
        regen.reset(5, 10);
        if (target.sprite != null && healed > 0) target.sprite.showStatus(CharSprite.POSITIVE, "+" + healed);
        if (sprite != null) sprite.attack(target.pos);
        //2026-11-16 技能音效：治疗
        Sample.INSTANCE.play(Assets.Sounds.DEWDROP);
    }

    private void poisonRay(Char target) {
        if (sprite != null) sprite.attack(target.pos);
        //毒雾射线：绿色光束（纯视觉；贴图/类缺失不阻断伤害结算）
        if (sprite != null && sprite.parent != null && target.sprite != null) {
            try {
                Beam.LightRay ray = new Beam.LightRay(sprite.center(), target.sprite.destinationCenter());
                ray.hardlight(0x66E07A);
                sprite.parent.add(ray);
            } catch (Throwable ignored) {
            }
        }
        //2026-11-16 技能音效：毒雾射线（命中判定前先播放发射音，避免未命中时整次技能静音）
        Sample.INSTANCE.play(Assets.Sounds.RAY);
        if (!hit(this, target, true)) {
            if (target.sprite != null) target.sprite.showStatus(CharSprite.NEUTRAL, target.defenseVerb());
            return;
        }
        boolean poisoned = target.buff(Poison.class) != null;
        target.damage(Random.NormalIntRange(3, 10), new PoisonRayDamage());
        if (target.isAlive() && Random.Int(2) == 0) {
            Buff.affect(target, Poison.class).set(5f);
        }
        if (poisoned && target.isAlive()) {
            target.damage(Random.NormalIntRange(3, 5) * 2, new PoisonBonusDamage());
        }
        DeathCaveToxicGas.seedAt(target.pos, 6, this);
        CellEmitter.get(target.pos).burst(Speck.factory(Speck.TOXIC), 6);
    }

    private void rally(Char target) {
        for (Mob mob : Dungeon.level.mobs) {
            if (mob == this || !mob.isAlive() || mob.alignment != alignment
                    || Dungeon.level.distance(pos, mob.pos) > viewDistance) continue;
            //共识：在视野内寻找友军，并让他们攻击 DZ-101 刚发现的目标
            if (!canSee(mob)) continue;
            mob.aggro(target);
            mob.beckon(target.pos);
        }
    }

    private boolean flee() {
        int bestCell = -1;
        int bestDist = Dungeon.level.distance(pos, enemy.pos);
        for (int n : PathFinder.NEIGHBOURS8) {
            int cell = pos + n;
            if (!Dungeon.level.insideMap(cell) || Dungeon.level.solid[cell] || !Dungeon.level.passable[cell]
                    || Actor.findChar(cell) != null) continue;
            int distance = Dungeon.level.distance(cell, enemy.pos);
            if (distance > bestDist) {
                bestDist = distance;
                bestCell = cell;
            }
        }
        if (bestCell < 0) return false;
        move(bestCell);
        return true;
    }

    private static boolean challengeShield() {
        return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE)
                || Dungeon.isChallenged(Challenges.ELITE_CHALLENGE);
    }

    private static boolean harderAffix() {
        return Dungeon.isChallenged(Challenges.AFFIX_CHALLENGE) && SPDSettings.harderAffixChallenge();
    }

    /** 护盾重构初始冷却：普通 8 回合，绝命精英 4 回合。 */
    private static int initialRebuildCooldown() {
        return Dungeon.isChallenged(Challenges.ELITE_CHALLENGE)
                ? REBUILD_INITIAL_CD_ELITE : REBUILD_INITIAL_CD;
    }

    @Override
    public void rollToDropLoot() {
        super.rollToDropLoot();
        if (Random.Float() < 0.80f) {
            Dungeon.level.drop(new Gold(Random.IntRange(100, 200)), pos).sprite.drop();
        }
        if (Statistics.deathCaveDZ101PotionDrops < 3
                && Random.Float() < (Statistics.deathCaveDZ101Kills == 0 ? 0.70f : 0.10f)) {
            Statistics.deathCaveDZ101PotionDrops++;
            Potion potion = (Potion) Generator.randomUsingDefaults(Generator.Category.POTION);
            if (Random.Int(2) == 0 && ExoticPotion.regToExo.containsKey(potion.getClass())) {
                potion = Reflection.newInstance(ExoticPotion.regToExo.get(potion.getClass()));
            }
            Dungeon.level.drop(potion, pos).sprite.drop();
        }
        Statistics.deathCaveDZ101Kills++;
    }

    @Override
    public void die(Object cause) {
        super.die(cause);
        if (cageGuard) {
            com.shatteredpixel.shatteredpixeldungeon.levels.rooms.special.CagedGululuRoom.onGuardDeath(Dungeon.level);
        }
    }

    private static final String REBUILD_CD_KEY = "rebuild_cd";
    private static final String SHIELD_INIT = "shield_init";
    private static final String SHIELD_BROKEN = "shield_broken";
    private static final String GROW_TURNS = "grow_turns";
    private static final String GROW_FINAL = "grow_final";
    private static final String RALLY = "rally";

    @Override
    public void storeInBundle(Bundle bundle) {
        super.storeInBundle(bundle);
        bundle.put(REBUILD_CD_KEY, rebuildCooldown);
        bundle.put(SHIELD_INIT, shieldInitialized);
        bundle.put(SHIELD_BROKEN, shieldBroken);
        bundle.put(GROW_TURNS, shieldGrowthTurns);
        bundle.put(GROW_FINAL, shieldGrowthFinal);
        bundle.put(RALLY, rallyDone);
        bundle.put("cage_guard", cageGuard);
    }

    @Override
    public void restoreFromBundle(Bundle bundle) {
        super.restoreFromBundle(bundle);
        rebuildCooldown = bundle.contains(REBUILD_CD_KEY) ? bundle.getInt(REBUILD_CD_KEY) : initialRebuildCooldown();
        shieldInitialized = bundle.getBoolean(SHIELD_INIT);
        shieldBroken = bundle.getBoolean(SHIELD_BROKEN);
        shieldGrowthTurns = bundle.getInt(GROW_TURNS);
        shieldGrowthFinal = bundle.getInt(GROW_FINAL);
        rallyDone = bundle.getInt(RALLY);
        cageGuard = bundle.contains("cage_guard") && bundle.getBoolean("cage_guard");
    }
}
